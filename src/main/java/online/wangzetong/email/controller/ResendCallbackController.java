package online.wangzetong.email.controller;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.service.WebhookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/webhook/resend")
@RequiredArgsConstructor
public class ResendCallbackController {
    private final WebhookService webhookService;

    @PostMapping("/{userId}")
    public ResponseEntity<String> callback(
            @PathVariable Long userId,
            @RequestHeader Map<String, String> headers,
            @RequestBody byte[] rawBodyBytes) {
        Map<String, String> normalized = new HashMap<>();
        headers.forEach((key, value) -> normalized.put(key.toLowerCase(Locale.ROOT), value));
        // 使用原始请求体字节做验签，避免 StringHttpMessageConverter 的字符集差异导致中文主题验签失败
        String rawBody = new String(rawBodyBytes, StandardCharsets.UTF_8);
        if (!webhookService.verifyAndDispatch(userId, normalized, rawBody)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("invalid signature");
        }
        return ResponseEntity.ok("ok");
    }
}
