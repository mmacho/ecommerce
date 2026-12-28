package com.shopstack.catalog.internal.web.create;

import com.shopstack.catalog.internal.application.create.CreateProductCommand;
import com.shopstack.catalog.internal.application.create.CreateProductCommandHandler;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PRODUCTS)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Catalog product operations")
public class CreateProductController {

	private final CreateProductCommandHandler handler;

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Create product", description = "Creates a new catalog product.",
			operationId = "createProduct")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({ @ApiResponse(responseCode = "201", description = "Product created"),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "409", description = "Conflict") })
	ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
		ProductResponse created = handler.handle(new CreateProductCommand(request.name(), request.slug(),
				request.description(), request.price(), request.stock(), request.categorySlug()));
		return ResponseEntity.created(URI.create(ApiPaths.PRODUCTS + "/" + created.id())).body(created);
	}

}
