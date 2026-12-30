package com.shopstack.identity.internal.application.bff.startlogin;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class StartBffLoginQueryHandler {

	private final OidcBffClient oidcBffClient;

	public OidcBffClient.AuthStart handle(@Valid StartBffLoginQuery query) {
		return oidcBffClient.start(query.returnTo());
	}

}
