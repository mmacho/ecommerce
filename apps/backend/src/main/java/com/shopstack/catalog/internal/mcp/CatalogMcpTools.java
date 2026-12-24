package com.shopstack.catalog.internal.mcp;

import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.service.ProductFilter;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;

/**
 * Read-only MCP tools exposing catalog queries to AI agents.
 *
 * <p>Intentionally limited to catalog reads; no cart/order/payment mutations.
 */
public class CatalogMcpTools {

  private static final int DEFAULT_SIZE = 10;
  private static final int MAX_SIZE = 50;

  private final CatalogService catalog;

  public CatalogMcpTools(CatalogService catalog) {
    this.catalog = catalog;
  }

  @Tool(
      description =
          "Search active catalog products by free-text query and/or category slug. "
              + "Returns read-only product summaries.")
  public List<ProductSummary> searchProducts(
      @ToolParam(
              description = "Free-text query matched against product name/description",
              required = false)
          String query,
      @ToolParam(description = "Category slug filter (e.g. books)", required = false)
          String categorySlug,
      @ToolParam(description = "Zero-based page index", required = false) Integer page,
      @ToolParam(description = "Page size (max 50)", required = false) Integer size) {
    int safePage = page == null || page < 0 ? 0 : page;
    int requestedSize = size == null || size <= 0 ? DEFAULT_SIZE : size;
    int safeSize = Math.min(requestedSize, MAX_SIZE);
    ProductFilter filter = new ProductFilter(query, categorySlug, null, null, null);
    return catalog
        .search(filter, PageRequest.of(safePage, safeSize))
        .map(ProductSummary::from)
        .getContent();
  }

  @Tool(description = "Get details for a single active product by its UUID.")
  public ProductSummary getProductDetails(@ToolParam(description = "Product UUID") UUID productId) {
    return ProductSummary.from(catalog.getEntity(productId));
  }

  /** Read-only product view exposed to MCP clients (no JPA entity leakage). */
  public record ProductSummary(
      UUID id,
      String name,
      String slug,
      String description,
      BigDecimal price,
      int stock,
      String categorySlug,
      String categoryName) {

    static ProductSummary from(Product product) {
      return new ProductSummary(
          product.getId(),
          product.getName(),
          product.getSlug(),
          product.getDescription(),
          product.getPrice(),
          product.getStock(),
          product.getCategory().getSlug(),
          product.getCategory().getName());
    }
  }
}
