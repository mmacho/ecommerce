package com.shopstack.shared.security;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class SecurityMetrics {

	private final MeterRegistry registry;

	public SecurityMetrics(MeterRegistry registry) {
		this.registry = registry;
	}

	public void authenticationFailure() {
		counter("shopstack.security.auth.failures", "reason", "unauthenticated");
	}

	public void accessDenied() {
		counter("shopstack.security.access.denied", "reason", "forbidden");
	}

	public void rateLimited() {
		counter("shopstack.security.rate_limited", "reason", "too_many_requests");
	}

	public void invalidWebhook() {
		counter("shopstack.security.webhook.invalid", "reason", "invalid_signature");
	}

	private void counter(String name, String tagKey, String tagValue) {
		Counter.builder(name).tag(tagKey, tagValue).register(registry).increment();
	}

}
