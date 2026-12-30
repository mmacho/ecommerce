package com.shopstack.identity.internal.application.bff.startlogin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("StartBffLoginQueryHandler")
class StartBffLoginQueryHandlerTest {

	private final OidcBffClient client = mock(OidcBffClient.class);

	private final StartBffLoginQueryHandler handler = new StartBffLoginQueryHandler(client);

	@Test
	@DisplayName("delegates to oidc client")
	void delegates() {
		OidcBffClient.AuthStart start = new OidcBffClient.AuthStart("u", "s", "n", "v", "/");
		when(client.start("/cart")).thenReturn(start);

		OidcBffClient.AuthStart result = handler.handle(new StartBffLoginQuery("/cart"));

		assertThat(result).isSameAs(start);
	}

}
