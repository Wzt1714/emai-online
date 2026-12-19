package online.wangzetong.email.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

public final class WebhookDtos {
    private WebhookDtos() {
    }

    @Data
    public static class CreateWebhookRequest {
        private List<String> events;
    }

    @Data
    public static class UpdateWebhookRequest {
        private String endpoint;
        private List<String> events;
        private String status;
    }

    @Data
    public static class WebhookVO {
        private Long id;
        private String resendWebhookId;
        private String endpoint;
        private List<String> events;
        private String status;
        private LocalDateTime createdAt;
    }
}
