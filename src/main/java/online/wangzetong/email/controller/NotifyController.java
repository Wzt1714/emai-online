package online.wangzetong.email.controller;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.Result;
import online.wangzetong.email.dto.NotifyDtos;
import online.wangzetong.email.service.NotifyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/notify")
@RequiredArgsConstructor
public class NotifyController {
    private final NotifyService notifyService;

    @PostMapping("/config")
    public Result<NotifyDtos.NotifyConfigVO> save(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody NotifyDtos.NotifyConfigRequest request) {
        return Result.ok(notifyService.save(userId, request));
    }

    @GetMapping("/config")
    public Result<List<NotifyDtos.NotifyConfigVO>> list(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId) {
        return Result.ok(notifyService.list(userId));
    }
}
