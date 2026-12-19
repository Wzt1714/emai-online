package online.wangzetong.email.service.impl;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.ResultCode;
import online.wangzetong.email.dto.AuthDtos;
import online.wangzetong.email.entity.SysUser;
import online.wangzetong.email.mapper.SysUserMapper;
import online.wangzetong.email.security.CryptoUtils;
import online.wangzetong.email.security.JwtTokenProvider;
import online.wangzetong.email.service.AuthService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final SysUserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CryptoUtils cryptoUtils;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    @Transactional
    public AuthDtos.UserProfileResponse register(AuthDtos.RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setResendApiKey(cryptoUtils.encrypt(request.getResendApiKey().trim()));
        userMapper.insert(user);
        return toProfile(user);
    }

    @Override
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        SysUser user = userMapper.selectByUsername(request.getUsername().trim());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        AuthDtos.LoginResponse response = new AuthDtos.LoginResponse();
        response.setToken(jwtTokenProvider.createToken(user.getId()));
        response.setUser(toProfile(user));
        return response;
    }

    private AuthDtos.UserProfileResponse toProfile(SysUser user) {
        AuthDtos.UserProfileResponse profile = new AuthDtos.UserProfileResponse();
        profile.setId(user.getId());
        profile.setUsername(user.getUsername());
        profile.setCreatedAt(user.getCreatedAt());
        return profile;
    }
}
