package com.scalecart.order.service;

import com.scalecart.common.error.ApiException;
import com.scalecart.order.domain.*;
import com.scalecart.order.dto.OrderDtos.*;
import com.scalecart.order.port.ProductCatalogPort;
import com.scalecart.order.repository.CartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class CartService {
    private final CartRepository carts;
    private final ProductCatalogPort catalog;
    public CartService(CartRepository carts, ProductCatalogPort catalog) {
        this.carts = carts;
        this.catalog = catalog;
    }
    @Transactional public Cart getOrCreateCart(Long userId) {
        return carts.findByUserId(userId).orElseGet(() -> carts.save(new Cart(userId)));
    }
    @Transactional public CartResponse getCart(Long userId) {
        return toResponse(getOrCreateCart(userId));
    }
    @Transactional public CartResponse addItem(Long userId, AddItemRequest r) {
        catalog.getProduct(r.productId());
        Cart cart = getOrCreateCart(userId);
        cart.getItems().stream().filter(i -> i.getProductId().equals(r.productId())).findFirst().ifPresentOrElse(i -> i.setQuantity(Math.min(100, i.getQuantity() + r.quantity())),() -> cart.getItems().add(new CartItem(cart, r.productId(), r.quantity())));
        return toResponse(carts.save(cart));
    }
    @Transactional public CartResponse updateItem(Long userId, Long productId, int quantity) {
        Cart cart = getOrCreateCart(userId);
        var item = cart.getItems().stream().filter(i -> i.getProductId().equals(productId)).findFirst().orElseThrow(() -> ApiException.notFound("Cart item not found: " + productId));
        item.setQuantity(quantity);
        return toResponse(carts.save(cart));
    }
    @Transactional public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getOrCreateCart(userId);
        cart.getItems().removeIf(i -> i.getProductId().equals(productId));
        return toResponse(carts.save(cart));
    }
    public CartResponse toResponse(Cart cart) {
        var infos = catalog.getProducts(cart.getItems().stream().map(CartItem::getProductId).toList());
        List<CartItemResponse> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var i : cart.getItems()) {
            var info = infos.get(i.getProductId());
            if (info == null) continue;
            BigDecimal line = info.price().multiply(BigDecimal.valueOf(i.getQuantity()));
            total = total.add(line);
            items.add(new CartItemResponse(i.getProductId(), info.name(), info.price(), i.getQuantity(), line));
        }
        return new CartResponse(cart.getId(), items, total);
    }
}
