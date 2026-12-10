package com.shopkart.controller;

import com.shopkart.dto.payment.PaymentDtos.*;
import com.shopkart.service.PaymentService;
import com.shopkart.service.PaymentTransactionService;
import com.shopkart.service.ShoppingService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService payments;
    private final PaymentTransactionService transactions;
    private final ShoppingService shopping;

    public PaymentController(
        PaymentService payments,
        PaymentTransactionService transactions,
        ShoppingService shopping
    ) {

        this.payments = payments;
        this.transactions = transactions;
        this.shopping = shopping;
    }

    private long userId(Authentication auth) {

        return shopping.userId(auth.getName());
    }

    @PostMapping("/create-order")
    public Object createOrder(

        Authentication auth,

        @Valid @RequestBody
        CreatePaymentRequest request

    ) {

        return payments.create(
            userId(auth),
            request.checkoutId()
        );
    }

    @PostMapping("/verify")
    public Object verify(

        Authentication auth,

        @Valid @RequestBody
        VerifyPaymentRequest request

    ) {

        return payments.verify(
            userId(auth),
            request
        );
    }

    @PostMapping("/cod")
    public Object cod(

        Authentication auth,

        @Valid @RequestBody
        CreatePaymentRequest request

    ) {

        return transactions.placeCod(
            userId(auth),
            request.checkoutId()
        );
    }

    @GetMapping("/status/{checkoutId}")
    public Object status(
        Authentication auth,
        @PathVariable String checkoutId
    ) {

        return payments.status(
            userId(auth), checkoutId
        );
    }

    @GetMapping("/checkout/{checkoutId}")
    public Object checkout(
        Authentication auth,
        @PathVariable String checkoutId
    ) {

        return payments.checkoutDetails(
            userId(auth), checkoutId
        );
    }
}