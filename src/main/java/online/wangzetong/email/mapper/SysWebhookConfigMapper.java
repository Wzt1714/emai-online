package online.wangzetong.email.mapper;

import online.wangzetong.email.entity.SysWebhookConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysWebhookConfigMapper {
    List<SysWebhookConfig> selectByUserId(@Param("userId") Long userId);

    SysWebhookConfig selectById(@Param("id") Long id);

    SysWebhookConfig selectByUserIdAndResendId(@Param("userId") Long userId, @Param("resendWebhookId") String resendWebhookId);

    int insert(SysWebhookConfig config);

    int update(SysWebhookConfig config);

    int updateSigningSecret(@Param("userId") Long userId,
                            @Param("resendWebhookId") String resendWebhookId,
                            @Param("signingSecret") String signingSecret);

    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
