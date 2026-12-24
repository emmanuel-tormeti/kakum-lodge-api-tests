package com.kakum.lodge.apitests.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Configuration file")
class ConfigFileTest {

    @Test
    void returnsAConfiguredValue() {
        assertEquals("value", ConfigFile.parse("some.key=value").required("some.key"));
    }

    @Test
    void failsWhenAKeyIsMissing() {
        assertFailsFor("other.key=value");
    }

    @Test
    void failsWhenAValueIsBlank() {
        assertFailsFor("some.key=   ");
    }

    private static void assertFailsFor(String text) {
        ConfigFile file = ConfigFile.parse(text);

        IllegalStateException failure =
                assertThrows(IllegalStateException.class, () -> file.required("some.key"));

        assertEquals("config.properties: 'some.key' is missing or blank", failure.getMessage());
    }
}
