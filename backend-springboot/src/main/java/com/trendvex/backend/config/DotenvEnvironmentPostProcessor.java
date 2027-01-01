package com.trendvex.backend.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads key=value pairs from .env (or ../backend/.env fallback) into Spring Environment
 * so local credentials work without needing shell-exported variables.
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path[] candidates = new Path[] {
            Paths.get(".env"),
            Paths.get("backend-springboot", ".env"),
            Paths.get("..", "backend", ".env")
        };

        Map<String, Object> loaded = new HashMap<>();
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                parseEnvFile(candidate, loaded);
                break;
            }
        }

        if (!loaded.isEmpty()) {
            environment.getPropertySources().addLast(new MapPropertySource("trendvexDotenv", loaded));
        }
    }

    private void parseEnvFile(Path path, Map<String, Object> target) {
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIdx = line.indexOf('=');
                if (eqIdx <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIdx).trim();
                String val = line.substring(eqIdx + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\"") && val.length() >= 2)
                        || (val.startsWith("'") && val.endsWith("'") && val.length() >= 2)) {
                    val = val.substring(1, val.length() - 1);
                }
                target.putIfAbsent(key, val);
            }
        } catch (IOException ignored) {
            // Non-fatal if .env is unreadable
        }
    }
}
