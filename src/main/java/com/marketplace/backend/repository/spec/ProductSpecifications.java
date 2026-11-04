package com.marketplace.backend.repository.spec;

import com.marketplace.backend.dto.ProductQuery;
import com.marketplace.backend.model.Product;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Все фильтры каталога выполняются на уровне БД (SQL WHERE), без фильтрации в памяти.
 */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> withFilters(ProductQuery query) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (query.getSearch() != null && !query.getSearch().isBlank()) {
                String pattern = "%" + escapeLike(query.getSearch()) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\')
                ));
            }

            if (query.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), query.getMinPrice()));
            }

            if (query.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), query.getMaxPrice()));
            }

            if (query.getMinRating() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Double>get("rating"), query.getMinRating()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
