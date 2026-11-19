package com.marketplace.backend.service;

import com.marketplace.backend.dto.AddCartItemRequest;
import com.marketplace.backend.dto.ApplyPromoRequest;
import com.marketplace.backend.dto.CartResponse;
import com.marketplace.backend.dto.UpdateCartItemRequest;

public interface CartService {

    CartResponse getCart(Long userId);

    CartResponse addItem(Long userId, AddCartItemRequest request);

    CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request);

    CartResponse deleteItem(Long userId, Long itemId);

    CartResponse applyPromo(Long userId, ApplyPromoRequest request);
}
