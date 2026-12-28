package com.shopstack.identity.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("User account")
class UserAccountTest {

	@Test
	@DisplayName("creates account normalizing email to lowercase")
	void constructor_normalizesEmail() {
		UserAccount account = new UserAccount("User@ShopStack.dev", "hash", "User Name", UserRole.USER);

		assertThat(account.getId()).isNotNull();
		assertThat(account.getEmail()).isEqualTo("user@shopstack.dev");
		assertThat(account.getPasswordHash()).isEqualTo("hash");
		assertThat(account.getDisplayName()).isEqualTo("User Name");
		assertThat(account.getRole()).isEqualTo(UserRole.USER);
	}

}
