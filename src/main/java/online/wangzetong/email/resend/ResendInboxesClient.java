package online.wangzetong.email.resend;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ResendInboxesClient {
    private final ResendClient client;

    public ResendModels.IdResponse create(String apiKey, ResendModels.CreateInboxRequest request) {
        return client.execute(apiKey, HttpMethod.POST, "/inboxes", request, null, ResendModels.IdResponse.class);
    }

    public ResendModels.ListResponse<ResendModels.InboxInfo> list(String apiKey) {
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/inboxes", null, null,
                new TypeReference<ResendModels.ListResponse<ResendModels.InboxInfo>>() {
                });
    }

    public Map<String, Object> get(String apiKey, String inboxIdOrEmail) {
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/inboxes/" + inboxIdOrEmail, null, null,
                new TypeReference<Map<String, Object>>() {
                });
    }

    public Map<String, Object> delete(String apiKey, String inboxIdOrEmail) {
        return client.executeTypeRef(apiKey, HttpMethod.DELETE, "/inboxes/" + inboxIdOrEmail, null, null,
                new TypeReference<Map<String, Object>>() {
                });
    }

    public List<ResendModels.InboxInfo> listAll(String apiKey) {
        ResendModels.ListResponse<ResendModels.InboxInfo> response = list(apiKey);
        return response == null ? null : response.getData();
    }
}
