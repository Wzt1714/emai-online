package online.wangzetong.email.service;

import online.wangzetong.email.dto.InboxDtos;
import online.wangzetong.email.resend.ResendModels;

import java.util.List;

public interface InboxService {
    InboxDtos.InboxVO create(Long userId, InboxDtos.CreateInboxRequest request);

    ResendModels.ListResponse<ResendModels.InboxInfo> list(Long userId);

    void delete(Long userId, Long inboxId);

    List<String> getEmailAddresses(Long userId);

    String resolveFromAddress(Long userId, String from);
}
