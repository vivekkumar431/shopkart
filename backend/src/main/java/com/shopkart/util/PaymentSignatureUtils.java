package com.shopkart.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class PaymentSignatureUtils {

    private PaymentSignatureUtils() {}

    public static String generate(
        byte[] data,
        String secret
    ) {

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
            ));

            return HexFormat.of()
                .formatHex(mac.doFinal(data));

        } catch (Exception e) {

            throw new IllegalStateException(
                "Signature generation failed", e
            );
        }
    }

    public static boolean verify(
        byte[] data,
        String signature,
        String secret
    ) {

        if (signature == null ||
            !signature.matches("^[a-fA-F0-9]{64}$")) {

            return false;
        }

        byte[] expected = HexFormat.of().parseHex(
            generate(data, secret)
        );

        byte[] received =
            HexFormat.of().parseHex(signature);

        return MessageDigest.isEqual(
            expected, received
        );
    }

    public static boolean verifyPayment(
        String orderId,
        String paymentId,
        String signature,
        String secret
    ) {

        String payload = orderId + "|" + paymentId;

        return verify(
            payload.getBytes(StandardCharsets.UTF_8),
            signature,
            secret
        );
    }
}