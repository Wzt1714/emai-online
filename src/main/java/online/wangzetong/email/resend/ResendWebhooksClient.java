package online.wangzetong.email.resend;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ResendWebhooksClient {
    private final ResendClient client;

    public ResendModels.WebhookDetailInfo create(String apiKey, ResendModels.CreateWebhookRequest request) {
        return client.execute(apiKey, HttpMethod.POST, "/webhooks", request, null, ResendModels.WebhookDetailInfo.class);
    }

    public ResendModels.ListResponse<ResendModels.WebhookInfo> list(String apiKey) {
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/webhooks", null, null,
                new TypeReference<ResendModels.ListResponse<ResendModels.WebhookInfo>>() {
                });
    }

    public ResendModels.WebhookDetailInfo get(String apiKey, String webhookId) {
        return client.execute(apiKey, HttpMethod.GET, "/webhooks/" + webhookId, null, null,
                ResendModels.WebhookDetailInfo.class);
    }

    public Map<String, Object> update(String apiKey, String webhookId, ResendModels.UpdateWebhookRequest request) {
        return client.executeTypeRef(apiKey, HttpMethod.PATCH, "/webhooks/" + webhookId, request, null,
                new TypeReference<Map<String, Object>>() {
                });
    }

    public Map<String, Object> delete(String apiKey, String webhookId) {
        return client.executeTypeRef(apiKey, HttpMethod.DELETE, "/webhooks/" + webhookId, null, null,
                new TypeReference<Map<String, Object>>() {
                });
    }

    public ResendModels.RotateResponse rotateSigningSecret(String apiKey, String webhookId) {
        return client.execute(apiKey, HttpMethod.POST,
                "/webhooks/" + webhookId + "/signing-secret/rotate", null, null,
                ResendModels.RotateResponse.class);
    }

    public ResendModels.ListResponse<ResendModels.WebhookEventInfo> listEvents(
            String apiKey, String webhookId, Map<String, String> query) {
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/webhooks/" + webhookId + "/events", null, query,
                new TypeReference<ResendModels.ListResponse<ResendModels.WebhookEventInfo>>() {
                });
    }

    public ResendModels.WebhookEventInfo getEvent(String apiKey, String webhookId, String eventId) {
        return client.execute(apiKey, HttpMethod.GET,
                "/webhooks/" + webhookId + "/events/" + eventId, null, null,
                ResendModels.WebhookEventInfo.class);
    }

    public ResendModels.ListResponse<ResendModels.AttemptInfo> listAttempts(
            String apiKey, String webhookId, String eventId, Map<String, String> query) {
        return client.executeTypeRef(apiKey, HttpMethod.GET,
                "/webhooks/" + webhookId + "/events/" + eventId + "/attempts", null, query,
                new TypeReference<ResendModels.ListResponse<ResendModels.AttemptInfo>>() {
                });
    }

    public ResendModels.IdResponse replayEvent(String apiKey, String webhookId, String eventId) {
        return client.execute(apiKey, HttpMethod.POST,
                "/webhooks/" + webhookId + "/events/" + eventId + "/replay", null, null,
                ResendModels.IdResponse.class);
    }
}
