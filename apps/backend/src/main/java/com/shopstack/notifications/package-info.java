@ApplicationModule(allowedDependencies = { "orders :: events", "payments :: events", "shared" })
@NullMarked
package com.shopstack.notifications;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
