package com.shopkart.controller;

import com.shopkart.dto.shopping.ShoppingDtos.*;
import com.shopkart.service.ShoppingService;
import com.shopkart.service.CheckoutService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.validation.annotation.Validated;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1")
@Validated
public class ShoppingController {

    private final ShoppingService shopping;
    private final CheckoutService checkout;

    public ShoppingController(
        ShoppingService shopping,
        CheckoutService checkout
    ) {

        this.shopping = shopping;
        this.checkout = checkout;
    }

    private long user(Authentication auth) {

        return shopping.userId(auth.getName());
    }

    @PostMapping("/cart/guest/quote")
    public Object guest(
        @Valid @RequestBody GuestCartRequest request
    ) {

        return shopping.guestCart(request);
    }

    @GetMapping("/cart")
    public Object cart(Authentication auth) {

        return shopping.cart(user(auth));
    }

    @PostMapping("/cart/items")
    public Object add(
        Authentication auth,
        @Valid @RequestBody CartRequest request
    ) {

        return shopping.add(user(auth), request);
    }

    @PutMapping("/cart/items/{variantId}")
    public Object update(
        Authentication auth,
        @PathVariable @Positive long variantId,
        @Valid @RequestBody QuantityRequest request
    ) {

        return shopping.update(
            user(auth), variantId, request.quantity()
        );
    }

    @DeleteMapping("/cart/items/{variantId}")
    public Object remove(
        Authentication auth,
        @PathVariable @Positive long variantId
    ) {

        return shopping.remove(user(auth), variantId);
    }

    @PostMapping("/cart/merge")
    public Object merge(
        Authentication auth,
        @Valid @RequestBody MergeRequest request
    ) {

        return shopping.merge(user(auth), request);
    }

    @GetMapping("/wishlist")
    public Object wishlist(Authentication auth) {

        return shopping.wishlist(user(auth));
    }

    @PutMapping("/wishlist/{productId}")
    public Object addWishlist(
        Authentication auth,
        @PathVariable @Positive long productId
    ) {

        return shopping.addWishlist(
            user(auth), productId
        );
    }

    @DeleteMapping("/wishlist/{productId}")
    public Object removeWishlist(
        Authentication auth,
        @PathVariable @Positive long productId
    ) {

        return shopping.removeWishlist(
            user(auth), productId
        );
    }

    @GetMapping("/addresses")
    public Object addresses(Authentication auth) {

        return shopping.addresses(user(auth));
    }

    @PostMapping("/addresses")
    public Object addAddress(
        Authentication auth,
        @Valid @RequestBody AddressRequest request
    ) {

        return shopping.saveAddress(
            user(auth), null, request
        );
    }

    @PutMapping("/addresses/{id}")
    public Object updateAddress(
        Authentication auth,
        @PathVariable @Positive long id,
        @Valid @RequestBody AddressRequest request
    ) {

        return shopping.saveAddress(
            user(auth), id, request
        );
    }

    @DeleteMapping("/addresses/{id}")
    public Object deleteAddress(
        Authentication auth,
        @PathVariable @Positive long id
    ) {

        return shopping.deleteAddress(user(auth), id);
    }

    @PostMapping("/checkout/quote")
    public Object quote(
        Authentication auth,
        @Valid @RequestBody CheckoutRequest request
    ) {

        return checkout.quote(user(auth), request);
    }

    @PostMapping("/checkout/reserve")
    public Object reserve(
        Authentication auth,
        @Valid @RequestBody CheckoutRequest request
    ) {

        return checkout.reserve(user(auth), request);
    }

    @DeleteMapping("/checkout/{id}")
    public ResponseEntity<Void> cancel(
        Authentication auth,
        @PathVariable String id
    ) {

        checkout.cancel(user(auth), id);

        return ResponseEntity.noContent().build();
    }
}