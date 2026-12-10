package com.shopkart.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RazorpayConfig {

    @Bean("razorpayClient")
    public RestClient razorpayClient(

        @Value("${app.razorpay.base-url}")
        String baseUrl,

        @Value("${app.razorpay.key-id}")
        String keyId,

        @Value("${app.razorpay.key-secret}")
        String keySecret

    ) {

        var factory = new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);

        return RestClient.builder()
            .baseUrl(baseUrl)
            .requestFactory(factory)
            .defaultHeaders(headers ->
                headers.setBasicAuth(keyId, keySecret)
            )
            .build();
    }
}