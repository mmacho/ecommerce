package com.shopstack.catalog.internal.web.find;

import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.find.FindProductQuery;
import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import com.shopstack.shared.web.FieldSelector;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PRODUCTS)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Catalog product operations")
public class GetProductController {

	private final FindProductQueryHandler handler;

	@GetMapping("/{id}")
	@Operation(summary = "Get product",
			description = "Returns a product by id. Supports dynamic field projection via 'fields'.",
			operationId = "getProduct")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Product found",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "400", description = "Invalid fields"),
			@ApiResponse(responseCode = "404", description = "Product not found") })
	ResponseEntity<Object> get(@Parameter(description = "Product id") @PathVariable UUID id,
			@Parameter(description = "Comma-separated fields to return (default: all)",
					example = "id,name,price,stock") @RequestParam(required = false) String fields) {
		ProductResponse response = handler.handle(new FindProductQuery(id));
		return ResponseEntity.ok()
			.eTag(Etags.fromVersion(response.version()))
			.body(FieldSelector.select(response, fields));
	}

}
