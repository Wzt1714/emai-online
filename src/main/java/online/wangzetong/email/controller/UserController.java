package online.wangzetong.email.controller;

import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.Result;
import online.wangzetong.email.dto.AuthDtos;
import online.wangzetong.email.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public Result<AuthDtos.UserProfileResponse> profile(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId) {
        return Result.ok(userService.getProfile(userId));
    }
}
