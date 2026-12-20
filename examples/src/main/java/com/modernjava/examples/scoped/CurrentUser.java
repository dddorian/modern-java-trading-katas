package com.modernjava.examples.scoped;

import java.util.concurrent.StructuredTaskScope;

/** A ScopedValue holding the signed-in user for the duration of a request. */
public final class CurrentUser {

    public static final ScopedValue<String> USER = ScopedValue.newInstance();

    private CurrentUser() {
    }

    /** Reads the binding, with a fallback when nothing is bound. */
    public static String nameOrAnonymous() {
        return USER.orElse("anonymous");
    }

    /** Binds the user, then calls code that reads it without passing it down. */
    public static String handleRequest(String user) {
        return ScopedValue.where(USER, user).call(CurrentUser::greeting);
    }

    private static String greeting() {
        return "hello " + USER.get();
    }

    /** Forked subtasks inherit the caller's bindings. */
    public static String handleInParallel(String user) throws InterruptedException {
        return ScopedValue.where(USER, user).call(() -> {
            try (var scope = StructuredTaskScope.<String>open()) {
                var first = scope.fork(() -> USER.get() + "@task1");
                var second = scope.fork(() -> USER.get() + "@task2");
                scope.join();
                return first.get() + "," + second.get();
            }
        });
    }
}
