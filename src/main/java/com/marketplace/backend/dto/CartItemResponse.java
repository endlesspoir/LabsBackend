package com.marketplace.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class CartItemResponse {

    private Long id;
    private Long productId;
    private String title;
    private String image;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal lineTotal;
}
