package online.wangzetong.email.controller;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.Result;
import online.wangzetong.email.dto.WebhookDtos;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.service.WebhookService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
public class WebhookController {
    private final WebhookService webhookService;

    @PostMapping
    public Result<WebhookDtos.WebhookVO> create(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @RequestBody(required = false) WebhookDtos.CreateWebhookRequest request) {
        WebhookDtos.CreateWebhookRequest req = request == null ? new WebhookDtos.CreateWebhookRequest() : request;
        return Result.ok(webhookService.create(userId, req));
    }

    @GetMapping
    public Result<List<ResendModels.WebhookInfo>> list(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId) {
        return Result.ok(webhookService.list(userId));
    }

    @PatchMapping("/{id}")
    public Result<WebhookDtos.WebhookVO> update(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @RequestBody WebhookDtos.UpdateWebhookRequest request) {
        return Result.ok(webhookService.update(userId, id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id) {
        webhookService.delete(userId, id);
        return Result.ok(null);
    }

    @GetMapping("/{id}/events")
    public Result<ResendModels.ListResponse<ResendModels.WebhookEventInfo>> listEvents(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String after) {
        return Result.ok(webhookService.listEvents(userId, id, limit, after));
    }

    @GetMapping("/{id}/events/{eventId}")
    public Result<ResendModels.WebhookEventInfo> getEvent(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @PathVariable String eventId) {
        return Result.ok(webhookService.getEvent(userId, id, eventId));
    }

    @GetMapping("/{id}/events/{eventId}/attempts")
    public Result<ResendModels.ListResponse<ResendModels.AttemptInfo>> listAttempts(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @PathVariable String eventId,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String after) {
        return Result.ok(webhookService.listAttempts(userId, id, eventId, limit, after));
    }

    @PostMapping("/{id}/events/{eventId}/replay")
    public Result<ResendModels.IdResponse> replay(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @PathVariable String eventId) {
        return Result.ok(webhookService.replayEvent(userId, id, eventId));
    }

    @PostMapping("/{id}/signing-secret/rotate")
    public Result<WebhookDtos.WebhookVO> rotateSigningSecret(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id) {
        return Result.ok(webhookService.rotateSigningSecret(userId, id));
    }
}
