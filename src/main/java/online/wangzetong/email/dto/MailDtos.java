package online.wangzetong.email.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public final class MailDtos {
    private MailDtos() {
    }

    @Data
    public static class SendMailRequest {
        private String from;

        @NotNull(message = "to 不能为空")
        private Object to;

        @NotBlank(message = "subject 不能为空")
        private String subject;

        private Object cc;
        private Object bcc;
        private String html;
        private String text;
    }

    @Data
    public static class ReceivedMailQuery {
        private Integer limit;
        private String after;
        private String before;
        private String to;
        private String startDate;
        private String endDate;
        private String htmlFormat;
    }
}
