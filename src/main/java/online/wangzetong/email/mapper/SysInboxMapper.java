package online.wangzetong.email.mapper;

import online.wangzetong.email.entity.SysInbox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysInboxMapper {
    List<SysInbox> selectByUserId(@Param("userId") Long userId);

    SysInbox selectById(@Param("id") Long id);

    SysInbox selectByUserIdAndEmail(@Param("userId") Long userId, @Param("emailAddress") String emailAddress);

    SysInbox selectByUserIdAndResendId(@Param("userId") Long userId, @Param("resendInboxId") String resendInboxId);

    int insert(SysInbox inbox);

    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
