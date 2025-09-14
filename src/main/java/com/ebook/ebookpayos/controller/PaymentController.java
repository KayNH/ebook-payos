package com.ebook.ebookpayos.controller;

import com.ebook.ebookpayos.config.PayOSConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Controller
public class PaymentController {

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @PostMapping("/payment/create")
    public String createPayment(RedirectAttributes redirectAttributes) {
        try {
            System.out.println("Running PaymentController.createPayment with HttpEntity<String> version (2025-09-14T21:46)");

            long orderCode = System.currentTimeMillis() / 1000;
            long amount = 10000;
            String description = "Ebook: Secret of Luck";

            Map<String, Object> payload = new HashMap<>();
            payload.put("orderCode", orderCode);
            payload.put("amount", amount);
            payload.put("description", description);
            payload.put("returnUrl", "https://3c1ffd3f8388.ngrok-free.app/success");
            payload.put("cancelUrl", "https://3c1ffd3f8388.ngrok-free.app/cancel");
            payload.put("buyerName", "Nguyen Van A");
            payload.put("buyerEmail", "test@example.com");
            payload.put("buyerPhone", "+84123456789");

            // Tính signature
            String checksumKey = "e2477406ff95d03d03a22829122ba9aa50ef2d702c654ac4539637062204fa4f";
            String[] keys = {"amount", "cancelUrl", "description", "orderCode", "returnUrl"};
            StringBuilder stringToSign = new StringBuilder();
            for (String key : keys) {
                if (payload.containsKey(key)) {
                    stringToSign.append(key).append("=").append(payload.get(key)).append("&");
                }
            }
            if (stringToSign.length() > 0) stringToSign.setLength(stringToSign.length() - 1); // Remove last &
            String signature = calculateHMAC_SHA256(stringToSign.toString(), checksumKey);
            payload.put("signature", signature);

            ObjectMapper mapper = new ObjectMapper();
            String jsonPayload = mapper.writeValueAsString(payload); // Đảm bảo là JSON object
            System.out.println("PayOS request payload (string): " + jsonPayload);

            // Cấu hình RestTemplate để gửi đúng định dạng JSON
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.getMessageConverters().clear();
            MappingJackson2HttpMessageConverter jsonConverter = new MappingJackson2HttpMessageConverter();
            restTemplate.getMessageConverters().add(jsonConverter); // Ưu tiên JSON converter
            restTemplate.getMessageConverters().add(new StringHttpMessageConverter(StandardCharsets.UTF_8));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
            headers.set("x-client-id", PayOSConfig.CLIENT_ID.trim());
            headers.set("x-api-key", PayOSConfig.API_KEY.trim());

            // Sử dụng Map trực tiếp thay vì String để tránh serialization sai
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

            System.out.println("Sending HTTP POST to " + PayOSConfig.PAYOS_URL + " with headers: " + headers);
            System.out.println("Sending payload (map): " + mapper.writeValueAsString(payload));

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    PayOSConfig.PAYOS_URL,
                    entity,
                    Map.class
            );

            Map<String, Object> responseBody = response.getBody();
            System.out.println("PayOS response: " + responseBody);

            if (responseBody != null && responseBody.get("code") != null && !responseBody.get("code").equals("00")) {
                String errorMessage = (String) responseBody.get("desc");
                System.out.println("PayOS error details: " + errorMessage);
                redirectAttributes.addFlashAttribute("error", "PayOS error: " + errorMessage);
                return "redirect:/";
            }

            Object dataObj = responseBody != null ? responseBody.get("data") : null;
            if (dataObj instanceof Map) {
                Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                String checkoutUrl = (String) dataMap.get("checkoutUrl");
                if (checkoutUrl != null) {
                    return "redirect:" + checkoutUrl;
                }
            }

            redirectAttributes.addFlashAttribute("error", "Invalid PayOS response: No checkout URL found");
            return "redirect:/";

        } catch (HttpClientErrorException e) {
            System.err.println("HTTP error: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
            redirectAttributes.addFlashAttribute("error", "Payment creation failed: " + e.getResponseBodyAsString());
            return "redirect:/";
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Payment creation failed: " + e.getMessage());
            return "redirect:/";
        }
    }

    // Helper method to calculate HMAC-SHA256
    private String calculateHMAC_SHA256(String data, String key) throws NoSuchAlgorithmException, InvalidKeyException {
        Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256_HMAC.init(secretKey);
        byte[] hmacBytes = sha256_HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return bytesToHex(hmacBytes).toLowerCase();
    }

    // Helper method to convert byte array to hex string
    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    @GetMapping("/success")
    public String success() {
        return "success";
    }

    @GetMapping("/cancel")
    public String cancel() {
        return "cancel";
    }

    @GetMapping("/download/ebook")
    public ResponseEntity<InputStreamResource> downloadEbook() throws IOException {
        File file = new File("ebooks/secret-of-luck.pdf");
        if (!file.exists()) {
            throw new IOException("Ebook file not found at: " + file.getAbsolutePath());
        }
        InputStreamResource resource = new InputStreamResource(new FileInputStream(file));

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + file.getName())
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(file.length())
                .body(resource);
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(@RequestBody Map<String, Object> payload) {
        String status = (String) payload.get("status");
        if ("PAID".equalsIgnoreCase(status)) {
            System.out.println("Payment successful: " + payload);
        }
        return ResponseEntity.ok("Webhook received");
    }
}