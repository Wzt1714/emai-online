package online.wangzetong.email.resend;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ResendEmailsClient {
    private final ResendClient client;

    public ResendModels.IdResponse send(String apiKey, ResendModels.SendEmailRequest request) {
        return client.execute(apiKey, HttpMethod.POST, "/emails", request, null, ResendModels.IdResponse.class);
    }

    public ResendModels.ListResponse<Map<String, Object>> listReceived(String apiKey, Map<String, String> query) {
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/emails/receiving", null, query,
                new TypeReference<ResendModels.ListResponse<Map<String, Object>>>() {
                });
    }

    public Map<String, Object> getReceived(String apiKey, String emailId, String htmlFormat) {
        Map<String, String> query = null;
        if (htmlFormat != null && !htmlFormat.isEmpty()) {
            query = new java.util.HashMap<>();
            query.put("html_format", htmlFormat);
        }
        return client.executeTypeRef(apiKey, HttpMethod.GET, "/emails/receiving/" + emailId, null, query,
                new TypeReference<Map<String, Object>>() {
                });
    }
}
