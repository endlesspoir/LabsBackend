package com.marketplace.backend.controller;

import com.marketplace.backend.dto.AddCartItemRequest;
import com.marketplace.backend.dto.ApplyPromoRequest;
import com.marketplace.backend.dto.CartResponse;
import com.marketplace.backend.dto.UpdateCartItemRequest;
import com.marketplace.backend.security.AuthenticatedUser;
import com.marketplace.backend.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Корзина текущего пользователя и применение промокода")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "Получить корзину текущего пользователя")
    public CartResponse getCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return cartService.getCart(user.id());
    }

    @PostMapping("/items")
    @Operation(summary = "Добавить товар в корзину")
    public CartResponse addItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        return cartService.addItem(user.id(), request);
    }

    @PatchMapping("/items/{id}")
    @Operation(summary = "Изменить количество товара в корзине")
    public CartResponse updateItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return cartService.updateItem(user.id(), id, request);
    }

    @DeleteMapping("/items/{id}")
    @Operation(summary = "Удалить товар из корзины")
    public CartResponse deleteItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id
    ) {
        return cartService.deleteItem(user.id(), id);
    }

    @PostMapping("/apply-promo")
    @Operation(summary = "Применить промокод", description = "Проверяет активный промокод (например SAVE10) и пересчитывает итоговую стоимость")
    public CartResponse applyPromo(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ApplyPromoRequest request
    ) {
        return cartService.applyPromo(user.id(), request);
    }
}
