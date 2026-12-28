package com.shopstack.perf;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

import io.gatling.javaapi.core.*;
import io.gatling.javaapi.http.*;
import java.time.Duration;

public class CatalogBrowseSimulation extends Simulation {

  private static final String baseUrl = System.getProperty("baseUrl", "http://localhost:8080");

  private final HttpProtocolBuilder httpProtocol = http.baseUrl(baseUrl)
      .acceptHeader("application/json")
      .contentTypeHeader("application/json")
      .userAgentHeader("ShopStack-Gatling/1.0");

  private final FeederBuilder<String> users = csv("data/users.csv").circular();

  private final ScenarioBuilder browseCatalog = scenario("Catalog browse smoke")
      .feed(users)
      .exec(
          http("login")
              .post("/api/auth/login")
              .body(StringBody("{\"email\":\"#{email}\",\"password\":\"#{password}\"}"))
              .check(status().is(200))
              .check(jsonPath("$.accessToken").saveAs("token")))
      .pause(Duration.ofMillis(300), Duration.ofSeconds(1))
      .exec(
          http("list products")
              .get("/api/products?page=0&size=9&sort=name,asc")
              .check(status().is(200)))
      .pause(Duration.ofMillis(200), Duration.ofMillis(800))
      .exec(
          http("product detail")
              .get("/api/products/aaaaaaaa-0000-0000-0000-000000000001")
              .check(status().in(200, 404)))
      .pause(Duration.ofMillis(200), Duration.ofMillis(800))
      .exec(
          http("get cart")
              .get("/api/cart")
              .header("Authorization", "Bearer #{token}")
              .check(status().is(200)));

  {
    setUp(browseCatalog.injectOpen(rampUsers(5).during(Duration.ofSeconds(10))))
        .protocols(httpProtocol)
        .assertions(
            global().failedRequests().percent().lt(5.0),
            global().successfulRequests().percent().gt(95.0),
            global().responseTime().percentile3().lt(1500));
  }
}
