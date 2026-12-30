package com.shopstack.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.application.additem.AddCartItemCommand;
import com.shopstack.cart.internal.application.additem.AddCartItemCommandHandler;
import com.shopstack.cart.internal.application.changequantity.ChangeCartItemQuantityCommand;
import com.shopstack.cart.internal.application.changequantity.ChangeCartItemQuantityCommandHandler;
import com.shopstack.cart.internal.application.getcart.GetCartQuery;
import com.shopstack.cart.internal.application.getcart.GetCartQueryHandler;
import com.shopstack.cart.internal.application.removeitem.RemoveCartItemCommand;
import com.shopstack.cart.internal.application.removeitem.RemoveCartItemCommandHandler;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.shared.error.ApiException;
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
@DisplayName("Cart Item Module IT")
class CartItemModuleIT {

	@Autowired
	AddCartItemCommandHandler addCartItem;

	@Autowired
	GetCartQueryHandler getCart;

	@Autowired
	ChangeCartItemQuantityCommandHandler changeQuantity;

	@Autowired
	RemoveCartItemCommandHandler removeCartItem;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	CatalogApi catalogApi;

	@Test
	void addsItemsAndReturnsCart() {
		UUID userId = UUID.randomUUID();
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000001");
		ensureUser(userId);
		ensureProduct(productId, "Keyboard");
		when(catalogApi.getProduct(productId))
			.thenReturn(new ProductSnapshot(productId, "Keyboard", new BigDecimal("99.90"), 10));

		addCartItem.handle(new AddCartItemCommand(userId, productId, 2));

		CartResponse cart = getCart.handle(new GetCartQuery(userId));
		assertThat(cart.itemCount()).isEqualTo(2);
		assertThat(cart.total()).isEqualByComparingTo("199.80");
	}

	@Test
	void returnsEmptyCartWhenMissing() {
		CartResponse cart = getCart.handle(new GetCartQuery(UUID.randomUUID()));

		assertThat(cart.items()).isEmpty();
		assertThat(cart.itemCount()).isZero();
		assertThat(cart.total()).isEqualByComparingTo("0.00");
	}

	@Test
	void changesQuantityAndRemovesWhenZero() {
		UUID userId = UUID.randomUUID();
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000002");
		ensureUser(userId);
		ensureProduct(productId, "Mouse");
		when(catalogApi.getProduct(productId))
			.thenReturn(new ProductSnapshot(productId, "Mouse", new BigDecimal("25.00"), 10));

		addCartItem.handle(new AddCartItemCommand(userId, productId, 1));
		CartResponse cart = getCart.handle(new GetCartQuery(userId));
		changeQuantity.handle(new ChangeCartItemQuantityCommand(userId, productId, 3, cart.version()));

		CartResponse updated = getCart.handle(new GetCartQuery(userId));
		assertThat(updated.itemCount()).isEqualTo(3);

		changeQuantity.handle(new ChangeCartItemQuantityCommand(userId, productId, 0, updated.version()));
		CartResponse emptied = getCart.handle(new GetCartQuery(userId));
		assertThat(emptied.items()).isEmpty();
	}

	@Test
	void removeMissingCartFails() {
		assertThatThrownBy(
				() -> removeCartItem.handle(new RemoveCartItemCommand(UUID.randomUUID(), UUID.randomUUID(), 0L)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	void rejectsQuantityAboveStock() {
		UUID userId = UUID.randomUUID();
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000004");
		ensureUser(userId);
		ensureProduct(productId, "Monitor");
		when(catalogApi.getProduct(productId))
			.thenReturn(new ProductSnapshot(productId, "Monitor", new BigDecimal("200.00"), 2));

		addCartItem.handle(new AddCartItemCommand(userId, productId, 1));
		CartResponse cart = getCart.handle(new GetCartQuery(userId));

		assertThatThrownBy(
				() -> changeQuantity.handle(new ChangeCartItemQuantityCommand(userId, productId, 5, cart.version())))
			.isInstanceOf(ApiException.Conflict.class);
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