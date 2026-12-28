package com.shopstack.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.identity.internal.application.AuthResult;
import com.shopstack.identity.internal.application.login.LoginUserQuery;
import com.shopstack.identity.internal.application.login.LoginUserQueryHandler;
import com.shopstack.identity.internal.application.register.RegisterUserCommand;
import com.shopstack.identity.internal.application.register.RegisterUserCommandHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Identity Login Module IT")
class IdentityLoginModuleIT {

	@Autowired
	RegisterUserCommandHandler registerUser;

	@Autowired
	LoginUserQueryHandler loginUser;

	@Test
	void logsInRegisteredUser() {
		registerUser.handle(new RegisterUserCommand("login-it@test.dev", "Password123!", "Login IT"));

		AuthResult result = loginUser.handle(new LoginUserQuery("login-it@test.dev", "Password123!"));

		assertThat(result.accessToken()).isNotBlank();
		assertThat(result.email()).isEqualTo("login-it@test.dev");
		assertThat(result.role()).isEqualTo("USER");
	}

}
