package com.shopstack.payments.internal.web.simulate;

import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommand;
import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommandHandler;
import com.shopstack.payments.internal.web.dto.PaymentResponse;
import com.shopstack.payments.internal.web.dto.SimulatePaymentRequest;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PAYMENTS)
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment operations")
public class SimulatePaymentController {

	private final SimulatePaymentCommandHandler handler;

	@PostMapping("/{paymentIntentId}/simulate")
	@Operation(summary = "Simulate payment", description = "Simulates payment processing. Requires If-Match ETag.",
			operationId = "simulatePayment")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Payment simulated",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "404", description = "Payment not found"),
			@ApiResponse(responseCode = "412", description = "Precondition failed (stale version)"),
			@ApiResponse(responseCode = "428", description = "Precondition required (missing If-Match)") })
	ResponseEntity<PaymentResponse> simulate(@PathVariable UUID paymentIntentId,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@Valid @RequestBody SimulatePaymentRequest request, @AuthenticationPrincipal Jwt jwt) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		CurrentUser user = CurrentUser.from(jwt);
		PaymentResponse response = PaymentResponse.from(handler.handle(new SimulatePaymentCommand(paymentIntentId,
				expectedVersion, user.id(), user.isAdmin(), request.cardNumber(), request.scenario())));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
