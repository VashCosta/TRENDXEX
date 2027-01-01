package com.trendvex.backend;

import com.trendvex.backend.config.TrendvexProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Render Secret File loading (/etc/secrets/application-secrets.properties):
 * - Application starts cleanly when the optional secret file is absent.
 * - Imported properties bind to TrendvexProperties and Spring Environment.
 * - Secret values are never printed in application logs and no external calls occur.
 * - Existing security defaults remain intact.
 */
@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class RenderSecretFileConfigTest {

    @Autowired
    private Environment environment;

    @Autowired
    private TrendvexProperties properties;

    @Configuration
    @EnableConfigurationProperties(TrendvexProperties.class)
    static class SecretBindingOnlyConfig {
    }

    @Test
    void backendStartsWithoutOptionalSecretFileAndPreservesSecurityDefaults() {
        assertEquals(
                "optional:file:/etc/secrets/application-secrets.properties",
                environment.getProperty("spring.config.import")
        );
        assertEquals("PUBLIC_METADATA_ONLY", properties.getXRetrievalMode());
        assertFalse(properties.isXApiAllowBillableReads());
        assertEquals(0.0, properties.getXApiMonthlyBudgetUsd());
        assertFalse(properties.isGrokEnabled());
        assertFalse(properties.isGrokAllowBillableApi());
    }

    @Test
    void importedSecretFileBindsAllExpectedPropertiesWithoutLoggingSecrets(
            @TempDir Path tempDir,
            CapturedOutput output
    ) throws Exception {
        String geminiMarker = "test-gemini-marker-9981";
        String youtubeMarker = "test-youtube-marker-9982";
        String xBearerMarker = "test-xbearer-marker-9983";
        String mongoUriMarker = "mongodb://test-user:test-pass-9984@127.0.0.1:27017/trendvex_secret";
        String mongoDbMarker = "trendvex_secret";
        String appsScriptUrlMarker = "https://script.example.invalid/macros/s/test-9985/exec";
        String appsScriptSecretMarker = "test-relay-secret-9986";

        Path secretFile = tempDir.resolve("application-secrets.properties");
        Files.writeString(secretFile, String.join("\n",
                "trendvex.gemini-api-key=" + geminiMarker,
                "trendvex.youtube-api-key=" + youtubeMarker,
                "trendvex.x-bearer-token=" + xBearerMarker,
                "spring.data.mongodb.uri=" + mongoUriMarker,
                "spring.data.mongodb.database=" + mongoDbMarker,
                "trendvex.google-apps-script-mail-url=" + appsScriptUrlMarker,
                "trendvex.google-apps-script-relay-secret=" + appsScriptSecretMarker
        ), StandardCharsets.UTF_8);

        String importSpec = "optional:file:" + secretFile.toAbsolutePath().toString().replace("\\", "/");
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(SecretBindingOnlyConfig.class)
                .web(WebApplicationType.NONE)
                .properties(
                        "spring.config.import=" + importSpec,
                        "spring.main.banner-mode=off"
                )
                .run()) {
            TrendvexProperties bound = ctx.getBean(TrendvexProperties.class);
            Environment env = ctx.getEnvironment();

            assertEquals(geminiMarker, bound.getGeminiApiKey());
            assertEquals(youtubeMarker, bound.getYoutubeApiKey());
            assertEquals(xBearerMarker, bound.getXBearerToken());
            assertEquals(appsScriptUrlMarker, bound.getGoogleAppsScriptMailUrl());
            assertEquals(appsScriptSecretMarker, bound.getGoogleAppsScriptRelaySecret());
            assertEquals(mongoUriMarker, env.getProperty("spring.data.mongodb.uri"));
            assertEquals(mongoDbMarker, env.getProperty("spring.data.mongodb.database"));
        }

        // Also verify UPPER_SNAKE_CASE secret keys resolve through application.properties placeholders
        Path envStyleSecretFile = tempDir.resolve("application-secrets-envstyle.properties");
        Files.writeString(envStyleSecretFile, String.join("\n",
                "GEMINI_API_KEY=" + geminiMarker,
                "YOUTUBE_API_KEY=" + youtubeMarker,
                "X_BEARER_TOKEN=" + xBearerMarker,
                "SPRING_DATA_MONGODB_URI=" + mongoUriMarker,
                "SPRING_DATA_MONGODB_DATABASE=" + mongoDbMarker,
                "GOOGLE_APPS_SCRIPT_MAIL_URL=" + appsScriptUrlMarker,
                "GOOGLE_APPS_SCRIPT_RELAY_SECRET=" + appsScriptSecretMarker
        ), StandardCharsets.UTF_8);

        String envImportSpec = "optional:file:" + envStyleSecretFile.toAbsolutePath().toString().replace("\\", "/");
        StandardEnvironment cleanEnv = new StandardEnvironment() {
            @Override
            protected void customizePropertySources(MutablePropertySources propertySources) {
                // Omit host OS environment variables so placeholder resolution is tested hermetically
                propertySources.addLast(new MapPropertySource(
                        SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME, getSystemProperties()));
            }
        };
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(SecretBindingOnlyConfig.class)
                .environment(cleanEnv)
                .web(WebApplicationType.NONE)
                .properties(
                        "spring.config.import=" + envImportSpec,
                        "spring.main.banner-mode=off"
                )
                .run()) {
            TrendvexProperties bound = ctx.getBean(TrendvexProperties.class);
            Environment env = ctx.getEnvironment();

            assertEquals(geminiMarker, bound.getGeminiApiKey());
            assertEquals(youtubeMarker, bound.getYoutubeApiKey());
            assertEquals(xBearerMarker, bound.getXBearerToken());
            assertEquals(appsScriptUrlMarker, bound.getGoogleAppsScriptMailUrl());
            assertEquals(appsScriptSecretMarker, bound.getGoogleAppsScriptRelaySecret());
            assertEquals(mongoUriMarker, env.getProperty("spring.data.mongodb.uri"));
            assertEquals(mongoDbMarker, env.getProperty("spring.data.mongodb.database"));
        }

        String logs = output.getAll();
        for (String secret : List.of(
                geminiMarker,
                youtubeMarker,
                xBearerMarker,
                mongoUriMarker,
                appsScriptUrlMarker,
                appsScriptSecretMarker
        )) {
            assertFalse(logs.contains(secret), "Secret value leaked into logs: " + secret);
        }
    }
}
