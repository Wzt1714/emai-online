package online.wangzetong.email.controller;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.Result;
import online.wangzetong.email.dto.MailDtos;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.service.MailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/mail")
@RequiredArgsConstructor
public class MailController {
    private final MailService mailService;

    @PostMapping("/send")
    public Result<String> send(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @Valid @RequestBody MailDtos.SendMailRequest request) {
        return Result.ok(mailService.send(userId, request));
    }

    @GetMapping("/received")
    public Result<ResendModels.ListResponse<Map<String, Object>>> listReceived(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            MailDtos.ReceivedMailQuery query) {
        return Result.ok(mailService.listReceived(userId, query));
    }

    @GetMapping("/received/{id}")
    public Result<Map<String, Object>> getReceived(
            @RequestAttribute(Constants.USER_ID_ATTRIBUTE) Long userId,
            @PathVariable String id,
            @RequestParam(required = false) String htmlFormat) {
        return Result.ok(mailService.getReceived(userId, id, htmlFormat));
    }
}
