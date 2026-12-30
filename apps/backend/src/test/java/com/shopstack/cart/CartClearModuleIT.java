package com.shopstack.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.application.additem.AddCartItemCommand;
import com.shopstack.cart.internal.application.additem.AddCartItemCommandHandler;
import com.shopstack.cart.internal.application.clearcart.ClearCartCommand;
import com.shopstack.cart.internal.application.clearcart.ClearCartCommandHandler;
import com.shopstack.cart.internal.application.getcart.GetCartQuery;
import com.shopstack.cart.internal.application.getcart.GetCartQueryHandler;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Cart Clear Module IT")
class CartClearModuleIT {

	@Autowired
	AddCartItemCommandHandler addCartItem;

	@Autowired
	ClearCartCommandHandler clearCart;

	@Autowired
	GetCartQueryHandler getCart;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	CatalogApi catalogApi;

	@Test
	void clearsExistingCart() {
		UUID userId = UUID.randomUUID();
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000003");
		ensureUser(userId);
		ensureProduct(productId, "Headset");
		when(catalogApi.getProduct(productId))
			.thenReturn(new ProductSnapshot(productId, "Headset", new BigDecimal("59.00"), 10));

		addCartItem.handle(new AddCartItemCommand(userId, productId, 1));
		clearCart.handle(new ClearCartCommand(userId));

		CartResponse cart = getCart.handle(new GetCartQuery(userId));
		assertThat(cart.items()).isEmpty();
	}

	@Test
	void clearIsIdempotentWhenCartMissing() {
		UUID userId = UUID.randomUUID();

		clearCart.handle(new ClearCartCommand(userId));

		CartResponse cart = getCart.handle(new GetCartQuery(userId));
		assertThat(cart.items()).isEmpty();
	}

	private void ensureUser(UUID userId) {
		jdbc.update(
				"insert into identity.users (id, email, password_hash, display_name, role, version, created_at, updated_at) values (?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				userId, userId + "@test.dev", "hash", "Test User", "USER", 0L);
	}

	private void ensureProduct(UUID productId, String name) {
		UUID categoryId = UUID.fromString("00000000-0000-7000-8000-000000000099");
		jdbc.update(
				"insert into catalog.categories (id, slug, name, version, created_at, updated_at) values (?,?,?,?,now(),now()) on conflict (id) do nothing",
				categoryId, "test-cat", "Test Cat", 0L);
		jdbc.update(
				"insert into catalog.products (id, name, slug, description, price, stock, category_id, active, version, created_at, updated_at) values (?,?,?,?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				productId, name, "slug-" + productId, "desc", new BigDecimal("10.00"), 100, categoryId, true, 0L);
	}

}