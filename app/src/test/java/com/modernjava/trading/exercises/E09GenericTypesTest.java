package com.modernjava.trading.exercises;

import com.modernjava.trading.marketdata.LastValueCache;
import com.modernjava.trading.marketdata.MarketDataHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 9: generic types instead of raw types. Read docs/09-generics-fundamentals.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e09}.
 */
@Tag("exercise")
@Tag("e09")
@DisplayName("Exercise 9: generic types")
class E09GenericTypesTest {

    @Test
    void countsTradesPerSymbol() {
        MarketDataHandler handler = new MarketDataHandler();

        handler.onTrade("VOD.L");
        handler.onTrade("VOD.L");
        handler.onTrade("BARC.L");

        assertThat(handler.tradeCount("VOD.L")).isEqualTo(2);
        assertThat(handler.tradeCount("BARC.L")).isEqualTo(1);
    }

    @Test
    void lastValueCacheDeclaresKeyAndValueTypeParameters() {
        assertThat(LastValueCache.class.getTypeParameters())
                .extracting(type -> type.getName())
                .containsExactly("K", "V");
    }

    @Test
    void theHandlerUsesParameterizedCachesNotRawOnes() {
        Field[] caches = Arrays.stream(MarketDataHandler.class.getDeclaredFields())
                .filter(field -> field.getType() == LastValueCache.class)
                .toArray(Field[]::new);

        assertThat(caches).isNotEmpty().allSatisfy(field -> assertThat(field.getGenericType())
                .as("field %s should be LastValueCache<..., ...>", field.getName())
                .isInstanceOf(ParameterizedType.class));
    }
}
