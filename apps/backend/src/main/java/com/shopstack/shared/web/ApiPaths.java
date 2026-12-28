package com.shopstack.shared.web;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ApiPaths {

	public static final String PRODUCTS = "/api/products";

	public static final String PRODUCT_BY_ID = "/{id}";

	public static final String CATEGORIES = "/api/categories";

	public static final String CART = "/api/cart";

	public static final String CART_ITEMS = "/items";

	public static final String CART_ITEM_BY_PRODUCT = "/items/{productId}";

	public static final String ORDERS = "/api/orders";

	public static final String ORDER_BY_ID = "/{id}";

	public static final String ORDER_CANCEL = "/{id}/cancel";

	public static final String AUTH = "/api/auth";

	public static final String AUTH_REGISTER = "/register";

	public static final String AUTH_LOGIN = "/login";

	public static final String AUTH_ME = "/me";

	public static final String NOTIFICATIONS = "/api/notifications";

	public static final String NOTIFICATIONS_UNREAD_COUNT = "/unread-count";

	public static final String NOTIFICATION_READ = "/{id}/read";

	public static final String PAYMENTS = "/api/payments";

	public static final String PAYMENT_BY_ID = "/{paymentIntentId}";

	public static final String PAYMENT_SIMULATE = "/{paymentIntentId}/simulate";

	public static final String PAYMENT_WEBHOOK = "/webhook";

}
