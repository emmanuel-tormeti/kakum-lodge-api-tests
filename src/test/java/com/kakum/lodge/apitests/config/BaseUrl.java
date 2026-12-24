package com.kakum.lodge.apitests.config;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** Where the API under test is running. */
public final class BaseUrl {

    private static final String NAME = "BASE_URL";
    private static final String FILE_KEY = "base.url";

    private BaseUrl() {
    }

    /**
     * The {@code BASE_URL} system property, then the environment variable of the same name,
     * then the configuration file.
     */
    public static String resolve() {
        return resolve(System::getProperty, System::getenv,
                () -> ConfigFile.load().required(FILE_KEY));
    }

    // CI passes an unset repository variable as an empty string, so blank counts as absent.
    static String resolve(UnaryOperator<String> properties, UnaryOperator<String> environment,
                          Supplier<String> file) {
        return Stream.of(properties, environment)
                .map(source -> source.apply(NAME))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElseGet(file);
    }
}
