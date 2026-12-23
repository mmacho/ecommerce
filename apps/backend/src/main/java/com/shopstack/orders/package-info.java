@ApplicationModule(
    allowedDependencies = {"catalog :: api", "payments :: api", "payments :: events", "shared"})
@NullMarked
package com.shopstack.orders;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
