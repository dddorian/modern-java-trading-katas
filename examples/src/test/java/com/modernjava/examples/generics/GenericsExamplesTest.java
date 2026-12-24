package com.modernjava.examples.generics;

import com.modernjava.examples.generics.Tree.Leaf;
import com.modernjava.examples.generics.Tree.Node;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GenericsExamplesTest {

    @Nested
    class Fundamentals {

        @Test
        void genericRecordsAndMethodsInferTheirTypeArguments() {
            Pair<String, Long> price = Pair.of("VOD.L", 100L);
            Pair<String, String> label = price.mapSecond(p -> p + " ticks");

            assertThat(label).isEqualTo(Pair.of("VOD.L", "100 ticks"));
        }

        @Test
        void typeArgumentsAreErasedAtRuntime() {
            List<String> strings = new ArrayList<>();
            List<Long> longs = new ArrayList<>();

            assertThat(strings.getClass()).isSameAs(longs.getClass());
        }

        @Test
        @SuppressWarnings({"rawtypes", "unchecked"})
        void rawTypesMoveTheFailureFromCompileTimeToTheReadSite() {
            List<Long> prices = new ArrayList<>();
            List raw = prices;          // compiles with a warning
            raw.add("not a price");     // compiles with a warning: heap pollution

            assertThatThrownBy(() -> {
                Long first = prices.get(0);   // the failure appears here, far from the bug
            }).isInstanceOf(ClassCastException.class);
        }

        @Test
        void diamondWorksWithAnonymousClassesSinceJava9() {
            Comparator<String> byLength = new Comparator<>() {
                @Override
                public int compare(String a, String b) {
                    return Integer.compare(a.length(), b.length());
                }
            };

            assertThat(byLength.compare("VOD.L", "BARC.L")).isNegative();
        }

        @Test
        void varKeepsTheFullGenericType() {
            var prices = new ArrayList<Long>();   // ArrayList<Long>, not ArrayList<Object>
            prices.add(100L);

            long first = prices.getFirst();

            assertThat(first).isEqualTo(100L);
        }
    }

    @Nested
    class BoundsAndWildcards {

        @Test
        void comparableSuperTAcceptsInheritedCompareTo() {
            // Timestamp implements Comparable<Date>, not Comparable<Timestamp>
            Timestamp early = new Timestamp(1_000);
            Timestamp late = new Timestamp(2_000);

            assertThat(GenericMethods.max(List.of(early, late))).isEqualTo(late);
        }

        @Test
        void intersectionBounds() {
            assertThat(GenericMethods.clamp(150, 0, 100)).isEqualTo(100);
            assertThat(GenericMethods.clamp(5L, 10L, 20L)).isEqualTo(10L);
        }

        @Test
        void producerExtendsConsumerSuper() {
            List<Integer> source = List.of(1, 2, 3);
            List<Number> target = new ArrayList<>();
            List<Object> anything = new ArrayList<>();

            GenericMethods.copy(source, target);      // T = Integer, target accepts ? super Integer
            GenericMethods.copy(source, anything);

            assertThat(target).containsExactly(1, 2, 3);
            assertThat(anything).containsExactly(1, 2, 3);
        }

        @Test
        void extendsAcceptsAnySubtypeList() {
            assertThat(GenericMethods.total(List.of(1, 2))).isEqualTo(3.0);
            assertThat(GenericMethods.total(List.of(new BigDecimal("1.5"), new BigDecimal("2.5")))).isEqualTo(4.0);
        }

        @Test
        void wildcardCaptureLetsAHelperWriteToAListOfUnknownType() {
            List<String> venues = new ArrayList<>(List.of("LSE", "CHIX"));

            GenericMethods.swap(venues, 0, 1);

            assertThat(venues).containsExactly("CHIX", "LSE");
        }

        @Test
        void genericArraysNeedAnArrayConstructor() {
            String[] three = GenericMethods.repeat("x", 3, String[]::new);

            assertThat(three).containsExactly("x", "x", "x");
            assertThat(three.getClass()).isEqualTo(String[].class);
        }

        @Test
        void safeVarargs() {
            assertThat(GenericMethods.listOf("a", "b")).containsExactly("a", "b");
        }
    }

    @Nested
    class TypeTokens {

        @Test
        void classObjectsKeepAHeterogeneousContainerTypeSafe() {
            TypeSafeRegistry registry = new TypeSafeRegistry();
            registry.register(String.class, "rates-desk");
            registry.register(Integer.class, 42);

            String desk = registry.lookup(String.class);   // no cast at the call site
            int answer = registry.lookup(Integer.class);

            assertThat(desk).isEqualTo("rates-desk");
            assertThat(answer).isEqualTo(42);
        }

        @Test
        @SuppressWarnings({"rawtypes", "unchecked"})
        void classCastRejectsTheWrongTypeAtTheDoor() {
            TypeSafeRegistry registry = new TypeSafeRegistry();
            Class raw = String.class;

            assertThatThrownBy(() -> registry.register(raw, 42)).isInstanceOf(ClassCastException.class);
        }
    }

    @Nested
    class GenericSealedTypes {

        private final Tree<String> tree = new Node<>(new Leaf<>("VOD.L"), new Node<>(new Leaf<>("BARC.L"), new Leaf<>("BT.L")));

        @Test
        void mapChangesTheElementTypeAndKeepsTheShape() {
            Tree<Integer> lengths = tree.map(String::length);

            assertThat(lengths).isEqualTo(new Node<>(new Leaf<>(5), new Node<>(new Leaf<>(6), new Leaf<>(4))));
        }

        @Test
        void recordPatternsDeconstructGenericRecords() {
            assertThat(tree.sum(String::length)).isEqualTo(15);
            assertThat(Tree.depth(tree)).isEqualTo(3);
        }
    }
}
