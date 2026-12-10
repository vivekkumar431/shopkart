package com.shopkart;

import com.shopkart.util.PaymentSignatureUtils;
import com.shopkart.service.RazorpayService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class PaymentSignatureUtilsTest {
    @Test
    void verifiesValidSignature() {
        byte[] data = "order_test|pay_test"
                .getBytes(StandardCharsets.UTF_8);
        String signature = PaymentSignatureUtils.generate(
                data, "test-secret");
        assertTrue(
                PaymentSignatureUtils.verify(
                        data,
                        signature,
                        "test-secret"));
    }

    @Test
    void rejectsTamperedPayload() {
        byte[] original = "original"
                .getBytes(StandardCharsets.UTF_8);
        byte[] changed = "modified"
                .getBytes(StandardCharsets.UTF_8);
        String signature = PaymentSignatureUtils.generate(
                original, "test-secret");
        assertFalse(
                PaymentSignatureUtils.verify(
                        changed,
                        signature,
                        "test-secret"));
    }

    @Test
    void rejectsWrongSecret() {
        byte[] data = "payment"
                .getBytes(StandardCharsets.UTF_8);
        String signature = PaymentSignatureUtils.generate(
                data, "secret-one");
        assertFalse(
                PaymentSignatureUtils.verify(
                        data,
                        signature,
                        "secret-two"));
    }

    @Test
    void rejectsMalformedSignature() {
        assertFalse(
                PaymentSignatureUtils.verify(
                        new byte[] { 1, 2, 3 },
                        "invalid",
                        "test-secret"));
    }

    @Test
    void convertsRupeesToPaise() {
        assertEquals(
                224730L,
                RazorpayService.toPaise(
                        new BigDecimal("2247.30")));
    }

    @Test
    void rejectsFractionalPaise() {
        assertThrows(
                ArithmeticException.class,
                () -> RazorpayService.toPaise(
                        new BigDecimal("10.001")));
    }
}