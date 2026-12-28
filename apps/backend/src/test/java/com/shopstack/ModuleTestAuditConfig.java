package com.shopstack;

import com.shopstack.shared.security.SystemActors;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.AuditorAware;

@TestConfiguration(proxyBeanMethods = false)
public class ModuleTestAuditConfig {

	@Bean
	@Primary
	AuditorAware<UUID> testAuditorProvider() {
		return () -> Optional.of(SystemActors.SYSTEM_USER_ID);
	}

}
