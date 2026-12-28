package com.shopstack.catalog.internal.application.listcategories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.CategoryResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("List categories query handler")
class ListCategoriesQueryHandlerTest {

	@Mock
	private ListCategories useCase;

	@InjectMocks
	private ListCategoriesQueryHandler handler;

	@Test
	@DisplayName("delegates to list categories use case")
	void handle_delegates() {
		ListCategoriesQuery query = new ListCategoriesQuery();
		List<CategoryResponse> expected = List.of(new CategoryResponse("tech", "Tech"));
		when(useCase.handle(query)).thenReturn(expected);

		assertThat(handler.handle(query)).isSameAs(expected);
	}

}
