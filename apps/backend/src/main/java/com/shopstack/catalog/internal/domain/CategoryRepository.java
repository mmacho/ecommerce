package com.shopstack.catalog.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CategoryRepository extends JpaSpecificationExecutor<Category>, JpaRepository<Category, UUID> {

	Optional<Category> findBySlug(String slug);

}
