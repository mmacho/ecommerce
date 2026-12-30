package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("M2mProperties")
@SuppressWarnings("NullAway") // tests intentionally pass nulls to validate runtime guards
class M2mPropertiesTest {

	@Test
	@DisplayName("disabled config allows missing issuer/audience")
	void disabled_allowsMissing() {
		M2mProperties props = new M2mProperties(false, null, null);

		assertThat(props.enabled()).isFalse();
		assertThat(props.issuer()).isNull();
		assertThat(props.audience()).isNull();
	}

	@Test
	@DisplayName("enabled config requires issuer")
	void enabled_requiresIssuer() {
		assertThatThrownBy(() -> new M2mProperties(true, " ", "api")).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("issuer");
		assertThatThrownBy(() -> new M2mProperties(true, null, "api")).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("issuer");
	}

	@Test
	@DisplayName("enabled config requires audience")
	void enabled_requiresAudience() {
		assertThatThrownBy(() -> new M2mProperties(true, "https://issuer.example/oidc", ""))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("audience");
		assertThatThrownBy(() -> new M2mProperties(true, "https://issuer.example/oidc", null))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("audience");
	}

	@Test
	@DisplayName("enabled config accepts valid values")
	void enabled_acceptsValid() {
		M2mProperties props = new M2mProperties(true, "https://issuer.example/oidc", "https://api.shopstack.local");

		assertThat(props.enabled()).isTrue();
		assertThat(props.issuer()).isEqualTo("https://issuer.example/oidc");
		assertThat(props.audience()).isEqualTo("https://api.shopstack.local");
	}

}
