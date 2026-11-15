package com.marketplace.backend.service;

import com.marketplace.backend.dto.ProductPageResponse;

public interface ProductCatalogCache {

    ProductPageResponse get(String key);

    void put(String key, ProductPageResponse value);

    void evictAll();
}
