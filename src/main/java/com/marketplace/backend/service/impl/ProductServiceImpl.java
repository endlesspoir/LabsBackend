package com.marketplace.backend.service.impl;

import com.marketplace.backend.dto.PageMeta;
import com.marketplace.backend.dto.ProductPageResponse;
import com.marketplace.backend.dto.ProductQuery;
import com.marketplace.backend.dto.ProductRequest;
import com.marketplace.backend.dto.ProductResponse;
import com.marketplace.backend.exception.ProductNotFoundException;
import com.marketplace.backend.mapper.ProductMapper;
import com.marketplace.backend.model.Product;
import com.marketplace.backend.repository.CartItemRepository;
import com.marketplace.backend.repository.ProductRepository;
import com.marketplace.backend.repository.spec.ProductSpecifications;
import com.marketplace.backend.service.ProductCatalogCache;
import com.marketplace.backend.service.ProductImageStorageService;
import com.marketplace.backend.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductImageStorageService productImageStorageService;
    private final ProductCatalogCache productCatalogCache;

    @Override
    @Transactional(readOnly = true)
    public ProductPageResponse getCatalog(ProductQuery query) {
        String cacheKey = query.cacheKey();

        ProductPageResponse cached = productCatalogCache.get(cacheKey);
        if (cached != null) {
            log.debug("Catalog cache hit: {}", cacheKey);
            return cached;
        }

        log.debug("Catalog cache miss, querying DB: {}", cacheKey);

        Pageable pageable = PageRequest.of(query.getPage() - 1, query.getLimit(), resolveSort(query));
        Page<Product> page = productRepository.findAll(ProductSpecifications.withFilters(query), pageable);

        List<ProductResponse> items = page.getContent().stream()
                .map(ProductMapper::toResponse)
                .toList();

        PageMeta meta = new PageMeta(
                page.getTotalElements(),
                page.getTotalPages(),
                query.getPage(),
                query.getLimit()
        );

        ProductPageResponse response = new ProductPageResponse(items, meta);
        productCatalogCache.put(cacheKey, response);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return ProductMapper.toResponse(findProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product saved = productRepository.save(ProductMapper.toEntity(request));
        productCatalogCache.evictAll();
        log.info("Created product: id={}, title={}", saved.getId(), saved.getTitle());
        return ProductMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        ProductMapper.updateEntity(product, request);
        Product saved = productRepository.save(product);
        productCatalogCache.evictAll();
        log.info("Updated product: id={}", saved.getId());
        return ProductMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = findProduct(id);

        // Обрабатываем внешний ключ cart_items.product_id (плюс ON DELETE CASCADE в БД).
        cartItemRepository.deleteAllByProductId(id);
        productRepository.delete(product);
        productCatalogCache.evictAll();

        log.info("Deleted product: id={}", id);
    }

    @Override
    public List<String> uploadImages(List<MultipartFile> files) {
        return productImageStorageService.uploadImages(files);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
    }

    private Sort resolveSort(ProductQuery query) {
        Sort.Direction direction = "desc".equals(query.getOrder())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        String property = switch (query.getSortBy()) {
            case "price" -> "price";
            case "title" -> "title";
            default -> "createdAt";
        };

        return Sort.by(direction, property).and(Sort.by(direction, "id"));
    }
}
