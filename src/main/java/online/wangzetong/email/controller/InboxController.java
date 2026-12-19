package online.wangzetong.email.controller;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.Result;
import online.wangzetong.email.dto.InboxDtos;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.service.InboxService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/inbox")
@RequiredArgsConstructor
public class InboxController {
    private final InboxService inboxService;

    @PostMapping
    public Result<InboxDtos.InboxVO> create(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody InboxDtos.CreateInboxRequest request) {
        return Result.ok(inboxService.create(userId, request));
    }

    @GetMapping
    public Result<ResendModels.ListResponse<ResendModels.InboxInfo>> list(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId) {
        return Result.ok(inboxService.list(userId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable Long id) {
        inboxService.delete(userId, id);
        return Result.ok(null);
    }
}
