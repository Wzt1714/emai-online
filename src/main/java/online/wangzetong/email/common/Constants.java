package online.wangzetong.email.common;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class Constants {
    public static final String USER_ID_ATTRIBUTE = "currentUserId";
    public static final String AUTH_HEADER = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    public static final String CHANNEL_DINGTALK = "dingtalk";

    public static final List<String> DEFAULT_WEBHOOK_EVENTS = Collections.unmodifiableList(Arrays.asList(
            "email.received",
            "email.sent",
            "email.delivered",
            "email.delivery_delayed",
            "email.bounced",
            "email.complained",
            "email.failed"
    ));

    private Constants() {
    }
}
