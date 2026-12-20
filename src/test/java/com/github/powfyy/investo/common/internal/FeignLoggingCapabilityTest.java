package com.github.powfyy.investo.common.internal;

import feign.Feign;
import feign.RequestLine;
import feign.Response;
import feign.RetryableException;
import feign.Retryer;
import feign.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(OutputCaptureExtension.class)
class FeignLoggingCapabilityTest {

    @Test
    void logsSuccessAndFailureWithoutQueryParameters(CapturedOutput output) {
        var client = Feign.builder()
            .addCapability(new FeignLoggingCapability())
            .retryer(Retryer.NEVER_RETRY)
            .client((request, options) -> {
                if (request.url().contains("/failure")) {
                    throw new IOException("timeout");
                }
                return Response.builder().request(request).status(204).build();
            })
            .target(new Target.HardCodedTarget<>(MarketClient.class, "moex", "https://example.org/iss"));

        client.prices();
        assertThrows(RetryableException.class, client::failure);

        assertThat(output.getAll())
            .containsPattern("GET moex/iss/prices выполнен за [0-9]+ ms")
            .containsPattern("GET moex/iss/failure выполнен за [0-9]+ ms")
            .doesNotContain("secret");
    }

    interface MarketClient {
        @RequestLine("GET /prices?token=secret")
        void prices();

        @RequestLine("GET /failure")
        void failure();
    }
}
