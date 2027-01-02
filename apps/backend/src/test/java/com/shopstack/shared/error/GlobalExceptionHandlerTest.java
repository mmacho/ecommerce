package com.shopstack.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.shared.security.SecurityMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.access.AccessDeniedException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ExtendWith(MockitoExtension.class)
@DisplayName("Global Exception Handler")
class GlobalExceptionHandlerTest {

	private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(
			objectProvider(new SecurityMetrics(meterRegistry)));

	@SuppressWarnings("unchecked")
	private static ObjectProvider<SecurityMetrics> objectProvider(SecurityMetrics metrics) {
		ObjectProvider<SecurityMetrics> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(metrics);
		return provider;
	}

	@Mock
	private HttpServletRequest request;

	@Test
	void handleApiException_returnsProblemDetail() {
		when(request.getRequestURI()).thenReturn("/api/products/1");

		ProblemDetail problem = handler.handleApiException(new ApiException.NotFound("missing"), request);

		assertThat(problem.getStatus()).isEqualTo(404);
		assertThat(problem.getTitle()).isEqualTo("Resource not found");
		assertThat(problem.getDetail()).isEqualTo("missing");
		assertThat(problem.getProperties()).containsEntry("code", "resource-not-found");
	}

	@Test
	void handleValidation_returnsFieldErrors() {
		when(request.getRequestURI()).thenReturn("/api/products");
		BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "req");
		binding.addError(new FieldError("req", "name", "must not be blank"));
		MethodArgumentNotValidException ex = new MethodArgumentNotValidException(mock(MethodParameter.class), binding);

		ProblemDetail problem = handler.handleValidation(ex, request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getProperties()).containsEntry("code", "validation-failed");
		assertThat(problem.getProperties()).containsKey("errors");
	}

	@Test
	void handleUnreadableBody_returnsBadRequest() {
		when(request.getRequestURI()).thenReturn("/api/products");

		ProblemDetail problem = handler.handleUnreadableBody(new HttpMessageNotReadableException("bad",
				new IllegalArgumentException("bad"), new MockHttpInputMessage(new byte[0])), request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getProperties()).containsEntry("code", "malformed-json");
	}

	@Test
	void handleOptimisticLock_returnsPreconditionFailed() {
		when(request.getRequestURI()).thenReturn("/api/cart/items");

		ProblemDetail problem = handler.handleOptimisticLock(new OptimisticLockingFailureException("conflict"),
				request);

		assertThat(problem.getStatus()).isEqualTo(412);
		assertThat(problem.getProperties()).containsEntry("code", "precondition-failed");
	}

	@Test
	void handleUnexpected_returnsInternalError() {
		when(request.getRequestURI()).thenReturn("/api/x");

		ProblemDetail problem = handler.handleUnexpected(new RuntimeException("boom"), request);

		assertThat(problem.getStatus()).isEqualTo(500);
		assertThat(problem.getProperties()).containsEntry("code", "internal-error");
	}

	@Test
	void handleApiException_logsSecurityStatuses() {
		when(request.getRequestURI()).thenReturn("/api/auth/login");
		when(request.getMethod()).thenReturn("POST");

		ProblemDetail unauthorized = handler.handleApiException(new ApiException.Unauthorized("bad"), request);
		ProblemDetail forbidden = handler.handleApiException(new ApiException.Forbidden("no"), request);
		ProblemDetail tooMany = handler.handleApiException(new ApiException.TooManyRequests("slow down"), request);

		assertThat(unauthorized.getStatus()).isEqualTo(401);
		assertThat(forbidden.getStatus()).isEqualTo(403);
		assertThat(tooMany.getStatus()).isEqualTo(429);
	}

	@Test
	void handleAccessDenied_returnsForbidden() {
		when(request.getRequestURI()).thenReturn("/api/admin");
		when(request.getMethod()).thenReturn("GET");

		ProblemDetail problem = handler.handleAccessDenied(new AccessDeniedException("no"), request);

		assertThat(problem.getStatus()).isEqualTo(403);
		assertThat(problem.getProperties()).containsEntry("code", "forbidden");
	}

	@Test
	void handleOtherClientErrors_returnProblemDetails() throws Exception {
		when(request.getRequestURI()).thenReturn("/api/x");

		ProblemDetail missingHeader = handler
			.handleMissingHeader(new MissingRequestHeaderException("If-Match", mock(MethodParameter.class)), request);
		ProblemDetail missingParam = handler
			.handleMissingParameter(new MissingServletRequestParameterException("page", "int"), request);
		ProblemDetail typeMismatch = handler.handleTypeMismatch(new MethodArgumentTypeMismatchException("x",
				Integer.class, "id", mock(MethodParameter.class), new IllegalArgumentException("bad")), request);
		ProblemDetail methodNotAllowed = handler
			.handleMethodNotSupported(new HttpRequestMethodNotSupportedException("TRACE"), request);
		ProblemDetail mediaType = handler
			.handleMediaTypeNotSupported(new HttpMediaTypeNotSupportedException("text/plain"), request);
		ProblemDetail noResource = handler
			.handleNoResource(new NoResourceFoundException(HttpMethod.GET, "/api/nope", "not found"), request);

		assertThat(missingHeader.getStatus()).isEqualTo(400);
		assertThat(missingParam.getStatus()).isEqualTo(400);
		assertThat(typeMismatch.getStatus()).isEqualTo(400);
		assertThat(methodNotAllowed.getStatus()).isEqualTo(405);
		assertThat(mediaType.getStatus()).isEqualTo(415);
		assertThat(noResource.getStatus()).isEqualTo(404);
	}

	@Test
	void handleConstraintViolation_returnsBadRequest() {
		when(request.getRequestURI()).thenReturn("/api/products");
		ConstraintViolation<?> violation = mock(ConstraintViolation.class);
		Path path = mock(Path.class);
		when(path.toString()).thenReturn("size");
		when(violation.getPropertyPath()).thenReturn(path);
		when(violation.getMessage()).thenReturn("must be less than or equal to 100");
		ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

		ProblemDetail problem = handler.handleConstraintViolation(ex, request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getProperties()).containsEntry("code", "validation-failed");
	}

	@Test
	@SuppressWarnings("NullAway") // intentional null detail to cover title fallback
	void handleApiException_usesTitleWhenMessageNull() {
		when(request.getRequestURI()).thenReturn("/api/x");

		ProblemDetail problem = handler.handleApiException(new ApiException.BadRequest(null), request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getDetail()).isEqualTo("Bad request");
		assertThat(problem.getProperties()).containsEntry("code", "bad-request");
	}

	@Test
	void handleApiException_recordsRateLimitMetric() {
		when(request.getRequestURI()).thenReturn("/api/orders");

		handler.handleApiException(new ApiException.TooManyRequests("slow down"), request);

		assertThat(meterRegistry.counter("shopstack.security.rate_limited", "reason", "too_many_requests").count())
			.isEqualTo(1.0);
	}

	@Test
	void handleApiException_recordsInvalidWebhookMetric() {
		when(request.getRequestURI()).thenReturn("/api/payments/webhook");

		handler.handleApiException(new ApiException.Forbidden("Invalid webhook secret."), request);

		assertThat(meterRegistry.counter("shopstack.security.webhook.invalid", "reason", "invalid_signature").count())
			.isEqualTo(1.0);
	}

	@Test
	void handleInvalidPropertyReference_returnsBadRequest() {
		when(request.getRequestURI()).thenReturn("/api/products");
		PropertyReferenceException ex = mock(PropertyReferenceException.class);

		ProblemDetail problem = handler.handleInvalidPropertyReference(ex, request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getTitle()).isEqualTo("Invalid request parameter");
		assertThat(problem.getProperties()).containsEntry("code", "invalid-parameter");
	}

	@Test
	void handleIllegalArgument_returnsBadRequest() {
		when(request.getRequestURI()).thenReturn("/api/products");

		ProblemDetail problem = handler.handleIllegalArgument(new IllegalArgumentException("bad sort"), request);

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getTitle()).isEqualTo("Invalid request parameter");
		assertThat(problem.getProperties()).containsEntry("code", "invalid-parameter");
	}

}
