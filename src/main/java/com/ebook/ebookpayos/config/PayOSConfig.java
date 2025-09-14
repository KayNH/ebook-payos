package com.ebook.ebookpayos.config;

import org.springframework.stereotype.Component;

@Component
public class PayOSConfig {
    public static final String CLIENT_ID = "e31e70b1-8146-4b13-98df-66e9c211f88e";
    public static final String API_KEY = "862fc924-6aa9-4160-96a9-d53acafed17f";
    public static final String CHECKSUM_KEY = "e2477406ff95d03d03a22829122ba9aa50ef2d702c654ac4539637062204fa4f";
    public static final String PAYOS_URL = "https://api-merchant.payos.vn/v2/payment-requests";
}
