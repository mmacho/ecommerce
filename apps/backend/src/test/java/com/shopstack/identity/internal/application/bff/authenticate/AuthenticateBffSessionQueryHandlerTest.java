package com.shopstack.identity.internal.application.bff.authenticate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthenticateBffSessionQueryHandler")
class AuthenticateBffSessionQueryHandlerTest {

	private final AuthenticateBffSession useCase = mock(AuthenticateBffSession.class);

	private final AuthenticateBffSessionQueryHandler handler = new AuthenticateBffSessionQueryHandler(useCase);

	@Test
	@DisplayName("delegates to use case")
	void delegates() {
		AuthenticateBffSessionQuery query = new AuthenticateBffSessionQuery("abc");
		JwtAuthenticationToken token = mock(JwtAuthenticationToken.class);
		when(useCase.execute("abc")).thenReturn(Optional.of(token));

		Optional<JwtAuthenticationToken> result = handler.handle(query);

		assertThat(result).contains(token);
		verify(useCase).execute("abc");
	}

}