package com.shopstack.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
@DisplayName("Global Exception Handler")
class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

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

}
