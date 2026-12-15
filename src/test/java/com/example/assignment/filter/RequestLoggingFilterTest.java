package com.example.assignment.filter;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void doFilter_generatesEightCharTraceIdSetsMdcEchoesHeaderAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/users");
        request.setQueryString("page=1");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> capturedTraceId = new AtomicReference<>();
        AtomicReference<String> capturedAction = new AtomicReference<>();

        FilterChain chain = (req, res) -> {
            capturedTraceId.set(MDC.get(RequestLoggingFilter.MDC_TRACE_ID));
            capturedAction.set(MDC.get(RequestLoggingFilter.MDC_ACTION));
            ((MockHttpServletResponse) res).setStatus(200);
        };

        filter.doFilter(request, response, chain);

        assertThat(capturedTraceId.get()).hasSize(8);
        assertThat(capturedAction.get()).isEqualTo("GET_ALL_USERS");
        assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).isEqualTo(capturedTraceId.get());
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    @Test
    void doFilter_reusesIncomingRequestIdHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/users");
        request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "  req-1234  ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> capturedTraceId = new AtomicReference<>();
        AtomicReference<String> capturedAction = new AtomicReference<>();

        FilterChain chain = (req, res) -> {
            capturedTraceId.set(MDC.get(RequestLoggingFilter.MDC_TRACE_ID));
            capturedAction.set(MDC.get(RequestLoggingFilter.MDC_ACTION));
        };

        filter.doFilter(request, response, chain);

        assertThat(capturedTraceId.get()).isEqualTo("req-1234");
        assertThat(capturedAction.get()).isEqualTo("CREATE_USER");
        assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).isEqualTo("req-1234");
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    @Test
    void doFilter_resolvesUserItemActionsAndClearsMdcOnException() throws Exception {
        assertAction("GET", "/users/1", "GET_USER_BY_ID");
        assertAction("PUT", "/users/1", "UPDATE_USER");
        assertAction("DELETE", "/users/1", "DELETE_USER");

        MockHttpServletRequest failingRequest = new MockHttpServletRequest("GET", "/users/99");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain failingChain = (req, res) -> {
            throw new IllegalStateException("boom");
        };

        assertThatThrownBy(() -> filter.doFilter(failingRequest, response, failingChain))
                .isInstanceOf(IllegalStateException.class);
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    private void assertAction(String method, String uri, String expectedAction) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> capturedAction = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) ->
                capturedAction.set(MDC.get(RequestLoggingFilter.MDC_ACTION)));

        assertThat(capturedAction.get()).isEqualTo(expectedAction);
    }
}
