package com.shopstack.catalog.internal.application.listcategories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.application.CategoryResponse;
import com.shopstack.catalog.internal.domain.CategoryRepository;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("List categories use case")
class ListCategoriesTest {

	@Mock
	private CategoryRepository repository;

	@InjectMocks
	private ListCategories useCase;

	@Test
	@DisplayName("maps categories to responses")
	void handle_mapsCategories() {
		Category category = mock(Category.class);
		when(category.getSlug()).thenReturn("tech");
		when(category.getName()).thenReturn("Tech");
		when(repository.findAll()).thenReturn(List.of(category));

		assertThat(useCase.handle(new ListCategoriesQuery())).containsExactly(new CategoryResponse("tech", "Tech"));
	}

}
