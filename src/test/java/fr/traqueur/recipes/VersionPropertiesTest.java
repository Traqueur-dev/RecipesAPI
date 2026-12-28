package fr.traqueur.recipes;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class VersionPropertiesTest {

    @Test
    void theVersionIsPackagedWithTheLibrary() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/recipeapi.properties")) {
            assertNotNull(stream, "recipeapi.properties is not on the classpath");
            Properties properties = new Properties();
            properties.load(stream);
            assertFalse(properties.getProperty("version", "").isBlank());
        }
    }
}
