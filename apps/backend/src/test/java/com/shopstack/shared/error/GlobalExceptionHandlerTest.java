package com.shopstack.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  private HttpServletRequest request(String uri) {
    HttpServletRequest request = mock(HttpServletRequest.class);
    when(request.getRequestURI()).thenReturn(uri);
    return request;
  }

  @Test
  void handleApiException_returnsProblemDetail() {
    ProblemDetail problem =
        handler.handleApiException(
            new ApiException.NotFound("missing"), request("/api/products/1"));

    assertThat(problem.getStatus()).isEqualTo(404);
    assertThat(problem.getTitle()).isEqualTo("Resource not found");
    assertThat(problem.getDetail()).isEqualTo("missing");
    assertThat(problem.getProperties()).containsEntry("code", "resource-not-found");
  }

  @Test
  void handleValidation_returnsFieldErrors() {
    BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "req");
    binding.addError(new FieldError("req", "name", "must not be blank"));
    MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, binding);

    ProblemDetail problem = handler.handleValidation(ex, request("/api/products"));

    assertThat(problem.getStatus()).isEqualTo(400);
    assertThat(problem.getProperties()).containsEntry("code", "validation-failed");
    assertThat(problem.getProperties()).containsKey("errors");
  }

  @Test
  void handleUnreadableBody_returnsBadRequest() {
    ProblemDetail problem =
        handler.handleUnreadableBody(
            new HttpMessageNotReadableException("bad", (Throwable) null, null),
            request("/api/products"));

    assertThat(problem.getStatus()).isEqualTo(400);
    assertThat(problem.getProperties()).containsEntry("code", "malformed-json");
  }

  @Test
  void handleOptimisticLock_returnsConflict() {
    ProblemDetail problem =
        handler.handleOptimisticLock(
            new OptimisticLockingFailureException("conflict"), request("/api/cart/items"));

    assertThat(problem.getStatus()).isEqualTo(409);
    assertThat(problem.getProperties()).containsEntry("code", "optimistic-lock");
  }

  @Test
  void handleUnexpected_returnsInternalError() {
    ProblemDetail problem =
        handler.handleUnexpected(new RuntimeException("boom"), request("/api/x"));

    assertThat(problem.getStatus()).isEqualTo(500);
    assertThat(problem.getProperties()).containsEntry("code", "internal-error");
  }
}
