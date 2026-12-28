package com.shopstack.catalog.internal.application.reservestock;

import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.catalog.internal.application.ProductSnapshotMapper;
import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReserveStock {

	private final ProductFinder productFinder;

	private final ProductRepository repository;

	private final ProductSnapshotMapper snapshotMapper;

	@Transactional
	public ProductSnapshot handle(ReserveStockCommand command) {
		Product product = productFinder.activeById(command.productId());
		product.reserve(command.quantity());
		repository.flush();
		return snapshotMapper.toSnapshot(product);
	}

}
