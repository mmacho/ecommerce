package com.shopstack.cart.internal.domain;

import com.shopstack.shared.error.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "carts")
public class Cart {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false, unique = true)
  private UUID userId;

  @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<CartItem> items = new ArrayList<>();

  @Version private long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Cart() {
    // JPA
  }

  private Cart(UUID userId) {
    this.id = UUID.randomUUID();
    this.userId = userId;
  }

  public static Cart forUser(UUID userId) {
    return new Cart(userId);
  }

  @PrePersist
  void onCreate() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = Instant.now();
  }

  public void addItem(UUID productId, String productName, BigDecimal unitPrice, int quantity) {
    if (quantity <= 0) {
      throw new ApiException.BadRequest("Quantity must be positive.");
    }
    Optional<CartItem> existing =
        items.stream().filter(item -> item.getProductId().equals(productId)).findFirst();
    if (existing.isPresent()) {
      existing.get().increase(quantity);
    } else {
      CartItem item = new CartItem(productId, productName, unitPrice, quantity);
      item.attachTo(this);
      items.add(item);
    }
  }

  public void changeQuantity(UUID productId, int quantity) {
    CartItem item = requireItem(productId);
    if (quantity <= 0) {
      items.remove(item);
    } else {
      item.changeQuantity(quantity);
    }
  }

  public void removeItem(UUID productId) {
    items.remove(requireItem(productId));
  }

  public void clear() {
    items.clear();
  }

  public BigDecimal total() {
    return items.stream().map(CartItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  private CartItem requireItem(UUID productId) {
    return items.stream()
        .filter(item -> item.getProductId().equals(productId))
        .findFirst()
        .orElseThrow(
            () -> new ApiException.NotFound("Product %s is not in the cart".formatted(productId)));
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public List<CartItem> getItems() {
    return Collections.unmodifiableList(items);
  }

  public boolean isEmpty() {
    return items.isEmpty();
  }
}
