package com.udacity.webcrawler.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * A static utility class that loads a JSON configuration file.
 */
public final class ConfigurationLoader {

    private final Path path;

    /**
     * Create a {@link ConfigurationLoader} that loads configuration from the given {@link Path}.
     */
    public ConfigurationLoader(Path path) {
        this.path = Objects.requireNonNull(path);
    }

    /**
     * Loads configuration from this {@link ConfigurationLoader}'s path
     *
     * @return the loaded {@link CrawlerConfiguration}.
     */
    public CrawlerConfiguration load() {
        try (Reader read = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return read(read);
        } catch (IOException excep) {
            throw new UncheckedIOException(excep);
        }
    }

    /**
     * Loads crawler configuration from the given reader.
     *
     * @param reader a Reader pointing to a JSON string that contains crawler configuration.
     * @return a crawler configuration
     */
    public static CrawlerConfiguration read(Reader reader) {
        // This is here to get rid of the unused variable warning.
        try {
            ObjectMapper objMapper = new ObjectMapper();
            // If tests complain about "Stream closed", uncomment the next line:
            // mapper.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
            objMapper.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
            return objMapper.readValue(reader, CrawlerConfiguration.class);
        } catch (IOException excep) {
            throw new UncheckedIOException(excep);
        }
    }
}