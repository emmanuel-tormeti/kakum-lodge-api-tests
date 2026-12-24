package com.kakum.lodge.apitests.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Base URL")
class BaseUrlTest {

    private static final String FROM_PROPERTY = "http://property.example";
    private static final String FROM_ENVIRONMENT = "http://environment.example";
    private static final String FROM_FILE = "http://file.example";

    @Test
    void prefersTheSystemProperty() {
        assertEquals(FROM_PROPERTY, BaseUrl.resolve(
                name -> FROM_PROPERTY, name -> FROM_ENVIRONMENT, () -> FROM_FILE));
    }

    @Test
    void usesTheEnvironmentVariableWithoutASystemProperty() {
        assertEquals(FROM_ENVIRONMENT, BaseUrl.resolve(
                name -> null, name -> FROM_ENVIRONMENT, () -> FROM_FILE));
    }

    @Test
    void fallsBackToTheConfigurationFile() {
        assertEquals(FROM_FILE, BaseUrl.resolve(name -> null, name -> null, () -> FROM_FILE));
    }

    @Test
    void treatsABlankValueAsAbsent() {
        assertEquals(FROM_FILE, BaseUrl.resolve(name -> " ", name -> "", () -> FROM_FILE));
    }
}
