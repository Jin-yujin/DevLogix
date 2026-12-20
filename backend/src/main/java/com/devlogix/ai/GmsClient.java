package com.devlogix.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class GmsClient {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    @org.springframework.beans.factory.annotation.Autowired
    public GmsClient(
            @Value("${GMS_API_KEY:}") String apiKey,
            @Value("${GMS_MODEL:gpt-4o-mini}") String model) {

        this(apiKey, model, clientBuilder());
    }

    GmsClient(String apiKey, String model, RestClient.Builder builder) {
        this.apiKey = apiKey;
        this.model = model;
        this.restClient = builder.baseUrl("https://gms.ssafy.io/gmsapi/api.openai.com/v1").build();
    }

    private static RestClient.Builder clientBuilder() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        JdkClientHttpRequestFactory factory =
                new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(60));

        return RestClient.builder().requestFactory(factory);
    }

    public String chat(String prompt) {

        if (apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GMS API Key가 설정되지 않았습니다.");
        }

        Map<String, Object> request = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                )
        );

        try {
            GmsResponse response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers ->
                            headers.setBearerAuth(apiKey))
                    .body(request)
                    .retrieve()
                    .body(GmsResponse.class);

            if (response == null
                    || response.choices() == null
                    || response.choices().isEmpty()
                    || response.choices().get(0) == null
                    || response.choices().get(0).message() == null
                    || response.choices().get(0).message().content() == null
                    || response.choices().get(0).message().content().isBlank()) {

                throw new IllegalStateException(
                        "AI 응답이 비어 있습니다.");
            }

            return response.choices().get(0).message().content();

        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "GMS API 오류: HTTP " + e.getStatusCode().value());

        } catch (RestClientException e) {
            throw new IllegalStateException(
                    "GMS 연결 또는 응답 처리 실패");
        }
    }

    public String getModel() {
        return model;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GmsResponse(List<Choice> choices) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(Message message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String content) {}


}
