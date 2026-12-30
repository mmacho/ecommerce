package com.shopstack.identity.internal.application.bff.logout;

import org.jspecify.annotations.Nullable;

public record LogoutBffSessionCommand(@Nullable String sessionId) {
}
