package com.mindops.ragservice.infrastructure.web;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RagAnswerRequestSizeLimitFilterTest {
    @Test
    void rejectsDeclaredOversizedBodiesBeforePassingThemToTheChain() throws Exception {
        var request = request("12345678901");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        new RagAnswerRequestSizeLimitFilter(10).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void rejectsChunkedOversizedBodiesWithBoundedReading() throws Exception {
        var request = new UnknownLengthRequest(request("12345678901"));
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        new RagAnswerRequestSizeLimitFilter(10).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void replaysAnAcceptedBodyForJsonDeserialization() throws Exception {
        var request = request("{\"question\":\"ok\"}");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();

        new RagAnswerRequestSizeLimitFilter(32).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest().getInputStream().readAllBytes())
                .isEqualTo("{\"question\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
    }

    private MockHttpServletRequest request(String body) {
        var request = new MockHttpServletRequest("POST", "/api/rag/answers");
        request.setServletPath("/api/rag/answers");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }

    private static final class UnknownLengthRequest extends jakarta.servlet.http.HttpServletRequestWrapper {
        private UnknownLengthRequest(jakarta.servlet.http.HttpServletRequest request) {
            super(request);
        }

        @Override
        public int getContentLength() {
            return -1;
        }

        @Override
        public long getContentLengthLong() {
            return -1;
        }
    }
}
