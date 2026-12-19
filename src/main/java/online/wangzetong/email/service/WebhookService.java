package online.wangzetong.email.service;

import online.wangzetong.email.dto.WebhookDtos;
import online.wangzetong.email.resend.ResendModels;

import java.util.List;
import java.util.Map;

public interface WebhookService {
    WebhookDtos.WebhookVO create(Long userId, WebhookDtos.CreateWebhookRequest request);

    List<ResendModels.WebhookInfo> list(Long userId);

    WebhookDtos.WebhookVO update(Long userId, String id, WebhookDtos.UpdateWebhookRequest request);

    void delete(Long userId, String id);

    ResendModels.ListResponse<ResendModels.WebhookEventInfo> listEvents(
            Long userId, String id, Integer limit, String after);

    ResendModels.WebhookEventInfo getEvent(Long userId, String id, String eventId);

    ResendModels.ListResponse<ResendModels.AttemptInfo> listAttempts(
            Long userId, String id, String eventId, Integer limit, String after);

    ResendModels.IdResponse replayEvent(Long userId, String id, String eventId);

    boolean verifyAndDispatch(Long userId, Map<String, String> headers, String rawBody);

    WebhookDtos.WebhookVO rotateSigningSecret(Long userId, String id);
}
