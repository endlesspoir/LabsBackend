package com.marketplace.backend.service;

import com.marketplace.backend.dto.ProductPageResponse;
import com.marketplace.backend.dto.ProductQuery;
import com.marketplace.backend.dto.ProductRequest;
import com.marketplace.backend.dto.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductService {

    ProductPageResponse getCatalog(ProductQuery query);

    ProductResponse getById(Long id);

    ProductResponse create(ProductRequest request);

    ProductResponse update(Long id, ProductRequest request);

    void delete(Long id);

    List<String> uploadImages(List<MultipartFile> files);
}
