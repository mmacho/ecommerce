package com.shopstack.catalog.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "categories", schema = "catalog")
public class Category extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotBlank
	@Size(max = 80)
	@Column(nullable = false, unique = true, length = 80)
	private String slug;

	@NotBlank
	@Size(max = 120)
	@Column(nullable = false, length = 120)
	private String name;

	public Category(String slug, String name) {
		this.id = Uuids.v7();
		this.slug = slug;
		this.name = name;
	}

}
