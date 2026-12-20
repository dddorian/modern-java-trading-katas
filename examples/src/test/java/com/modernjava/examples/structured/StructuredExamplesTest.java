package com.modernjava.examples.structured;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StructuredExamplesTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(1);

    private static long slow(long value, long millis) throws InterruptedException {
        Thread.sleep(millis);
        return value;
    }

    @Test
    void bothSubtasksSucceed() throws Exception {
        PreTradeCheck check = new PreTradeCheck(s -> slow(100, 50), c -> slow(10_000, 80), TIMEOUT);

        PreTradeCheck.Result result = check.check("client-1", "VOD.L");

        assertThat(result).isEqualTo(new PreTradeCheck.Result(100, 10_000));
        assertThat(result.affordable(100)).isTrue();
    }

    @Test
    void aFailureCancelsTheSiblingAndIsThrownToTheCaller() {
        CountDownLatch creditInterrupted = new CountDownLatch(1);
        PreTradeCheck check = new PreTradeCheck(
                s -> {
                    Thread.sleep(50);   // give the credit call time to start: a cancelled subtask may never run at all
                    throw new IllegalStateException("no price for " + s);
                },
                c -> {
                    try {
                        return slow(1, 10_000);
                    } catch (InterruptedException e) {
                        creditInterrupted.countDown();
                        throw e;
                    }
                },
                TIMEOUT);

        assertThatThrownBy(() -> check.check("client-1", "VOD.L"))
                .isInstanceOf(StructuredTaskScope.FailedException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
        // close() waits for every subtask, so by now the credit call has been interrupted and has finished
        assertThat(creditInterrupted.getCount()).isZero();
    }

    @Test
    void aTimeoutCancelsEverythingAndThrowsTimeoutException() {
        PreTradeCheck check = new PreTradeCheck(s -> slow(1, 10_000), c -> slow(1, 10_000), Duration.ofMillis(100));

        long start = System.nanoTime();
        assertThatThrownBy(() -> check.check("client-1", "VOD.L"))
                .isInstanceOf(StructuredTaskScope.TimeoutException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void anySuccessfulResultReturnsTheFastestAndCancelsTheOthers() throws Exception {
        CountDownLatch slowInterrupted = new CountDownLatch(1);
        List<Callable<String>> replicas = List.of(
                () -> {
                    try {
                        Thread.sleep(10_000);
                        return "slow";
                    } catch (InterruptedException e) {
                        slowInterrupted.countDown();
                        throw e;
                    }
                },
                () -> { throw new IllegalStateException("down"); },
                () -> {
                    Thread.sleep(20);
                    return "fast";
                });

        assertThat(Hedged.firstOf(replicas)).isEqualTo("fast");
        assertThat(slowInterrupted.await(0, TimeUnit.MILLISECONDS)).isTrue();
    }

    @Test
    void aCustomJoinerStopsAfterTheFirstNSuccesses() throws Exception {
        List<Callable<Long>> calls = List.of(
                () -> slow(1, 10), () -> slow(2, 30), () -> slow(3, 10_000), () -> slow(4, 10_000));

        long start = System.nanoTime();
        List<Long> firstTwo = Hedged.firstN(2, calls);

        assertThat(firstTwo).containsExactlyInAnyOrder(1L, 2L);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
    }

    @Test
    void subtasksRunInVirtualThreadsByDefault() throws Exception {
        try (var scope = StructuredTaskScope.<Boolean>open()) {
            var subtask = scope.fork(() -> Thread.currentThread().isVirtual());
            scope.join();
            assertThat(subtask.get()).isTrue();
        }
    }
}
