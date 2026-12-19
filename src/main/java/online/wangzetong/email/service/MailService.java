package online.wangzetong.email.service;

import online.wangzetong.email.dto.MailDtos;
import online.wangzetong.email.resend.ResendModels;

import java.util.Map;

public interface MailService {
    String send(Long userId, MailDtos.SendMailRequest request);

    ResendModels.ListResponse<Map<String, Object>> listReceived(Long userId, MailDtos.ReceivedMailQuery query);

    Map<String, Object> getReceived(Long userId, String emailId, String htmlFormat);
}
