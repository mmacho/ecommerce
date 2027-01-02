package com.shopstack.shared.error;

import com.shopstack.shared.security.SecurityMetrics;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.jspecify.annotations.Nullable;

/**
 * Translates exceptions into RFC 9457 {@code ProblemDetail} responses.
 *
 * <p>
 * Every payload includes the correlation id so a user-facing error can be traced back to
 * a log line.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	private final @Nullable SecurityMetrics securityMetrics;

	public GlobalExceptionHandler(ObjectProvider<SecurityMetrics> securityMetrics) {
		SecurityMetrics resolved = null;
		try {
			resolved = securityMetrics.getIfAvailable();
		}
		catch (RuntimeException ex) {
			log.debug("SecurityMetrics not available: {}", ex.getMessage());
		}
		this.securityMetrics = resolved;
	}

	@ExceptionHandler(ApiException.class)
	public ProblemDetail handleApiException(ApiException ex, HttpServletRequest request) {
		String detail = ex.getMessage() == null ? ex.title() : ex.getMessage();
		ProblemDetail problem = problem(ex.status(), ex.title(), detail, request);
		problem.setProperty("code", ex.code());
		recordSecurityMetric(ex, request);
		logSecurityEvent(ex.status(), ex.code(), request);
		return problem;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<Map<String, String>> errors = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(error -> Map.of("field", error.getField(), "message",
					error.getDefaultMessage() == null ? "invalid" : error.getDefaultMessage()))
			.toList();
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed",
				"One or more request fields are invalid.", request);
		problem.setProperty("code", "validation-failed");
		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
		List<Map<String, String>> errors = ex.getConstraintViolations()
			.stream()
			.map(v -> Map.of("field", String.valueOf(v.getPropertyPath()), "message", v.getMessage()))
			.toList();
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed",
				"One or more request parameters are invalid.", request);
		problem.setProperty("code", "validation-failed");
		problem.setProperty("errors", errors);
		return problem;
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Malformed request",
				"The request body is not valid JSON.", request);
		problem.setProperty("code", "malformed-json");
		return problem;
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	public ProblemDetail handleMissingHeader(MissingRequestHeaderException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Missing request header",
				"Required header '%s' is missing.".formatted(ex.getHeaderName()), request);
		problem.setProperty("code", "missing-request-header");
		return problem;
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ProblemDetail handleMissingParameter(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Missing request parameter",
				"Required parameter '%s' is missing.".formatted(ex.getParameterName()), request);
		problem.setProperty("code", "missing-request-parameter");
		return problem;
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Type mismatch",
				"Parameter '%s' has an invalid value.".formatted(ex.getName()), request);
		problem.setProperty("code", "type-mismatch");
		return problem;
	}

	@ExceptionHandler(PropertyReferenceException.class)
	public ProblemDetail handleInvalidPropertyReference(PropertyReferenceException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid request parameter",
				"Invalid sort or filter property.", request);
		problem.setProperty("code", "invalid-parameter");
		return problem;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid request parameter",
				"Request contains an invalid parameter.", request);
		problem.setProperty("code", "invalid-parameter");
		return problem;
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ProblemDetail handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed",
				"HTTP method '%s' is not supported for this endpoint.".formatted(ex.getMethod()), request);
		problem.setProperty("code", "method-not-allowed");
		return problem;
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ProblemDetail handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type",
				"Content type is not supported.", request);
		problem.setProperty("code", "unsupported-media-type");
		return problem;
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ProblemDetail handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.NOT_FOUND, "Not found", "The requested resource was not found.",
				request);
		problem.setProperty("code", "not-found");
		return problem;
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.FORBIDDEN, "Forbidden", "You do not have access to this resource.",
				request);
		problem.setProperty("code", "forbidden");
		if (securityMetrics != null) {
			securityMetrics.accessDenied();
		}
		logSecurityEvent(HttpStatus.FORBIDDEN, "forbidden", request);
		return problem;
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex, HttpServletRequest request) {
		ProblemDetail problem = problem(HttpStatus.PRECONDITION_FAILED, "Precondition failed",
				"The resource version is stale. Refresh the resource and retry.", request);
		problem.setProperty("code", "precondition-failed");
		return problem;
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {}", request.getRequestURI(), ex);
		ProblemDetail problem = problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error",
				"An unexpected error occurred. Use the correlation id when reporting it.", request);
		problem.setProperty("code", "internal-error");
		return problem;
	}

	private ProblemDetail problem(HttpStatus status, String title, @Nullable String detail,
			HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
				detail == null ? status.getReasonPhrase() : detail);
		problem.setTitle(title);
		problem.setInstance(URI.create(request.getRequestURI()));
		String correlationId = MDC.get("correlationId");
		if (correlationId != null) {
			problem.setProperty("correlationId", correlationId);
		}
		return problem;
	}

	private void recordSecurityMetric(ApiException ex, HttpServletRequest request) {
		if (securityMetrics == null) {
			return;
		}
		HttpStatus status = ex.status();
		if (status == HttpStatus.UNAUTHORIZED) {
			securityMetrics.authenticationFailure();
			return;
		}
		if (status == HttpStatus.TOO_MANY_REQUESTS) {
			securityMetrics.rateLimited();
			return;
		}
		if (status == HttpStatus.FORBIDDEN) {
			if (isWebhookPath(request)) {
				securityMetrics.invalidWebhook();
			}
			else {
				securityMetrics.accessDenied();
			}
		}
	}

	private boolean isWebhookPath(HttpServletRequest request) {
		String uri = request.getRequestURI();
		return uri != null && uri.endsWith("/api/payments/webhook");
	}

	private void logSecurityEvent(HttpStatus status, String code, HttpServletRequest request) {
		int value = status.value();
		if (value == 401 || value == 403 || value == 429) {
			log.warn("security_event=http_error status={} code={} method={} path={}", value, code, request.getMethod(),
					request.getRequestURI());
		}
	}

}
