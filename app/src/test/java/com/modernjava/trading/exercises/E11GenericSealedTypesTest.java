package com.modernjava.trading.exercises;

import com.modernjava.trading.common.Outcome;
import com.modernjava.trading.quotes.Quote;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 11: generic sealed types and records. Read docs/11-generics-records-and-patterns.md
 * first. Do exercises 1, 2 and 9 before this one.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e11}.
 */
@Tag("exercise")
@Tag("e11")
@DisplayName("Exercise 11: generic sealed types")
class E11GenericSealedTypesTest {

    private static final Quote QUOTE = new Quote("LSE", "VOD.L", 100, 10, 104, 10);

    @Test
    void mappingAFailureLeavesItUnchangedAndNeverCallsTheMapper() {
        AtomicBoolean called = new AtomicBoolean();

        var mapped = Outcome.failure("LSE is down").map(q -> {
            called.set(true);
            return q;
        });

        assertThat(mapped).isEqualTo(Outcome.failure("LSE is down"));
        assertThat(called).isFalse();
    }

    @Test
    void outcomeIsASealedTypeWithOneTypeParameter() {
        assertThat(Outcome.class.isSealed()).isTrue();
        assertThat(Outcome.class.getTypeParameters()).hasSize(1);
    }

    @Test
    void successAndFailureAreRecords() {
        assertThat(Outcome.class.getPermittedSubclasses())
                .hasSize(2)
                .allMatch(Class::isRecord);
    }

    @Test
    void mapCanChangeTheValueType() {
        Method map = Arrays.stream(Outcome.class.getMethods())
                .filter(method -> method.getName().equals("map"))
                .findFirst()
                .orElseThrow();

        assertThat(map.getTypeParameters()).as("<U> Outcome<U> map(...)").hasSize(1);
    }

    @Test
    void successStillMapsAndFallsBack() {
        Quote widened = new Quote("LSE", "VOD.L", 99, 10, 105, 10);

        assertThat(Outcome.success(QUOTE).map(q -> widened)).isEqualTo(Outcome.success(widened));
        assertThat(Outcome.failure("down").orElse(QUOTE)).isEqualTo(QUOTE);
    }
}
