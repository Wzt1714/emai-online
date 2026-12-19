package online.wangzetong.email.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public final class NotifyDtos {
    private NotifyDtos() {
    }

    @Data
    public static class NotifyConfigRequest {
        @NotBlank(message = "channel 不能为空，只能是 dingtalk")
        private String channel;

        @NotBlank(message = "webhookUrl 不能为空")
        private String webhookUrl;

        /** 钉钉加签密钥（SEC 开头），仅钉钉渠道使用；为空表示不启用加签。 */
        private String secret;

        private Boolean enabled;
    }

    @Data
    public static class NotifyConfigVO {
        private Long id;
        private String channel;
        private String webhookUrl;
        /** 已配置时返回掩码，不回明文。 */
        private String secret;
        private Boolean enabled;
        private LocalDateTime createdAt;
    }
}
