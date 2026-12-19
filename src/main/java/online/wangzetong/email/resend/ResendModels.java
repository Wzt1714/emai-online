package online.wangzetong.email.resend;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

public final class ResendModels {
    private ResendModels() {
    }

    @Data
    public static class IdResponse {
        private String id;
    }

    @Data
    public static class ListResponse<T> {
        private String object;
        @JsonProperty("has_more")
        private Boolean hasMore;
        private List<T> data;
    }

    @Data
    public static class InboxInfo {
        private String id;
        private String name;
        @JsonProperty("email_address")
        private String emailAddress;
        @JsonProperty("from_name")
        private String fromName;
        private Integer unread;
        @JsonProperty("last_received")
        private String lastReceived;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
    }

    @Data
    public static class WebhookInfo {
        private String id;
        @JsonProperty("created_at")
        private String createdAt;
        private String status;
        private String endpoint;
        private List<String> events;
    }

    @Data
    public static class WebhookDetailInfo extends WebhookInfo {
        @JsonProperty("signing_secret")
        private String signingSecret;
    }

    @Data
    public static class WebhookEventInfo {
        private String id;
        private String type;
        @JsonProperty("created_at")
        private String createdAt;
        private String status;
        @JsonProperty("next_attempt_at")
        private String nextAttemptAt;
        private Map<String, Object> payload;
    }

    @Data
    public static class AttemptInfo {
        private String id;
        @JsonProperty("http_status_code")
        private Integer httpStatusCode;
        private String response;
        @JsonProperty("sent_at")
        private String sentAt;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SendEmailRequest {
        private String from;
        private Object to;
        private String subject;
        private Object cc;
        private Object bcc;
        private String html;
        private String text;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CreateInboxRequest {
        @JsonProperty("email_address")
        private String emailAddress;
        private String name;
        @JsonProperty("from_name")
        private String fromName;
        private Boolean forwarding;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CreateWebhookRequest {
        private String endpoint;
        private List<String> events;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UpdateWebhookRequest {
        private String endpoint;
        private List<String> events;
        private String status;
    }

    @Data
    public static class RotateResponse {
        private String id;
        @JsonProperty("signing_secret")
        private String signingSecret;
    }
}
