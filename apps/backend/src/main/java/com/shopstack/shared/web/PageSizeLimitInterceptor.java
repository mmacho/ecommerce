package com.shopstack.shared.web;

import com.shopstack.shared.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class PageSizeLimitInterceptor implements HandlerInterceptor {

	private final WebProperties webProperties;

	public PageSizeLimitInterceptor(WebProperties webProperties) {
		this.webProperties = webProperties;
	}

	@Override
	@SuppressWarnings("java:S3516") // HandlerInterceptor contract: throw on invalid
									// input, otherwise continue chain.
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String sizeParam = request.getParameter("size");
		if (sizeParam == null || sizeParam.isBlank()) {
			return true;
		}
		int size;
		try {
			size = Integer.parseInt(sizeParam);
		}
		catch (NumberFormatException ex) {
			throw new ApiException.BadRequest("Invalid page size");
		}
		if (size > webProperties.maxPageSize()) {
			throw new ApiException.BadRequest("Page size must be <= " + webProperties.maxPageSize());
		}
		return true;
	}

}
