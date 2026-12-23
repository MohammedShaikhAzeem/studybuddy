package com.studybuddy.backend.service;

import com.studybuddy.backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private static final int MAX_ATTEMPTS = 2;
    private static final String BUSY_MESSAGE =
            "The mentor is busy right now. Please try again in a moment.";

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestClient restClient = RestClient.builder()
            .requestFactory(createFactory())
            .build();

    private static JdkClientHttpRequestFactory createFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(20));
        return factory;
    }

    public static Map<String, Object> turn(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }

    public String generate(String systemPrompt, String userMessage) {
        return generateFromContents(systemPrompt, List.of(turn("user", userMessage)));
    }

    public String generateFromContents(String systemPrompt, List<Map<String, Object>> contents) {
        Map<String, Object> body = new HashMap<>();

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            body.put("systemInstruction",
                    Map.of("parts", List.of(Map.of("text", systemPrompt))));
        }
        body.put("contents", contents);

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return extractText(callGemini(body));
            } catch (HttpServerErrorException
                     | HttpClientErrorException.TooManyRequests
                     | ResourceAccessException e) {
                // overloaded, rate limited, or timed out: wait and try again
                if (attempt == MAX_ATTEMPTS) {
                    throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, BUSY_MESSAGE);
                }
                pause(2000L);
            } catch (HttpClientErrorException e) {
                // any other 4xx means our request itself was rejected, retrying will not help
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "The AI service could not process this request.");
            }
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, BUSY_MESSAGE);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callGemini(Map<String, Object> body) {
        return restClient.post()
                .uri(apiUrl)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> response) {
        try {
            List<Map<String, Object>> candidates =
                    (List<Map<String, Object>>) response.get("candidates");
            Map<String, Object> content =
                    (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts =
                    (List<Map<String, Object>>) content.get("parts");
            return (String) parts.get(0).get("text");
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not read the AI response.");
        }
    }

    private void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}