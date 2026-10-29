package com.marketplace.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class ProductResponse {

    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private Double rating;
    private List<String> images;
    private Integer stockQuantity;
    private Instant createdAt;
}
