package com.devlogix.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GmsClientTests {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final String key = UUID.randomUUID().toString();
    private final GmsClient client = new GmsClient(key, "mock-model", builder);
    private static final String URL = "https://gms.ssafy.io/gmsapi/api.openai.com/v1/chat/completions";

    @Test
    void requestAndResponse() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer " + key))
                .andExpect(jsonPath("$.model").value("mock-model"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("prompt"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"result"}}]}
                        """, MediaType.APPLICATION_JSON));
        assertEquals("result", client.chat("prompt"));
        server.verify();
    }

    @Test
    void missingKeyDoesNotSendRequest() {
        var unconfigured = new GmsClient("", "mock-model", builder);
        assertThrows(IllegalStateException.class, () -> unconfigured.chat("prompt"));
        server.verify();
    }

    @Test
    void handlesUpstreamErrorsWithoutReturningResponseBody() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).body("private detail"));
        server.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("private detail")));
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"choices\":[null]}", MediaType.APPLICATION_JSON));
        for (int n = 0; n < 3; n++) {
            var error = assertThrows(IllegalStateException.class, () -> client.chat("prompt"));
            assertFalse(error.getMessage().contains("private detail"));
        }
        server.verify();
    }
}
