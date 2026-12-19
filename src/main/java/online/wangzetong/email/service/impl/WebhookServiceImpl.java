package online.wangzetong.email.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.ResultCode;
import online.wangzetong.email.dto.WebhookDtos;
import online.wangzetong.email.entity.SysUser;
import online.wangzetong.email.entity.SysWebhookConfig;
import online.wangzetong.email.mapper.SysUserMapper;
import online.wangzetong.email.mapper.SysWebhookConfigMapper;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.resend.ResendWebhooksClient;
import online.wangzetong.email.security.CryptoUtils;
import online.wangzetong.email.security.SvixVerifier;
import online.wangzetong.email.service.NotifyService;
import online.wangzetong.email.service.WebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WebhookServiceImpl implements WebhookService {
    private static final Logger log = LoggerFactory.getLogger(WebhookServiceImpl.class);

    private final SysUserMapper userMapper;
    private final SysWebhookConfigMapper configMapper;
    private final CryptoUtils cryptoUtils;
    private final ResendWebhooksClient webhooksClient;
    private final SvixVerifier svixVerifier;
    private final ObjectMapper objectMapper;
    private final NotifyService notifyService;

    @Value("${app.public-base-url}")
    private String publicBaseUrl;

    @Override
    @Transactional
    public WebhookDtos.WebhookVO create(Long userId, WebhookDtos.CreateWebhookRequest request) {
        List<String> events = request.getEvents();
        if (events == null || events.isEmpty()) {
            events = Constants.DEFAULT_WEBHOOK_EVENTS;
        }
        ResendModels.CreateWebhookRequest resendRequest = new ResendModels.CreateWebhookRequest();
        resendRequest.setEndpoint(buildEndpoint(userId));
        resendRequest.setEvents(events);

        ResendModels.WebhookDetailInfo created = webhooksClient.create(apiKey(userId), resendRequest);
        if (created == null || created.getId() == null) {
            throw new BusinessException(ResultCode.RESEND_ERROR, "Resend 未返回 Webhook ID");
        }
        SysWebhookConfig config = new SysWebhookConfig();
        config.setUserId(userId);
        config.setResendWebhookId(created.getId());
        config.setEndpoint(resendRequest.getEndpoint());
        config.setEvents(toJson(events));
        config.setSigningSecret(cryptoUtils.encrypt(created.getSigningSecret()));
        config.setStatus("enabled");
        configMapper.insert(config);
        return toVO(config);
    }

    @Override
    public List<ResendModels.WebhookInfo> list(Long userId) {
        ResendModels.ListResponse<ResendModels.WebhookInfo> response = webhooksClient.list(apiKey(userId));
        return response == null || response.getData() == null ? Collections.emptyList() : response.getData();
    }

    @Override
    @Transactional
    public WebhookDtos.WebhookVO update(Long userId, String id, WebhookDtos.UpdateWebhookRequest request) {
        SysWebhookConfig config = resolveConfig(userId, id);
        ResendModels.UpdateWebhookRequest resendRequest = new ResendModels.UpdateWebhookRequest();
        resendRequest.setEndpoint(request.getEndpoint());
        resendRequest.setEvents(request.getEvents());
        resendRequest.setStatus(request.getStatus());
        webhooksClient.update(apiKey(userId), config.getResendWebhookId(), resendRequest);

        if (request.getEndpoint() != null && !request.getEndpoint().isEmpty()) {
            config.setEndpoint(request.getEndpoint());
        }
        if (request.getEvents() != null) {
            config.setEvents(toJson(request.getEvents()));
        }
        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            config.setStatus(request.getStatus());
        }
        configMapper.update(config);
        return toVO(config);
    }

    @Override
    @Transactional
    public void delete(Long userId, String id) {
        SysWebhookConfig config = resolveConfig(userId, id);
        webhooksClient.delete(apiKey(userId), config.getResendWebhookId());
        configMapper.deleteByIdAndUserId(config.getId(), userId);
    }

    @Override
    public ResendModels.ListResponse<ResendModels.WebhookEventInfo> listEvents(
            Long userId, String id, Integer limit, String after) {
        Map<String, String> query = new HashMap<>();
        if (limit != null) {
            query.put("limit", String.valueOf(Math.max(1, Math.min(100, limit))));
        }
        if (after != null && !after.isEmpty()) {
            query.put("after", after);
        }
        return webhooksClient.listEvents(apiKey(userId), resolveConfig(userId, id).getResendWebhookId(), query);
    }

    @Override
    public ResendModels.WebhookEventInfo getEvent(Long userId, String id, String eventId) {
        return webhooksClient.getEvent(apiKey(userId), resolveConfig(userId, id).getResendWebhookId(), eventId);
    }

    @Override
    public ResendModels.ListResponse<ResendModels.AttemptInfo> listAttempts(
            Long userId, String id, String eventId, Integer limit, String after) {
        Map<String, String> query = new HashMap<>();
        if (limit != null) {
            query.put("limit", String.valueOf(Math.max(1, Math.min(100, limit))));
        }
        if (after != null && !after.isEmpty()) {
            query.put("after", after);
        }
        return webhooksClient.listAttempts(apiKey(userId), resolveConfig(userId, id).getResendWebhookId(), eventId, query);
    }

    @Override
    public ResendModels.IdResponse replayEvent(Long userId, String id, String eventId) {
        return webhooksClient.replayEvent(apiKey(userId), resolveConfig(userId, id).getResendWebhookId(), eventId);
    }

    @Override
    @Transactional
    public WebhookDtos.WebhookVO rotateSigningSecret(Long userId, String id) {
        SysWebhookConfig config = resolveConfig(userId, id);
        ResendModels.RotateResponse rotated = webhooksClient.rotateSigningSecret(
                apiKey(userId), config.getResendWebhookId());
        if (rotated != null && rotated.getSigningSecret() != null) {
            config.setSigningSecret(cryptoUtils.encrypt(rotated.getSigningSecret()));
            configMapper.updateSigningSecret(userId, config.getResendWebhookId(), config.getSigningSecret());
        }
        return toVO(config);
    }

    @Override
    public boolean verifyAndDispatch(Long userId, Map<String, String> headers, String rawBody) {
        List<SysWebhookConfig> configs = configMapper.selectByUserId(userId);
        if (configs == null || configs.isEmpty()) {
            log.warn("Webhook 回调验签失败：用户 {} 无 Webhook 配置", userId);
            return false;
        }
        for (SysWebhookConfig config : configs) {
            String secret;
            try {
                secret = cryptoUtils.decrypt(config.getSigningSecret());
            } catch (Exception e) {
                log.warn("Webhook 回调验签失败：用户 {} 的 signing_secret 解密异常，webhookId={}",
                        userId, config.getResendWebhookId(), e);
                continue;
            }
            boolean verified = svixVerifier.verify(secret,
                    headers.get("svix-id"),
                    headers.get("svix-timestamp"),
                    headers.get("svix-signature"),
                    rawBody);
            if (!verified) {
                log.warn("Webhook 回调验签失败：用户 {}，webhookId={}，svix-id={}，svix-timestamp={}",
                        userId, config.getResendWebhookId(), headers.get("svix-id"), headers.get("svix-timestamp"));
                continue;
            }
            Map<String, Object> payload;
            try {
                payload = objectMapper.readValue(rawBody, new TypeReference<Map<String, Object>>() {
                });
            } catch (Exception e) {
                log.warn("Webhook 回调 body 解析失败，已确认接收但不发通知：用户 {}，webhookId={}",
                        userId, config.getResendWebhookId(), e);
                return true;
            }
            if (payload == null) {
                log.warn("Webhook 回调 body 为空：用户 {}，webhookId={}", userId, config.getResendWebhookId());
                return true;
            }
            Object typeValue = payload.get("type");
            String type = typeValue == null ? "webhook.event" : String.valueOf(typeValue);
            Object data = payload.get("data");
            Map<String, Object> eventData = null;
            if (data instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> casted = (Map<String, Object>) data;
                eventData = casted;
            }
            log.info("Webhook 事件已验签并分发：用户 {}，事件类型={}，webhookId={}",
                    userId, type, config.getResendWebhookId());
            notifyService.sendWebhookEventNotification(userId, type, eventData);
            return true;
        }
        log.warn("Webhook 回调验签失败：用户 {} 的 {} 个配置均未通过验签", userId, configs.size());
        return false;
    }

    private String apiKey(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return cryptoUtils.decrypt(user.getResendApiKey());
    }

    private SysWebhookConfig resolveConfig(Long userId, String id) {
        SysWebhookConfig config = null;
        if (id != null && id.matches("\\d+")) {
            config = configMapper.selectById(Long.valueOf(id));
        }
        if (config == null || !userId.equals(config.getUserId())) {
            config = configMapper.selectByUserIdAndResendId(userId, id);
        }
        if (config == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Webhook 配置不存在");
        }
        return config;
    }

    private String buildEndpoint(Long userId) {
        String base = publicBaseUrl == null ? "" : publicBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/api/webhook/resend/" + userId;
    }

    private String toJson(List<String> events) {
        try {
            return objectMapper.writeValueAsString(events);
        } catch (Exception e) {
            throw new IllegalStateException("事件列表序列化失败", e);
        }
    }

    private WebhookDtos.WebhookVO toVO(SysWebhookConfig config) {
        WebhookDtos.WebhookVO vo = new WebhookDtos.WebhookVO();
        vo.setId(config.getId());
        vo.setResendWebhookId(config.getResendWebhookId());
        vo.setEndpoint(config.getEndpoint());
        vo.setStatus(config.getStatus());
        vo.setCreatedAt(config.getCreatedAt());
        try {
            vo.setEvents(objectMapper.readValue(config.getEvents(), new TypeReference<List<String>>() {
            }));
        } catch (Exception e) {
            vo.setEvents(Collections.emptyList());
        }
        return vo;
    }
}
