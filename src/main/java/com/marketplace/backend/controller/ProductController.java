package com.marketplace.backend.controller;

import com.marketplace.backend.dto.ImageUploadResponse;
import com.marketplace.backend.dto.ProductPageResponse;
import com.marketplace.backend.dto.ProductQuery;
import com.marketplace.backend.dto.ProductRequest;
import com.marketplace.backend.dto.ProductResponse;
import com.marketplace.backend.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Каталог товаров и управление товарами")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Каталог товаров", description = "Поиск, фильтры, сортировка и пагинация на уровне БД; ответ кэшируется в Redis")
    public ProductPageResponse getProducts(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer limit,
            @RequestParam(required = false) String search,
            @RequestParam(name = "min_price", required = false) BigDecimal minPrice,
            @RequestParam(name = "max_price", required = false) BigDecimal maxPrice,
            @RequestParam(name = "min_rating", required = false) Double minRating,
            @RequestParam(name = "sort_by", required = false) String sortBy,
            @RequestParam(required = false) String order
    ) {
        ProductQuery query = new ProductQuery()
                .setPage(page)
                .setLimit(limit)
                .setSearch(search)
                .setMinPrice(minPrice)
                .setMaxPrice(maxPrice)
                .setMinRating(minRating)
                .setSortBy(sortBy)
                .setOrder(order)
                .normalize();

        return productService.getCatalog(query);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить товар по id")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать товар (admin)", description = "Сбрасывает кэш каталога")
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить товар (admin)", description = "Сбрасывает кэш каталога")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить товар (admin)", description = "Удаляет позиции корзин с товаром и сбрасывает кэш каталога")
    public void deleteProduct(@PathVariable Long id) {
        productService.delete(id);
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Загрузить изображения товара в MinIO (admin)")
    public ImageUploadResponse uploadProductImages(@RequestParam("files") List<MultipartFile> files) {
        return new ImageUploadResponse(productService.uploadImages(files));
    }
}
