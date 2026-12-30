package com.shopstack.shared.web;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ RateLimitProperties.class, WebProperties.class })
public class WebConfig implements WebMvcConfigurer {

	private final RateLimitInterceptor rateLimitInterceptor;

	private final PageSizeLimitInterceptor pageSizeLimitInterceptor;

	public WebConfig(RateLimitInterceptor rateLimitInterceptor, PageSizeLimitInterceptor pageSizeLimitInterceptor) {
		this.rateLimitInterceptor = rateLimitInterceptor;
		this.pageSizeLimitInterceptor = pageSizeLimitInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(rateLimitInterceptor);
		registry.addInterceptor(pageSizeLimitInterceptor);
	}

}
