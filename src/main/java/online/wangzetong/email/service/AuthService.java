package online.wangzetong.email.service;

import online.wangzetong.email.dto.AuthDtos;

public interface AuthService {
    AuthDtos.UserProfileResponse register(AuthDtos.RegisterRequest request);

    AuthDtos.LoginResponse login(AuthDtos.LoginRequest request);
}
