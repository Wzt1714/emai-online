package online.wangzetong.email.service;

import online.wangzetong.email.dto.NotifyDtos;
import online.wangzetong.email.entity.SysNotifyConfig;

import java.util.List;
import java.util.Map;

public interface NotifyService {
    NotifyDtos.NotifyConfigVO save(Long userId, NotifyDtos.NotifyConfigRequest request);

    List<NotifyDtos.NotifyConfigVO> list(Long userId);

    List<SysNotifyConfig> getEnabledConfigs(Long userId);

    void sendNotification(Long userId, String title, String content);

    /**
     * 推送 Webhook 事件通知：使用钉钉 ActionCard 卡片。
     *
     * @param userId    用户 ID
     * @param eventType Resend 事件类型，如 email.received
     * @param data      事件结构化数据，用于按字段渲染卡片
     */
    void sendWebhookEventNotification(Long userId, String eventType, Map<String, Object> data);
}
