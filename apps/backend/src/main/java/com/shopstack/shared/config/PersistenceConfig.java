package com.shopstack.shared.config;

import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.security.SystemActors;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
@ConditionalOnProperty(name = "app.jpa.auditing.enabled", havingValue = "true", matchIfMissing = true)
public class PersistenceConfig {

	@Bean
	public AuditorAware<UUID> auditorProvider() {
		return () -> Optional.of(currentUserId().orElse(SystemActors.SYSTEM_USER_ID));
	}

	private Optional<UUID> currentUserId() {
		return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
			.filter(Authentication::isAuthenticated)
			.map(Authentication::getPrincipal)
			.filter(Jwt.class::isInstance)
			.map(Jwt.class::cast)
			.map(CurrentUser::from)
			.map(CurrentUser::id);
	}

}
