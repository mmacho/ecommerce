package com.shopstack.identity.internal.application.bff.startlogin;

import jakarta.validation.constraints.Size;

public record StartBffLoginQuery(@Size(max = 2048) String returnTo) {
}
