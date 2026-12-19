package online.wangzetong.email.service.impl;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.ResultCode;
import online.wangzetong.email.dto.MailDtos;
import online.wangzetong.email.entity.SysUser;
import online.wangzetong.email.mapper.SysUserMapper;
import online.wangzetong.email.resend.ResendEmailsClient;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.security.CryptoUtils;
import online.wangzetong.email.service.InboxService;
import online.wangzetong.email.service.MailService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MailServiceImpl implements MailService {
    private final SysUserMapper userMapper;
    private final CryptoUtils cryptoUtils;
    private final ResendEmailsClient emailsClient;
    private final InboxService inboxService;

    @Override
    public String send(Long userId, MailDtos.SendMailRequest request) {
        ResendModels.SendEmailRequest resendRequest = new ResendModels.SendEmailRequest();
        resendRequest.setFrom(inboxService.resolveFromAddress(userId, request.getFrom()));
        resendRequest.setTo(request.getTo());
        resendRequest.setSubject(request.getSubject());
        resendRequest.setCc(request.getCc());
        resendRequest.setBcc(request.getBcc());
        resendRequest.setHtml(request.getHtml());
        resendRequest.setText(request.getText());
        ResendModels.IdResponse response = emailsClient.send(apiKey(userId), resendRequest);
        return response == null ? null : response.getId();
    }

    @Override
    public ResendModels.ListResponse<Map<String, Object>> listReceived(Long userId, MailDtos.ReceivedMailQuery query) {
        MailDtos.ReceivedMailQuery q = query == null ? new MailDtos.ReceivedMailQuery() : query;
        if (q.getAfter() != null && !q.getAfter().isEmpty()
                && q.getBefore() != null && !q.getBefore().isEmpty()) {
            throw new BusinessException("after 与 before 不能同时使用");
        }
        Map<String, String> params = new HashMap<>();
        if (q.getLimit() != null) {
            params.put("limit", String.valueOf(Math.max(1, Math.min(100, q.getLimit()))));
        }
        if (q.getAfter() != null && !q.getAfter().isEmpty()) {
            params.put("after", q.getAfter());
        }
        if (q.getBefore() != null && !q.getBefore().isEmpty()) {
            params.put("before", q.getBefore());
        }
        String to = q.getTo();
        if (to == null || to.trim().isEmpty()) {
            to = String.join(",", inboxService.getEmailAddresses(userId));
        }
        if (to != null && !to.isEmpty()) {
            params.put("to", to);
        }
        if (q.getStartDate() != null && !q.getStartDate().isEmpty()) {
            params.put("start_date", q.getStartDate());
        }
        if (q.getEndDate() != null && !q.getEndDate().isEmpty()) {
            params.put("end_date", q.getEndDate());
        }
        return emailsClient.listReceived(apiKey(userId), params);
    }

    @Override
    public Map<String, Object> getReceived(Long userId, String emailId, String htmlFormat) {
        return emailsClient.getReceived(apiKey(userId), emailId, htmlFormat);
    }

    private String apiKey(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return cryptoUtils.decrypt(user.getResendApiKey());
    }
}
