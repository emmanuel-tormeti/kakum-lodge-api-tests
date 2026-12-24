package com.kakum.lodge.apitests.config;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

public final class BaseUrl {

    private static final String NAME = "BASE_URL";
    private static final String FILE_KEY = "base.url";

    private BaseUrl() {
    }

    public static String resolve() {
        return resolve(System::getProperty, System::getenv,
                () -> ConfigFile.load().required(FILE_KEY));
    }

    // An empty environment variable means that no address was chosen, so blank counts as absent.
    static String resolve(UnaryOperator<String> properties, UnaryOperator<String> environment,
                          Supplier<String> file) {
        return Stream.of(properties, environment)
                .map(source -> source.apply(NAME))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElseGet(file);
    }
}
