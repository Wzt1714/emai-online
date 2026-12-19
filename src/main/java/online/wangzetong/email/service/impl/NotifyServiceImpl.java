package online.wangzetong.email.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.dto.NotifyDtos;
import online.wangzetong.email.entity.SysNotifyConfig;
import online.wangzetong.email.mapper.SysNotifyConfigMapper;
import online.wangzetong.email.security.CryptoUtils;
import online.wangzetong.email.service.NotifyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotifyServiceImpl implements NotifyService {
    private static final Logger log = LoggerFactory.getLogger(NotifyServiceImpl.class);
    private static final String MASKED_URL = "******";
    private static final String MASKED_SECRET = "******";

    private final SysNotifyConfigMapper configMapper;
    private final CryptoUtils cryptoUtils;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.public-base-url}")
    private String publicBaseUrl;

    @Override
    public NotifyDtos.NotifyConfigVO save(Long userId, NotifyDtos.NotifyConfigRequest request) {
        String channel = request.getChannel().trim().toLowerCase(Locale.ROOT);
        if (!Constants.CHANNEL_DINGTALK.equals(channel)) {
            throw new BusinessException("channel 只能是 dingtalk");
        }
        boolean enabled = request.getEnabled() == null || request.getEnabled();
        String submittedUrl = request.getWebhookUrl() == null ? "" : request.getWebhookUrl().trim();
        SysNotifyConfig config = configMapper.selectByUserIdAndChannel(userId, channel);

        // 前端回填的是掩码占位符，用户仅切换 enabled 时不能把掩码当成真实地址加密覆盖
        boolean keepExistingUrl = submittedUrl.isEmpty()
                || MASKED_URL.equals(submittedUrl)
                || submittedUrl.contains("***");
        String encryptedUrl;
        if (keepExistingUrl) {
            if (config == null || config.getWebhookUrl() == null || config.getWebhookUrl().isEmpty()) {
                throw new BusinessException("webhookUrl 不能为空");
            }
            encryptedUrl = config.getWebhookUrl();
        } else {
            encryptedUrl = cryptoUtils.encrypt(submittedUrl);
        }

        String encryptedSecret = null;
        String submittedSecret = request.getSecret() == null ? "" : request.getSecret().trim();
        // 掩码表示保留原密钥；留空表示移除加签；填写新值表示替换
        boolean keepExistingSecret = MASKED_SECRET.equals(submittedSecret)
                || submittedSecret.contains("***");
        if (keepExistingSecret) {
            encryptedSecret = config == null ? null : config.getSecret();
        } else if (!submittedSecret.isEmpty()) {
            encryptedSecret = cryptoUtils.encrypt(submittedSecret);
        }

        if (config == null) {
            config = new SysNotifyConfig();
            config.setUserId(userId);
            config.setChannel(channel);
            config.setWebhookUrl(encryptedUrl);
            config.setSecret(encryptedSecret);
            config.setEnabled(enabled);
            configMapper.insert(config);
        } else {
            config.setWebhookUrl(encryptedUrl);
            config.setSecret(encryptedSecret);
            config.setEnabled(enabled);
            configMapper.update(config);
        }
        return toVO(config);
    }

    @Override
    public List<NotifyDtos.NotifyConfigVO> list(Long userId) {
        List<SysNotifyConfig> configs = configMapper.selectByUserId(userId);
        if (configs == null || configs.isEmpty()) {
            return Collections.emptyList();
        }
        return configs.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<SysNotifyConfig> getEnabledConfigs(Long userId) {
        List<SysNotifyConfig> configs = configMapper.selectByUserId(userId);
        if (configs == null || configs.isEmpty()) {
            return Collections.emptyList();
        }
        return configs.stream()
                .filter(config -> Boolean.TRUE.equals(config.getEnabled()))
                .filter(config -> Constants.CHANNEL_DINGTALK.equals(config.getChannel()))
                .collect(Collectors.toList());
    }

    @Override
    public void sendNotification(Long userId, String title, String content) {
        String message = "【emai-online】" + (title == null ? "通知" : title) + "\n" + (content == null ? "" : content);
        pushToChannels(userId, () -> buildTextBody(message));
    }

    @Override
    public void sendWebhookEventNotification(Long userId, String eventType, Map<String, Object> data) {
        pushToChannels(userId, () -> buildDingTalkActionCard(eventType, data));
    }

    /** 构建钉钉 ActionCard，按字段渲染邮件元数据并按需提供“查看详情”按钮。 */
    private Map<String, Object> buildDingTalkActionCard(String eventType, Map<String, Object> data) {
        String cardTitle = "【emai-online】" + eventName(eventType);
        StringBuilder text = new StringBuilder();
        text.append("### ").append(cardTitle).append("\n\n");

        int beforeFields = text.length();
        appendField(text, "主题", data, "subject");
        appendField(text, "发件人", data, "from");
        appendField(text, "收件人", data, "to");
        appendField(text, "接收邮箱", data, "received_for");
        appendField(text, "时间", data, "created_at", true);
        appendAttachments(text, data);
        appendField(text, "邮件ID", data, "email_id");
        appendField(text, "消息ID", data, "message_id");
        if (text.length() == beforeFields) {
            text.append("事件：").append(mdEscape(eventType == null ? "未知事件" : eventType)).append("\n\n");
        }

        Map<String, Object> card = new LinkedHashMap<>();
        card.put("title", cardTitle);
        card.put("text", text.toString().trim());
        card.put("hideAvatar", "0");
        card.put("btnOrientation", "0");
        String emailId = data == null ? null : asText(data.get("email_id"));
        if (emailId != null && !emailId.trim().isEmpty()) {
            card.put("singleTitle", "查看详情");
            card.put("singleURL", detailUrl(emailId.trim()));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msgtype", "actionCard");
        body.put("actionCard", card);
        return body;
    }

    private void appendField(StringBuilder sb, String label, Map<String, Object> data, String key) {
        appendField(sb, label, data, key, false);
    }

    private void appendField(StringBuilder sb, String label, Map<String, Object> data, String key, boolean formatTime) {
        if (data == null) {
            return;
        }
        String value = asText(data.get(key));
        if (value.trim().isEmpty()) {
            return;
        }
        if (formatTime) {
            value = formatTime(value);
        }
        sb.append("**").append(label).append("**：").append(mdEscape(value)).append("\n\n");
    }

    private void appendAttachments(StringBuilder sb, Map<String, Object> data) {
        if (data == null) {
            return;
        }
        Object attachments = data.get("attachments");
        if (!(attachments instanceof Collection)) {
            return;
        }
        int size = ((Collection<?>) attachments).size();
        sb.append("**附件**：").append(size == 0 ? "无" : size + " 个").append("\n\n");
    }

    private String asText(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Collection) {
            return ((Collection<?>) value).stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining("、"));
        }
        return String.valueOf(value);
    }

    private String formatTime(String value) {
        String v = value.trim();
        int dot = v.indexOf('.');
        if (dot > 0 && v.endsWith("Z")) {
            v = v.substring(0, dot);
        }
        return v.replace('T', ' ');
    }

    private String mdEscape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String detailUrl(String emailId) {
        String base = publicBaseUrl == null ? "" : publicBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/mail/view/" + emailId;
    }

    private String eventName(String eventType) {
        if (eventType == null) {
            return "邮件通知";
        }
        switch (eventType) {
            case "email.received":
                return "收到新邮件";
            case "email.sent":
                return "邮件已发送";
            case "email.delivered":
                return "邮件已送达";
            case "email.delivery_delayed":
                return "邮件投递延迟";
            case "email.bounced":
                return "邮件退信";
            case "email.complained":
                return "邮件被投诉";
            case "email.failed":
                return "邮件发送失败";
            default:
                return eventType;
        }
    }

    private Map<String, Object> buildTextBody(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        Map<String, Object> text = new LinkedHashMap<>();
        text.put("content", message);
        body.put("msgtype", "text");
        body.put("text", text);
        return body;
    }

    /** 遍历启用的钉钉通知渠道，解密地址、加签并推送。 */
    private void pushToChannels(Long userId, Supplier<Map<String, Object>> bodyBuilder) {
        for (SysNotifyConfig config : getEnabledConfigs(userId)) {
            String url;
            try {
                url = cryptoUtils.decrypt(config.getWebhookUrl());
            } catch (Exception e) {
                log.warn("钉钉通知渠道解密失败，已跳过", e);
                continue;
            }
            String requestUrl = url;
            if (config.getSecret() != null && !config.getSecret().isEmpty()) {
                String secret;
                try {
                    secret = cryptoUtils.decrypt(config.getSecret());
                } catch (Exception e) {
                    log.warn("钉钉加签密钥解密失败，已跳过该通知渠道", e);
                    continue;
                }
                if (secret != null && !secret.trim().isEmpty()) {
                    try {
                        requestUrl = buildDingTalkSignedUrl(url, secret.trim());
                    } catch (Exception e) {
                        log.warn("钉钉加签失败，已跳过该通知渠道", e);
                        continue;
                    }
                }
            }
            Map<String, Object> body = bodyBuilder.get();
            try {
                ResponseEntity<String> response = restTemplate.postForEntity(URI.create(requestUrl), body, String.class);
                if (!isPushSuccess(response == null ? null : response.getBody())) {
                    log.warn("钉钉通知渠道推送被拒绝，响应：{}",
                            response == null ? null : response.getBody());
                }
            } catch (Exception e) {
                log.warn("钉钉通知渠道推送失败：{}", e.getMessage());
            }
        }
    }

    private String buildDingTalkSignedUrl(String webhookUrl, String secret) throws Exception {
        String baseUrl = stripSignatureParams(webhookUrl);
        long timestamp = System.currentTimeMillis();
        String stringToSign = timestamp + "\n" + secret;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
        String sign = URLEncoder.encode(Base64.getEncoder().encodeToString(digest), StandardCharsets.UTF_8.name());
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + "timestamp=" + timestamp + "&sign=" + sign;
    }

    private String stripSignatureParams(String webhookUrl) {
        int queryStart = webhookUrl.indexOf('?');
        if (queryStart < 0) {
            return webhookUrl;
        }
        String base = webhookUrl.substring(0, queryStart);
        String query = webhookUrl.substring(queryStart + 1);
        if (query.isEmpty()) {
            return base;
        }
        String filtered = Arrays.stream(query.split("&"))
                .filter(param -> !param.startsWith("timestamp=") && !param.startsWith("sign="))
                .collect(Collectors.joining("&"));
        return filtered.isEmpty() ? base : base + "?" + filtered;
    }

    private boolean isPushSuccess(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return false;
        }
        try {
            Map<String, Object> result = objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {
            });
            if (result == null) {
                return false;
            }
            Object code = result.get("errcode");
            return code != null && "0".equals(String.valueOf(code));
        } catch (Exception e) {
            log.warn("钉钉通知渠道响应解析失败：{}", responseBody);
            return false;
        }
    }

    private NotifyDtos.NotifyConfigVO toVO(SysNotifyConfig config) {
        NotifyDtos.NotifyConfigVO vo = new NotifyDtos.NotifyConfigVO();
        vo.setId(config.getId());
        vo.setChannel(config.getChannel());
        vo.setWebhookUrl(config.getWebhookUrl() == null || config.getWebhookUrl().isEmpty() ? "" : MASKED_URL);
        vo.setSecret(config.getSecret() == null || config.getSecret().isEmpty() ? "" : MASKED_SECRET);
        vo.setEnabled(config.getEnabled());
        vo.setCreatedAt(config.getCreatedAt());
        return vo;
    }
}
