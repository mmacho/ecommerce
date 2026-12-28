package com.shopstack.identity.internal.domain;

public enum UserRole {

	USER, ADMIN;

	public static String roleHierarchy() {
		return "ROLE_ADMIN > ROLE_USER";
	}

}
