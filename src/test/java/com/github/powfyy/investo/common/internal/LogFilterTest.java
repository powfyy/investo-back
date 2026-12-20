package com.github.powfyy.investo.common.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(OutputCaptureExtension.class)
class LogFilterTest {

    @Test
    void logsRequestAndClearsContextEvenOnFailure(CapturedOutput output) {
        var request = new MockHttpServletRequest("GET", "/profile");
        request.setUserPrincipal(() -> "user");
        request.setQueryString("token=secret");

        assertThrows(IOException.class, () -> new LogFilter().doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            assertThat(MDC.get("ClientID")).isEqualTo("user");
            UUID.fromString(MDC.get("RequestID"));
            throw new IOException();
        }));

        assertThat(output.getAll()).containsSubsequence("START GET /profile", "END GET /profile")
            .doesNotContain("secret");
        assertThat(MDC.get("RequestID")).isNull();
        assertThat(MDC.get("ClientID")).isNull();
    }
}
