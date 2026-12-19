package online.wangzetong.email.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public final class InboxDtos {
    private InboxDtos() {
    }

    @Data
    public static class CreateInboxRequest {
        @NotBlank(message = "emailAddress 不能为空")
        @JsonProperty("email_address")
        private String emailAddress;
        private String name;
        @JsonProperty("from_name")
        private String fromName;
        private Boolean forwarding;
    }

    @Data
    public static class InboxVO {
        private Long id;
        private String resendInboxId;
        private String emailAddress;
        private String name;
        private String fromName;
        private LocalDateTime createdAt;
    }
}
