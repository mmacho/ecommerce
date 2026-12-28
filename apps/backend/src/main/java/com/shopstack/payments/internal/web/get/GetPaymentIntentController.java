package com.shopstack.payments.internal.web.get;

import com.shopstack.payments.internal.application.get.GetPaymentIntentQuery;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQueryHandler;
import com.shopstack.payments.internal.web.dto.PaymentResponse;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PAYMENTS)
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment operations")
public class GetPaymentIntentController {

	private final GetPaymentIntentQueryHandler handler;

	@GetMapping("/{paymentIntentId}")
	@Operation(summary = "Get payment intent", description = "Returns a payment intent.",
			operationId = "getPaymentIntent")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Payment intent found",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "404", description = "Payment not found") })
	ResponseEntity<PaymentResponse> get(@PathVariable UUID paymentIntentId, @AuthenticationPrincipal Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		PaymentResponse response = PaymentResponse
			.from(handler.handle(new GetPaymentIntentQuery(paymentIntentId, user.id(), user.isAdmin())));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
