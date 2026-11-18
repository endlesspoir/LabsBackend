package com.marketplace.backend.mapper;

import com.marketplace.backend.dto.CartItemResponse;
import com.marketplace.backend.dto.CartResponse;
import com.marketplace.backend.model.Cart;
import com.marketplace.backend.model.CartItem;
import com.marketplace.backend.model.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class CartMapper {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public static CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .sorted(Comparator.comparing(CartItem::getId, Comparator.nullsLast(Long::compareTo)))
                .map(CartMapper::toItemResponse)
                .toList();

        BigDecimal subtotal = items.stream()
                .map(CartItemResponse::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean promoActive = cart.getPromoCode() != null
                && Boolean.TRUE.equals(cart.getPromoCode().getIsActive());
        int discountPercentage = promoActive ? cart.getPromoCode().getDiscountPercentage() : 0;

        BigDecimal discountAmount = subtotal
                .multiply(BigDecimal.valueOf(discountPercentage))
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

        return new CartResponse()
                .setId(cart.getId())
                .setItems(items)
                .setSubtotal(subtotal)
                .setPromoCode(promoActive ? cart.getPromoCode().getCode().toUpperCase(Locale.ROOT) : null)
                .setDiscountPercentage(discountPercentage)
                .setDiscountAmount(discountAmount)
                .setTotal(total);
    }

    private static CartItemResponse toItemResponse(CartItem item) {
        Product product = item.getProduct();
        BigDecimal lineTotal = product.getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);

        String image = product.getImages() != null && !product.getImages().isEmpty()
                ? product.getImages().get(0)
                : null;

        return new CartItemResponse()
                .setId(item.getId())
                .setProductId(product.getId())
                .setTitle(product.getTitle())
                .setImage(image)
                .setPrice(product.getPrice())
                .setQuantity(item.getQuantity())
                .setLineTotal(lineTotal);
    }
}
