package online.wangzetong.email.mapper;

import online.wangzetong.email.entity.SysNotifyConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysNotifyConfigMapper {
    List<SysNotifyConfig> selectByUserId(@Param("userId") Long userId);

    SysNotifyConfig selectByUserIdAndChannel(@Param("userId") Long userId, @Param("channel") String channel);

    int insert(SysNotifyConfig config);

    int update(SysNotifyConfig config);
}
