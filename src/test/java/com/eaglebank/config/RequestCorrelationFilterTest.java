package com.eaglebank.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestCorrelationFilterTest {

    private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

    @Test
    void propagatesValidRequestIdIntoResponseAndLoggingContext() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "request-123");
        var response = new MockHttpServletResponse();
        var requestIdInChain = new AtomicReference<String>();

        filter.doFilter(
                request,
                response,
                (ignoredRequest, ignoredResponse) ->
                        requestIdInChain.set(MDC.get(RequestCorrelationFilter.REQUEST_ID_MDC_KEY)));

        assertThat(requestIdInChain).hasValue("request-123");
        assertThat(response.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER))
                .isEqualTo("request-123");
        assertThat(MDC.get(RequestCorrelationFilter.REQUEST_ID_MDC_KEY)).isNull();
    }

    @Test
    void replacesUnsafeRequestId() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "unsafe request id\nforged");
        var response = new MockHttpServletResponse();
        var requestIdInChain = new AtomicReference<String>();

        filter.doFilter(
                request,
                response,
                (ignoredRequest, ignoredResponse) ->
                        requestIdInChain.set(MDC.get(RequestCorrelationFilter.REQUEST_ID_MDC_KEY)));

        assertThat(requestIdInChain.get())
                .isNotEqualTo("unsafe request id\nforged")
                .matches("[a-f0-9-]{36}");
        assertThat(response.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER))
                .isEqualTo(requestIdInChain.get());
        assertThat(MDC.get(RequestCorrelationFilter.REQUEST_ID_MDC_KEY)).isNull();
    }
}
