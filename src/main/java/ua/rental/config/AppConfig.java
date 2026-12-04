package ua.rental.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

public class AppConfig {

    private static final String DEFAULT_RESOURCE = "app.properties";
    private final Properties properties = new Properties();

    public AppConfig() throws IOException {
        this(DEFAULT_RESOURCE);
    }

    public AppConfig(String resourcePath) throws IOException {
        Objects.requireNonNull(resourcePath, "resourcePath must not be null");

        ClassLoader classLoader = AppConfig.class.getClassLoader();
        if (classLoader == null) {
            classLoader = ClassLoader.getSystemClassLoader();
        }

        try (InputStream input = classLoader.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IOException(
                        "Configuration file '" + resourcePath + "' was not found on classpath");
            }

            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }

        // System properties override values from app.properties.
        for (String name : System.getProperties().stringPropertyNames()) {
            String value = System.getProperty(name);
            if (value != null) {
                properties.setProperty(name, value);
            }
        }
    }

    public AppConfig(Properties source) {
        Objects.requireNonNull(source, "source must not be null");

        for (String name : source.stringPropertyNames()) {
            String value = source.getProperty(name);
            if (value != null) {
                properties.setProperty(name, value);
            }
        }
    }

    public Optional<String> get(String key) {
        Objects.requireNonNull(key, "key must not be null");

        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(value.trim());
    }

    public String require(String key) {
        return get(key)
                .orElseThrow(() -> new IllegalStateException(
                        "Missing required configuration key: " + key));
    }

    public int requireInt(String key) {
        String raw = require(key);

        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException(
                    "Configuration key '" + key + "' must be an integer, got: '" + raw + "'",
                    ex);
        }
    }
}