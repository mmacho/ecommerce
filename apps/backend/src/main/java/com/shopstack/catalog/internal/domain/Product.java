package com.shopstack.catalog.internal.domain;

import com.shopstack.shared.error.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {

  @Id private UUID id;

  @Column(nullable = false, length = 160)
  private String name;

  @Column(nullable = false, unique = true, length = 180)
  private String slug;

  @Column(nullable = false, length = 2000)
  private String description;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal price;

  @Column(nullable = false)
  private int stock;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private Category category;

  @Column(nullable = false)
  private boolean active;

  /**
   * Optimistic locking guard. Two concurrent checkouts that read the same stock cannot both commit:
   * the loser gets an {@code OptimisticLockingFailureException} and the whole order rolls back.
   */
  @Version private long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Product() {
    // JPA
  }

  public Product(
      String name,
      String slug,
      String description,
      BigDecimal price,
      int stock,
      Category category) {
    this.id = UUID.randomUUID();
    this.name = name;
    this.slug = slug;
    this.description = description;
    this.price = price;
    this.stock = stock;
    this.category = category;
    this.active = true;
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

  /** Decrements stock or fails with a domain conflict. Called inside the order transaction. */
  public void reserve(int quantity) {
    if (quantity <= 0) {
      throw new ApiException.BadRequest("Quantity must be positive.");
    }
    if (stock < quantity) {
      throw new ApiException.Conflict(
          "Not enough stock for '%s': requested %d, available %d".formatted(name, quantity, stock));
    }
    this.stock -= quantity;
  }

  /** Compensates a previous reservation (payment failed or order cancelled). */
  public void release(int quantity) {
    if (quantity <= 0) {
      throw new ApiException.BadRequest("Quantity must be positive.");
    }
    this.stock += quantity;
  }

  public void updateDetails(
      String name, String description, BigDecimal price, int stock, Category category) {
    if (stock < 0) {
      throw new ApiException.BadRequest("Stock cannot be negative.");
    }
    this.name = name;
    this.description = description;
    this.price = price;
    this.stock = stock;
    this.category = category;
  }

  public void deactivate() {
    this.active = false;
  }

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getSlug() {
    return slug;
  }

  public String getDescription() {
    return description;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public int getStock() {
    return stock;
  }

  public Category getCategory() {
    return category;
  }

  public boolean isActive() {
    return active;
  }

  public long getVersion() {
    return version;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
