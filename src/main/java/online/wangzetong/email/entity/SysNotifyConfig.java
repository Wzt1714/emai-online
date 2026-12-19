package online.wangzetong.email.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysNotifyConfig {
    private Long id;
    private Long userId;
    private String channel;
    private String webhookUrl;
    /** AES 加密后的钉钉加签密钥，仅钉钉渠道使用；为空表示不加签。 */
    private String secret;
    private Boolean enabled;
    private LocalDateTime createdAt;
}
