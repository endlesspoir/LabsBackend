package com.marketplace.backend.mapper;

import com.marketplace.backend.dto.ProductRequest;
import com.marketplace.backend.dto.ProductResponse;
import com.marketplace.backend.model.Product;

import java.util.ArrayList;
import java.util.List;

public class ProductMapper {

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse()
                .setId(product.getId())
                .setTitle(product.getTitle())
                .setDescription(product.getDescription())
                .setPrice(product.getPrice())
                .setRating(product.getRating())
                .setImages(product.getImages() == null ? List.of() : new ArrayList<>(product.getImages()))
                .setStockQuantity(product.getStockQuantity())
                .setCreatedAt(product.getCreatedAt());
    }

    public static Product toEntity(ProductRequest request) {
        return new Product()
                .setTitle(request.getTitle().trim())
                .setDescription(request.getDescription().trim())
                .setPrice(request.getPrice())
                .setRating(request.getRating() == null ? 0.0 : request.getRating())
                .setImages(new ArrayList<>(request.getImages()))
                .setStockQuantity(request.getStockQuantity() == null ? 0 : request.getStockQuantity());
    }

    public static void updateEntity(Product product, ProductRequest request) {
        product.setTitle(request.getTitle().trim());
        product.setDescription(request.getDescription().trim());
        product.setPrice(request.getPrice());
        if (request.getRating() != null) {
            product.setRating(request.getRating());
        }
        product.setImages(new ArrayList<>(request.getImages()));
        if (request.getStockQuantity() != null) {
            product.setStockQuantity(request.getStockQuantity());
        }
    }
}
