package online.wangzetong.email.resend;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ResendClient {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${resend.base-url}")
    private String baseUrl;

    @Value("${resend.user-agent}")
    private String userAgent;

    public <T> T execute(String apiKey, HttpMethod method, String path, Object body,
                         Map<String, String> query, Class<T> responseType) {
        return doExecute(apiKey, method, path, body, query, json ->
                objectMapper.readValue(json, responseType));
    }

    public <T> T executeTypeRef(String apiKey, HttpMethod method, String path, Object body,
                                Map<String, String> query, TypeReference<T> typeRef) {
        return doExecute(apiKey, method, path, body, query, json ->
                objectMapper.readValue(json, typeRef));
    }

    private <T> T doExecute(String apiKey, HttpMethod method, String path, Object body,
                            Map<String, String> query, JsonParser<T> parser) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl + path);
        Map<String, String> params = query == null ? Collections.emptyMap() : query;
        params.forEach((key, value) -> builder.queryParam(key, value));
        URI uri = builder.build().encode().toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        headers.set("User-Agent", userAgent);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        String bodyJson = "";
        if (body != null) {
            try {
                bodyJson = objectMapper.writeValueAsString(body);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Resend 请求体序列化失败", e);
            }
        }
        HttpEntity<String> entity = new HttpEntity<>(bodyJson, headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(uri, method, entity, String.class);
            String responseBody = response.getBody();
            if (responseBody == null || responseBody.isEmpty()) {
                return null;
            }
            return parser.parse(responseBody);
        } catch (RestClientResponseException e) {
            throw toResendException(e);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Resend 响应解析失败", e);
        }
    }

    private ResendException toResendException(RestClientResponseException e) {
        String code = "";
        String message = e.getStatusText();
        String responseBody = e.getResponseBodyAsString();
        if (responseBody != null && !responseBody.isEmpty()) {
            try {
                JsonNode node = objectMapper.readTree(responseBody.getBytes(StandardCharsets.UTF_8));
                if (node.hasNonNull("name")) {
                    code = node.get("name").asText();
                }
                if (node.hasNonNull("message")) {
                    message = node.get("message").asText();
                }
            } catch (Exception ignored) {
                // 响应不是 JSON 时保留原始状态描述
            }
        }
        return new ResendException(e.getRawStatusCode(), code, message);
    }

    @FunctionalInterface
    private interface JsonParser<T> {
        T parse(String json) throws JsonProcessingException;
    }
}
