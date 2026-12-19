package online.wangzetong.email.service.impl;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.ResultCode;
import online.wangzetong.email.dto.InboxDtos;
import online.wangzetong.email.entity.SysInbox;
import online.wangzetong.email.entity.SysUser;
import online.wangzetong.email.mapper.SysInboxMapper;
import online.wangzetong.email.mapper.SysUserMapper;
import online.wangzetong.email.resend.ResendException;
import online.wangzetong.email.resend.ResendInboxesClient;
import online.wangzetong.email.resend.ResendModels;
import online.wangzetong.email.security.CryptoUtils;
import online.wangzetong.email.service.InboxService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InboxServiceImpl implements InboxService {
    private final SysUserMapper userMapper;
    private final SysInboxMapper inboxMapper;
    private final CryptoUtils cryptoUtils;
    private final ResendInboxesClient inboxesClient;

    @Override
    @Transactional
    public InboxDtos.InboxVO create(Long userId, InboxDtos.CreateInboxRequest request) {
        ResendModels.CreateInboxRequest resendRequest = new ResendModels.CreateInboxRequest();
        resendRequest.setEmailAddress(request.getEmailAddress().trim());
        resendRequest.setName(request.getName());
        resendRequest.setFromName(request.getFromName());
        resendRequest.setForwarding(request.getForwarding());

        ResendModels.IdResponse created;
        try {
            created = inboxesClient.create(apiKey(userId), resendRequest);
        } catch (ResendException e) {
            throw friendlyCreateError(e);
        }
        if (created == null || created.getId() == null) {
            throw new BusinessException(ResultCode.RESEND_ERROR, "Resend 未返回收件箱 ID");
        }
        SysInbox inbox = new SysInbox();
        inbox.setUserId(userId);
        inbox.setResendInboxId(created.getId());
        inbox.setEmailAddress(resendRequest.getEmailAddress());
        inbox.setName(resendRequest.getName());
        inbox.setFromName(resendRequest.getFromName());
        inboxMapper.insert(inbox);
        return toVO(inbox);
    }

    @Override
    public ResendModels.ListResponse<ResendModels.InboxInfo> list(Long userId) {
        ResendModels.ListResponse<ResendModels.InboxInfo> response = inboxesClient.list(apiKey(userId));
        if (response != null && response.getData() != null) {
            for (ResendModels.InboxInfo info : response.getData()) {
                if (info.getId() != null && info.getEmailAddress() != null
                        && inboxMapper.selectByUserIdAndResendId(userId, info.getId()) == null) {
                    SysInbox inbox = new SysInbox();
                    inbox.setUserId(userId);
                    inbox.setResendInboxId(info.getId());
                    inbox.setEmailAddress(info.getEmailAddress());
                    inbox.setName(info.getName());
                    inbox.setFromName(info.getFromName());
                    inboxMapper.insert(inbox);
                }
            }
        }
        return response;
    }

    @Override
    @Transactional
    public void delete(Long userId, Long inboxId) {
        SysInbox inbox = inboxMapper.selectById(inboxId);
        if (inbox == null || !userId.equals(inbox.getUserId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收件箱不存在");
        }
        inboxesClient.delete(apiKey(userId), inbox.getResendInboxId());
        inboxMapper.deleteByIdAndUserId(inboxId, userId);
    }

    @Override
    public List<String> getEmailAddresses(Long userId) {
        List<SysInbox> inboxes = inboxMapper.selectByUserId(userId);
        if (inboxes == null || inboxes.isEmpty()) {
            return Collections.emptyList();
        }
        return inboxes.stream()
                .map(SysInbox::getEmailAddress)
                .filter(address -> address != null && !address.isEmpty())
                .collect(Collectors.toList());
    }

    @Override
    public String resolveFromAddress(Long userId, String from) {
        List<String> addresses = getEmailAddresses(userId);
        if (from == null || from.trim().isEmpty()) {
            if (addresses.isEmpty()) {
                throw new BusinessException("当前用户没有可用收件箱，请先创建收件箱");
            }
            return addresses.get(0);
        }
        String value = from.trim();
        if (addresses.stream().anyMatch(value::equalsIgnoreCase)) {
            return value;
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "发件地址不属于当前用户，请从自己的收件箱中选择");
    }

    private String apiKey(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return cryptoUtils.decrypt(user.getResendApiKey());
    }

    private BusinessException friendlyCreateError(ResendException e) {
        if (e.getStatus() == 409) {
            return new BusinessException(ResultCode.CONFLICT, "该收件箱地址已被占用，请更换地址");
        }
        if (e.getStatus() == 403) {
            return new BusinessException(ResultCode.FORBIDDEN, "Resend 收件箱额度不足，请升级套餐或开启按量付费");
        }
        if (e.getStatus() == 422) {
            return new BusinessException("域名未完成验证：请确认 DKIM/SPF 已验证，并配置 MX 或启用 forwarding");
        }
        return new BusinessException(ResultCode.RESEND_ERROR, "Resend 创建收件箱失败：" + e.getMessage());
    }

    private InboxDtos.InboxVO toVO(SysInbox inbox) {
        InboxDtos.InboxVO vo = new InboxDtos.InboxVO();
        vo.setId(inbox.getId());
        vo.setResendInboxId(inbox.getResendInboxId());
        vo.setEmailAddress(inbox.getEmailAddress());
        vo.setName(inbox.getName());
        vo.setFromName(inbox.getFromName());
        vo.setCreatedAt(inbox.getCreatedAt());
        return vo;
    }
}
