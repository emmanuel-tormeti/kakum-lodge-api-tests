package com.kakum.lodge.apitests.config;

import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** Where the API under test is running. */
public final class BaseUrl {

    static final String NAME = "BASE_URL";
    static final String LOCAL = "http://localhost:8080";

    private BaseUrl() {
    }

    /**
     * The {@code BASE_URL} system property, then the environment variable of the same name,
     * then the local API.
     */
    public static String resolve() {
        return resolve(System::getProperty, System::getenv);
    }

    // CI passes an unset repository variable as an empty string, so blank counts as absent.
    static String resolve(UnaryOperator<String> properties, UnaryOperator<String> environment) {
        return Stream.of(properties, environment)
                .map(source -> source.apply(NAME))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElse(LOCAL);
    }
}
