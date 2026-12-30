package com.modernjava.examples.junit6;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.util.DefaultLocale;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

/** The Jupiter features this project's tests use, plus the ones added since JUnit 5.10. See docs/00-junit-6.md. */
class JUnit6FeaturesTest {

    // ---- Used throughout the project ----------------------------------------------

    @Nested
    @DisplayName("Features the project's tests use")
    class UsedInThisProject {

        @ParameterizedTest(name = "{0} is a value type")
        @ValueSource(classes = {String.class, Long.class})
        void valueSourceCanSupplyClasses(Class<?> type) {
            assertThat(type.getPackageName()).isEqualTo("java.lang");
        }

        static Stream<Arguments> fees() {
            return Stream.of(Arguments.of("wire", 2_500L), Arguments.of("internal", 0L));
        }

        @ParameterizedTest
        @MethodSource("fees")
        void methodSourceSuppliesSeveralArguments(String type, long fee) {
            assertThat(fee).isNotNegative();
        }

        @Test
        @Tag("example")   // the build filters on tags: see excludedGroups in pom.xml
        void tagsGroupTests(TestInfo info) {
            assertThat(info.getTags()).contains("example");
        }

        @Test
        void assertTimeoutPreemptivelyAbortsSlowCode() {
            assertTimeoutPreemptively(Duration.ofSeconds(1), () -> Thread.sleep(10));
        }
    }

    // ---- Newer parameterized-test features (5.11 to 6.x) --------------------------

    static final List<String> SYMBOLS = List.of("VOD.L", "BARC.L");

    @Nested
    @DisplayName("Newer parameterized tests")
    class NewerParameterizedTests {

        @ParameterizedTest
        @FieldSource("com.modernjava.examples.junit6.JUnit6FeaturesTest#SYMBOLS")   // since 5.11
        void fieldSourceReadsAFieldInsteadOfAFactoryMethod(String symbol) {
            assertThat(symbol).endsWith(".L");
        }

        static Stream<Arguments> namedCases() {
            return Stream.of(
                    argumentSet("small order", 10L),                  // since 5.11: names the whole set
                    argumentSet("block trade", 1_000_000L));
        }

        @ParameterizedTest
        @MethodSource("namedCases")
        void argumentSetsGiveReadableDisplayNames(long quantity, TestInfo info) {
            assertThat(info.getDisplayName()).containsAnyOf("small order", "block trade");
        }
    }

    // ---- Resource handling and ordering ---------------------------------------------

    @Nested
    @DisplayName("Resources, ordering, locale and timeouts")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class ResourcesAndOrdering {

        @AutoClose   // since 5.11: closed after each test, no @AfterEach needed
        final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

        final List<String> calls = new ArrayList<>();

        @Test
        @Order(1)
        void autoCloseClosesTheFieldAfterTheTest() throws Exception {
            assertThat(executor.submit(() -> 42).get(1, TimeUnit.SECONDS)).isEqualTo(42);
        }

        @Test
        @Order(2)
        @DefaultLocale("de-DE")   // since 6.1 (from JUnit Pioneer): restored afterwards
        void defaultLocaleSetsAndRestoresTheLocale() {
            assertThat(Locale.getDefault()).isEqualTo(Locale.GERMANY);
            assertThat("%.2f".formatted(1.5)).isEqualTo("1,50");
        }

        @Test
        @Order(3)
        @Timeout(value = 1, unit = TimeUnit.SECONDS)   // fails the test if it runs longer
        void timeoutAnnotation() {
            calls.add("ran");
            assertThat(calls).hasSize(1);
        }

        @Nested
        class InnerClassesInheritTheOrderer {   // since 6.0: @TestMethodOrder is inherited by @Nested

            @Test
            @Order(2)
            void second() {
            }

            @Test
            @Order(1)
            void first() {
            }
        }
    }

    // ---- Parameterized classes (5.13) ----------------------------------------------

    @Nested
    @ParameterizedClass   // every test in the class runs once per argument
    @ValueSource(ints = {1, 4})
    class ParameterizedClasses {

        @Parameter   // field injection; constructor injection also works
        int carriers;

        @Test
        void runsOncePerValue() {
            assertThat(carriers).isIn(1, 4);
        }

        @Test
        void andThisTestToo() {
            assertThat(carriers).isPositive();
        }
    }
}
