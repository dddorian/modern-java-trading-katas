package com.modernjava.examples.scoped;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.concurrent.Executors;

import static com.modernjava.examples.scoped.CurrentUser.USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScopedValuesExamplesTest {

    @Test
    void aBindingLastsExactlyAsLongAsTheCall() {
        assertThat(CurrentUser.handleRequest("alice")).isEqualTo("hello alice");
        assertThat(USER.isBound()).isFalse();
    }

    @Test
    void getThrowsWhenNothingIsBound() {
        assertThatThrownBy(USER::get).isInstanceOf(NoSuchElementException.class);
        assertThat(CurrentUser.nameOrAnonymous()).isEqualTo("anonymous");
    }

    @Test
    void theBindingIsRemovedEvenWhenTheCallThrows() {
        assertThatThrownBy(() -> ScopedValue.where(USER, "alice").run(() -> {
            throw new IllegalStateException("boom");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(USER.isBound()).isFalse();
    }

    @Test
    void anInnerBindingShadowsTheOuterOneForItsDurationOnly() {
        ScopedValue.where(USER, "alice").run(() -> {
            assertThat(USER.get()).isEqualTo("alice");
            ScopedValue.where(USER, "system").run(() -> assertThat(USER.get()).isEqualTo("system"));
            assertThat(USER.get()).isEqualTo("alice");
        });
    }

    @Test
    void structuredTaskScopeSubtasksInheritTheBinding() throws Exception {
        assertThat(CurrentUser.handleInParallel("bob")).isEqualTo("bob@task1,bob@task2");
    }

    @Test
    void plainExecutorThreadsDoNotInheritTheBinding() throws Exception {
        ScopedValue.where(USER, "alice").call(() -> {
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                assertThat(executor.submit(USER::isBound).get()).isFalse();
            }
            return null;
        });
    }

    @Test
    void severalValuesCanBeBoundAtOnce() {
        ScopedValue<String> desk = ScopedValue.newInstance();

        String result = ScopedValue.where(USER, "alice").where(desk, "rates")
                .call(() -> USER.get() + " on " + desk.get());

        assertThat(result).isEqualTo("alice on rates");
    }
}
