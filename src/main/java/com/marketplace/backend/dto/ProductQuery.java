package com.marketplace.backend.dto;

import com.marketplace.backend.exception.BadRequestException;
import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Нормализованные параметры каталога. cacheKey() используется как ключ кэша Redis.
 */
@Data
@Accessors(chain = true)
public class ProductQuery {

    private Integer page;
    private Integer limit;
    private String search;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double minRating;
    private String sortBy;
    private String order;

    public ProductQuery normalize() {
        if (page == null) {
            page = 1;
        }
        if (page < 1) {
            throw new BadRequestException("Query parameter 'page' must be >= 1");
        }

        if (limit == null) {
            limit = 12;
        }
        if (limit < 1 || limit > 100) {
            throw new BadRequestException("Query parameter 'limit' must be between 1 and 100");
        }

        if (search != null) {
            search = search.trim().toLowerCase(Locale.ROOT);
            if (search.isEmpty()) {
                search = null;
            }
        }

        if (minPrice != null && minPrice.signum() < 0) {
            throw new BadRequestException("Query parameter 'min_price' must be >= 0");
        }
        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new BadRequestException("Query parameter 'max_price' must be >= 0");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("Query parameter 'min_price' must be <= 'max_price'");
        }

        if (minRating != null && (minRating < 0.0 || minRating > 5.0)) {
            throw new BadRequestException("Query parameter 'min_rating' must be between 0 and 5");
        }

        String normalizedSort = sortBy == null ? "" : sortBy.trim().toLowerCase(Locale.ROOT);
        if (normalizedSort.isEmpty()) {
            sortBy = "created_at";
        } else if (normalizedSort.equals("price") || normalizedSort.equals("title") || normalizedSort.equals("created_at")) {
            sortBy = normalizedSort;
        } else {
            throw new BadRequestException("Query parameter 'sort_by' must be 'price' or 'title'");
        }

        String normalizedOrder = order == null ? "" : order.trim().toLowerCase(Locale.ROOT);
        if (normalizedOrder.isEmpty()) {
            order = "created_at".equals(sortBy) ? "desc" : "asc";
        } else if (normalizedOrder.equals("asc") || normalizedOrder.equals("desc")) {
            order = normalizedOrder;
        } else {
            throw new BadRequestException("Query parameter 'order' must be 'asc' or 'desc'");
        }

        return this;
    }

    /**
     * Каноническая query-строка: одинаковые параметры в любом порядке дают один и тот же ключ кэша.
     */
    public String cacheKey() {
        return "products?page=" + page
                + "&limit=" + limit
                + "&search=" + (search == null ? "" : search)
                + "&min_price=" + decimalKey(minPrice)
                + "&max_price=" + decimalKey(maxPrice)
                + "&min_rating=" + (minRating == null ? "" : minRating)
                + "&sort_by=" + sortBy
                + "&order=" + order;
    }

    private String decimalKey(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }
}
