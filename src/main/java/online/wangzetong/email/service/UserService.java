package online.wangzetong.email.service;

import online.wangzetong.email.dto.AuthDtos;

public interface UserService {
    AuthDtos.UserProfileResponse getProfile(Long userId);
}
