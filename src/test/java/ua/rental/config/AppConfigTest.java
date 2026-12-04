package ua.rental.config;

import org.junit.jupiter.api.Test;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @Test
    void missingKeyThrowsExceptionWithKeyName() {
        Properties properties = new Properties();
        properties.setProperty("equipment.file", "data/equipment.json");

        AppConfig config = new AppConfig(properties);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> config.require("missing.key"));

        assertTrue(exception.getMessage().contains("missing.key"));
    }
}