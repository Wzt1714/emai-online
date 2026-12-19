package online.wangzetong.email.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysInbox {
    private Long id;
    private Long userId;
    private String resendInboxId;
    private String emailAddress;
    private String name;
    private String fromName;
    private LocalDateTime createdAt;
}
