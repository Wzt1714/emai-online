package online.wangzetong.email.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysUser {
    private Long id;
    private String username;
    private String passwordHash;
    private String resendApiKey;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
