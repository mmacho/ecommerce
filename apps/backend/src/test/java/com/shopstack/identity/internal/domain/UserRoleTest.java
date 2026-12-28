package com.shopstack.identity.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("User role")
class UserRoleTest {

	@Test
	@DisplayName("exposes role hierarchy")
	void roleHierarchy_containsAdminOverUser() {
		assertThat(UserRole.roleHierarchy()).isEqualTo("ROLE_ADMIN > ROLE_USER");
	}

}
