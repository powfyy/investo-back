package com.github.powfyy.investo.common.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(OutputCaptureExtension.class)
class ScheduledLoggingAspectTest {

    @Test
    void tracesEachRunAndRestoresContextAfterFailure(CapturedOutput output) {
        var target = new MarketDataJob();
        var factory = new AspectJProxyFactory(target);
        factory.addAspect(new ScheduledLoggingAspect());
        MarketDataJob job = factory.getProxy();

        try (var outer = MDC.putCloseable("RequestID", "outer")) {
            job.run();
            UUID first = target.requestId;
            target.fail = true;
            assertThrows(IllegalStateException.class, job::run);
            assertThat(target.requestId).isNotEqualTo(first);
            assertThat(MDC.get("RequestID")).isEqualTo("outer");
            assertThat(MDC.get("ClientID")).isNull();
        }
        assertThat(output.getAll()).containsSubsequence("START MarketDataJob.run", "END MarketDataJob.run",
            "START MarketDataJob.run", "FAILED MarketDataJob.run", "END MarketDataJob.run");
    }

    static class MarketDataJob {
        UUID requestId;
        boolean fail;

        @Scheduled(fixedDelay = 1000)
        public void run() {
            assertThat(MDC.get("ClientID")).isEqualTo("market-data-job");
            requestId = UUID.fromString(MDC.get("RequestID"));
            if (fail) {
                throw new IllegalStateException();
            }
        }
    }
}
