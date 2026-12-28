package com.shopstack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulith;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Entry point of the ShopStack modular monolith.
 *
 * <p>
 * {@link EnableAsync} is required because Spring Modulith's
 * {@code @ApplicationModuleListener} processes domain events asynchronously by default.
 */
@EnableAsync
@Modulith(systemName = "ShopStack", sharedModules = "shared")
@SpringBootApplication
public class ShopApplication {

	public static void main(String[] args) {
		SpringApplication.run(ShopApplication.class, args);
	}

}
