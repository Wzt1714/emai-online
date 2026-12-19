package online.wangzetong.email.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysWebhookConfig {
    private Long id;
    private Long userId;
    private String resendWebhookId;
    private String endpoint;
    private String events;
    private String signingSecret;
    private String status;
    private LocalDateTime createdAt;
}
