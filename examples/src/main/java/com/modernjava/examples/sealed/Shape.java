package com.modernjava.examples.sealed;

/**
 * A sealed abstract class, to show the three ways a permitted subclass can be
 * declared: final, sealed (with its own permits), or non-sealed (open again).
 */
public abstract sealed class Shape permits Shape.Circle, Shape.Polygon, Shape.Freeform {

    public abstract double area();

    public static final class Circle extends Shape {
        private final double radius;

        public Circle(double radius) {
            this.radius = radius;
        }

        @Override
        public double area() {
            return Math.PI * radius * radius;
        }
    }

    public abstract static sealed class Polygon extends Shape permits Square {
    }

    public static final class Square extends Polygon {
        private final double side;

        public Square(double side) {
            this.side = side;
        }

        @Override
        public double area() {
            return side * side;
        }
    }

    /** Anyone may extend this one, so a switch over Shape needs a case for Freeform itself. */
    public static non-sealed class Freeform extends Shape {
        @Override
        public double area() {
            return 0;
        }
    }
}
