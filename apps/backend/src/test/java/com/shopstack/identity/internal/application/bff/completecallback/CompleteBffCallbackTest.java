package com.shopstack.identity.internal.application.bff.completecallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.util.Optional;
import java.util.UUID;
import java.lang.reflect.Field;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import com.shopstack.shared.error.ApiException;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompleteBffCallback")
class CompleteBffCallbackTest {

	private final OidcBffClient client = mock(OidcBffClient.class);

	private final ExternalUserSyncService sync = mock(ExternalUserSyncService.class);

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final BffProperties properties = new BffProperties(true, "iss", "cid", "secret", "http://cb",
			"http://logout", "cookie", 3600, false);

	private final CompleteBffCallback useCase = new CompleteBffCallback(client, sync, sessions, properties);

	@Test
	@DisplayName("exchanges code, syncs user and creates session")
	void happyPath() {
		UserAccount user = new UserAccount("a@b.dev", "h", "Ana", UserRole.USER);
		setId(user, UUID.randomUUID());
		WebSession session = new WebSession(user.getId(), Instant.now(), Instant.now().plusSeconds(3600), "127.0.0.1",
				"ua");
		UUID sid = UUID.randomUUID();
		setId(session, sid);
		when(client.exchangeCode("code", "nonce", "verifier"))
			.thenReturn(new OidcBffClient.TokenClaims("iss", "sub", "a@b.dev", "Ana", true));
		when(sync.sync(eq("iss"), eq("sub"), eq("a@b.dev"), eq("Ana"), anyList(), eq(true))).thenReturn(user);
		when(sessions.save(any(WebSession.class))).thenReturn(session);

		UUID result = useCase.execute("code", "nonce", "verifier", "127.0.0.1", "ua");

		assertThat(result).isEqualTo(sid);
		verify(sessions).save(any(WebSession.class));
	}

	@Test
	@DisplayName("propagates OIDC failure")
	void oidcFailure() {
		when(client.exchangeCode("code", "nonce", "verifier")).thenThrow(new ApiException.Unauthorized("bad"));
		assertThatThrownBy(() -> useCase.execute("code", "nonce", "verifier", null, null))
			.isInstanceOf(ApiException.Unauthorized.class);
	}

	private static void setId(Object target, UUID id) {
		try {
			Class<?> type = target.getClass();
			Field field = null;
			while (type != null && field == null) {
				try {
					field = type.getDeclaredField("id");
				}
				catch (NoSuchFieldException ignored) {
					type = type.getSuperclass();
				}
			}
			if (field == null) {
				throw new NoSuchFieldException("id");
			}
			field.setAccessible(true);
			field.set(target, id);
		}
		catch (Exception ex) {
			throw new RuntimeException(ex);
		}
	}

}
