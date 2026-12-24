package com.kakum.lodge.apitests.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Base URL")
class BaseUrlTest {

    private static final String FROM_PROPERTY = "http://property.example";
    private static final String FROM_ENVIRONMENT = "http://environment.example";

    @Test
    void prefersTheSystemProperty() {
        assertEquals(FROM_PROPERTY,
                BaseUrl.resolve(name -> FROM_PROPERTY, name -> FROM_ENVIRONMENT));
    }

    @Test
    void usesTheEnvironmentVariableWithoutASystemProperty() {
        assertEquals(FROM_ENVIRONMENT, BaseUrl.resolve(name -> null, name -> FROM_ENVIRONMENT));
    }

    @Test
    void fallsBackToTheLocalApi() {
        assertEquals(BaseUrl.LOCAL, BaseUrl.resolve(name -> null, name -> null));
    }

    @Test
    void treatsABlankValueAsAbsent() {
        assertEquals(BaseUrl.LOCAL, BaseUrl.resolve(name -> " ", name -> ""));
    }
}
