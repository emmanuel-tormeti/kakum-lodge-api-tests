package com.kakum.lodge.apitests.config;

import com.kakum.lodge.apitests.support.ClasspathFile;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.Properties;

public final class ConfigFile {

    private static final String NAME = "config.properties";

    private final Properties values;

    private ConfigFile(Properties values) {
        this.values = values;
    }

    public static ConfigFile load() {
        return parse(ClasspathFile.read(NAME));
    }

    static ConfigFile parse(String text) {
        Properties values = new Properties();
        try {
            values.load(new StringReader(text));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot parse " + NAME, e);
        }
        return new ConfigFile(values);
    }

    public String required(String key) {
        String value = values.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(NAME + ": '" + key + "' is missing or blank");
        }
        return value.strip();
    }
}
