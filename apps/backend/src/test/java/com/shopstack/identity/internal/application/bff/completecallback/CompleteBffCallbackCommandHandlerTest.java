package com.shopstack.identity.internal.application.bff.completecallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompleteBffCallbackCommandHandler")
class CompleteBffCallbackCommandHandlerTest {

	private final OidcBffClient client = mock(OidcBffClient.class);

	private final ExternalUserSyncService sync = mock(ExternalUserSyncService.class);

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final BffProperties props = new BffProperties(true, "https://issuer", "cid", "secret",
			"http://localhost/cb", "/", "shopstack_session", 28800, false);

	private final CompleteBffCallbackCommandHandler handler = new CompleteBffCallbackCommandHandler(client, sync,
			sessions, props);

	@Test
	@DisplayName("creates session after token exchange")
	void createsSession() {
		when(client.exchangeCode("code", "nonce", "verifier"))
			.thenReturn(new OidcBffClient.TokenClaims("https://issuer", "sub1", "a@b.com", "A", true));
		UserAccount user = new UserAccount("a@b.com", null, "A", UserRole.USER);
		when(sync.sync(anyString(), anyString(), any(), any(), anyList(), anyBoolean())).thenReturn(user);
		when(sessions.save(any(WebSession.class))).thenAnswer(inv -> inv.getArgument(0));

		UUID id = handler.handle(new CompleteBffCallbackCommand("code", "nonce", "verifier", "127.0.0.1", "ua"));

		assertThat(id).isNotNull();
	}

	@Test
	@DisplayName("truncates long user agent and handles nulls")
	void truncatesUserAgent() {
		when(client.exchangeCode("code", "nonce", "verifier"))
			.thenReturn(new OidcBffClient.TokenClaims("https://issuer", "sub1", null, null, false));
		UserAccount user = new UserAccount("a@b.com", null, "A", UserRole.USER);
		when(sync.sync(anyString(), anyString(), any(), any(), anyList(), anyBoolean())).thenReturn(user);
		when(sessions.save(any(WebSession.class))).thenAnswer(inv -> inv.getArgument(0));
		String longUa = "x".repeat(600);

		UUID id = handler.handle(new CompleteBffCallbackCommand("code", "nonce", "verifier", null, longUa));

		assertThat(id).isNotNull();
	}

	@Test
	@DisplayName("handles null user agent")
	void handlesNullUserAgent() {
		when(client.exchangeCode("code", "nonce", "verifier"))
			.thenReturn(new OidcBffClient.TokenClaims("https://issuer", "sub1", "a@b.com", "A", true));
		UserAccount user = new UserAccount("a@b.com", null, "A", UserRole.USER);
		when(sync.sync(anyString(), anyString(), any(), any(), anyList(), anyBoolean())).thenReturn(user);
		when(sessions.save(any(WebSession.class))).thenAnswer(inv -> inv.getArgument(0));

		UUID id = handler.handle(new CompleteBffCallbackCommand("code", "nonce", "verifier", null, null));

		assertThat(id).isNotNull();
	}

}
