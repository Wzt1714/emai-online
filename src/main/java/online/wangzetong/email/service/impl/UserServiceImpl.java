package online.wangzetong.email.service.impl;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.ResultCode;
import online.wangzetong.email.dto.AuthDtos;
import online.wangzetong.email.entity.SysUser;
import online.wangzetong.email.mapper.SysUserMapper;
import online.wangzetong.email.service.UserService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final SysUserMapper userMapper;

    @Override
    public AuthDtos.UserProfileResponse getProfile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        AuthDtos.UserProfileResponse profile = new AuthDtos.UserProfileResponse();
        profile.setId(user.getId());
        profile.setUsername(user.getUsername());
        profile.setCreatedAt(user.getCreatedAt());
        return profile;
    }
}
