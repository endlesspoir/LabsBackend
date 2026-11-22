package com.marketplace.backend.service.impl;

import com.marketplace.backend.dto.AddCartItemRequest;
import com.marketplace.backend.dto.ApplyPromoRequest;
import com.marketplace.backend.dto.CartResponse;
import com.marketplace.backend.dto.UpdateCartItemRequest;
import com.marketplace.backend.exception.BadRequestException;
import com.marketplace.backend.exception.CartItemNotFoundException;
import com.marketplace.backend.exception.ProductNotFoundException;
import com.marketplace.backend.exception.UserNotFoundException;
import com.marketplace.backend.mapper.CartMapper;
import com.marketplace.backend.model.Cart;
import com.marketplace.backend.model.CartItem;
import com.marketplace.backend.model.Product;
import com.marketplace.backend.model.PromoCode;
import com.marketplace.backend.model.User;
import com.marketplace.backend.repository.CartItemRepository;
import com.marketplace.backend.repository.CartRepository;
import com.marketplace.backend.repository.ProductRepository;
import com.marketplace.backend.repository.PromoCodeRepository;
import com.marketplace.backend.repository.UserRepository;
import com.marketplace.backend.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public CartResponse getCart(Long userId) {
        return CartMapper.toResponse(getOrCreateCart(userId));
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + request.getProductId()));

        CartItem existing = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .orElse(null);

        int newQuantity = (existing == null ? 0 : existing.getQuantity()) + request.getQuantity();
        validateStock(product, newQuantity);

        if (existing == null) {
            CartItem item = new CartItem()
                    .setCart(cart)
                    .setProduct(product)
                    .setQuantity(newQuantity);
            cart.getItems().add(item);
            cartItemRepository.save(item);
        } else {
            existing.setQuantity(newQuantity);
            cartItemRepository.save(existing);
        }

        cartRepository.save(cart);
        return CartMapper.toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(Long userId, Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found: " + itemId));

        validateStock(item.getProduct(), request.getQuantity());
        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);

        return CartMapper.toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse deleteItem(Long userId, Long itemId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new CartItemNotFoundException("Cart item not found: " + itemId));

        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        cartRepository.save(cart);

        return CartMapper.toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse applyPromo(Long userId, ApplyPromoRequest request) {
        Cart cart = getOrCreateCart(userId);
        String code = request.getCode().trim().toUpperCase(Locale.ROOT);

        PromoCode promoCode = promoCodeRepository.findByCodeIgnoreCase(code)
                .filter(promo -> Boolean.TRUE.equals(promo.getIsActive()))
                .orElseThrow(() -> new BadRequestException("Promo code is invalid or inactive: " + code));

        cart.setPromoCode(promoCode);
        cartRepository.save(cart);

        log.info("Applied promo code {} to cart {} (user {})", code, cart.getId(), userId);
        return CartMapper.toResponse(cart);
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new UserNotFoundException("User not found: " + userId));
            Cart cart = new Cart().setUser(user);
            return cartRepository.save(cart);
        });
    }

    private void validateStock(Product product, int requestedQuantity) {
        if (product.getStockQuantity() < requestedQuantity) {
            throw new BadRequestException("Insufficient stock for product '" + product.getTitle()
                    + "'. Available: " + product.getStockQuantity());
        }
    }
}
