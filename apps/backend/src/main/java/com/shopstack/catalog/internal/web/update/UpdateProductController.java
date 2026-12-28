package com.shopstack.catalog.internal.web.update;

import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.update.UpdateProductCommand;
import com.shopstack.catalog.internal.application.update.UpdateProductCommandHandler;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PRODUCTS)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Catalog product operations")
public class UpdateProductController {

	private final UpdateProductCommandHandler handler;

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Update product", description = "Updates an existing product. Requires If-Match ETag.",
			operationId = "updateProduct")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Product updated",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "404", description = "Product not found"),
			@ApiResponse(responseCode = "412", description = "Precondition failed (stale version)"),
			@ApiResponse(responseCode = "428", description = "Precondition required (missing If-Match)") })
	ResponseEntity<ProductResponse> update(@Parameter(description = "Product id") @PathVariable UUID id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@Valid @RequestBody UpdateProductRequest request) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		ProductResponse updated = handler.handle(new UpdateProductCommand(id, expectedVersion, request.name(),
				request.description(), request.price(), request.stock(), request.categorySlug()));
		return ResponseEntity.ok().eTag(Etags.fromVersion(updated.version())).body(updated);
	}

}
