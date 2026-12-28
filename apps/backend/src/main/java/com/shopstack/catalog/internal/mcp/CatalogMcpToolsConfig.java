package com.shopstack.catalog.internal.mcp;

import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
import com.shopstack.catalog.internal.application.search.SearchProductsQueryHandler;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers catalog MCP tools only when explicitly enabled.
 *
 * <p>
 * Disabled by default to keep the MCP surface fail-closed.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "shopstack.mcp.enabled", havingValue = "true")
public class CatalogMcpToolsConfig {

	@Bean
	CatalogMcpTools catalogMcpTools(SearchProductsQueryHandler searchProducts, FindProductQueryHandler findProduct) {
		return new CatalogMcpTools(searchProducts, findProduct);
	}

	@Bean
	ToolCallbackProvider catalogMcpToolCallbackProvider(CatalogMcpTools catalogMcpTools) {
		return MethodToolCallbackProvider.builder().toolObjects(catalogMcpTools).build();
	}

}
