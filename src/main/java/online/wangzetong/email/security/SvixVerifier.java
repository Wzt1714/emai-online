package online.wangzetong.email.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Component
public class SvixVerifier {
    private static final Logger log = LoggerFactory.getLogger(SvixVerifier.class);
    private static final long TOLERANCE_SECONDS = 300L;

    public boolean verify(String signingSecret, String svixId, String svixTimestamp,
                          String svixSignature, String rawBody) {
        if (signingSecret == null || svixId == null || svixTimestamp == null
                || svixSignature == null || rawBody == null) {
            log.warn("Svix 验签缺少必要参数：secret={}, id={}, timestamp={}, signature={}, body={}",
                    signingSecret != null, svixId != null, svixTimestamp != null,
                    svixSignature != null, rawBody != null);
            return false;
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(svixTimestamp);
        } catch (NumberFormatException e) {
            log.warn("Svix 验签时间戳格式错误：{}", svixTimestamp);
            return false;
        }
        long now = System.currentTimeMillis() / 1000L;
        if (Math.abs(now - timestamp) > TOLERANCE_SECONDS) {
            log.warn("Svix 验签时间戳超出容差：timestamp={}, now={}, 差值={}秒",
                    timestamp, now, Math.abs(now - timestamp));
            return false;
        }
        try {
            byte[] key = decodeSecret(signingSecret);
            String signedContent = svixId + "." + svixTimestamp + "." + rawBody;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            String expected = Base64.getEncoder().encodeToString(mac.doFinal(signedContent.getBytes(StandardCharsets.UTF_8)));
            byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
            for (String part : svixSignature.trim().split("\\s+")) {
                if (part.startsWith("v1,")) {
                    byte[] candidate = part.substring(3).getBytes(StandardCharsets.UTF_8);
                    if (MessageDigest.isEqual(candidate, expectedBytes)) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Svix 验签计算异常：{}", e.getMessage());
            return false;
        }
        return false;
    }

    private byte[] decodeSecret(String signingSecret) {
        String value = signingSecret.startsWith("whsec_") ? signingSecret.substring(6) : signingSecret;
        try {
            return Base64.getDecoder().decode(value);
        } catch (IllegalArgumentException e) {
            return value.getBytes(StandardCharsets.UTF_8);
        }
    }
}
