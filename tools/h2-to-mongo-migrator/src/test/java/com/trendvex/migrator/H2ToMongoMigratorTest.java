package com.trendvex.migrator;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class H2ToMongoMigratorTest {

    @Test
    void testEnforceReadOnlyH2UrlAppendsReadOnlyFlags() {
        String url = "jdbc:h2:file:/var/backup/trendvex";
        String ro = H2ToMongoMigrator.enforceReadOnlyH2Url(url);
        assertTrue(ro.contains("ACCESS_MODE_DATA=r"));
        assertTrue(ro.contains("IFEXISTS=TRUE"));
    }

    @Test
    void testProductionTargetRejectedWithoutExplicitOverride() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                H2ToMongoMigrator.main(new String[]{
                        "--h2-url=jdbc:h2:file:/tmp/nonexistent",
                        "--mongo-uri=mongodb://localhost:27017",
                        "--target-db=trendvex"
                }));
        assertTrue(ex.getMessage().contains("trendvex_migration_staging"));
    }

    @Test
    void testAll23MappingsAreDefinedAndMapped() {
        assertEquals(23, H2ToMongoMigrator.TABLE_MAPPINGS.size());
    }

    @Test
    void testMigrateInMemoryH2TablesPreservesIdsPayloadsAndIdempotency() throws Exception {
        Map<String, Map<Object, Document>> store = new ConcurrentHashMap<>();
        MongoDatabase fakeDb = createInMemoryMongoDatabase(store);

        try (Connection conn = DriverManager.getConnection("jdbc:h2:mem:migtest;DB_CLOSE_DELAY=-1", "sa", "");
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE app_users (id VARCHAR(64) PRIMARY KEY, email VARCHAR(255), full_name VARCHAR(255), email_verified BOOLEAN)");
            st.execute("INSERT INTO app_users VALUES ('u-1', 'Alice@Example.com', 'Alice', TRUE)");

            st.execute("CREATE TABLE auth_otp_tokens (id VARCHAR(64) PRIMARY KEY, email VARCHAR(255), purpose VARCHAR(32), otp_hash VARCHAR(128))");
            st.execute("INSERT INTO auth_otp_tokens VALUES ('otp-1', 'Alice@Example.com', 'SIGNUP_VERIFY', 'hash1')");
            st.execute("INSERT INTO auth_otp_tokens VALUES ('otp-2', 'Alice@Example.com', 'PASSWORD_RESET', 'hash2')");

            st.execute("CREATE TABLE analyses (id VARCHAR(64) PRIMARY KEY, owner_user_id VARCHAR(64), platform VARCHAR(32), sentiment_json CLOB, raw_data_json CLOB)");
            st.execute("INSERT INTO analyses VALUES ('an-1', 'u-1', 'youtube', '{\"score\":80}', '{\"views\":500}')");

            Map<String, Object> firstRun = H2ToMongoMigrator.migrate(
                    conn, fakeDb, H2ToMongoMigrator.ConflictPolicy.SKIP_EXISTING, H2ToMongoMigrator.DEFAULT_STAGING_DB);
            assertEquals(4L, firstRun.get("total_source_records"));
            assertEquals(4L, firstRun.get("total_migrated"));
            assertEquals(0L, firstRun.get("total_skipped"));
            assertEquals(0L, firstRun.get("total_failed"));

            Document userDoc = store.get("users").get("u-1");
            assertNotNull(userDoc);
            assertEquals("alice@example.com", userDoc.getString("normalizedEmail"));
            assertNotNull(store.get("auth_otps").get("otp-1"));
            assertNotNull(store.get("password_resets").get("otp-2"));
            Document analysisDoc = store.get("analyses").get("an-1");
            assertEquals("{\"score\":80}", analysisDoc.getString("sentimentJson"));
            assertEquals("{\"views\":500}", analysisDoc.getString("rawDataJson"));

            // Re-run with SKIP_EXISTING should skip all 4 cleanly
            Map<String, Object> secondRun = H2ToMongoMigrator.migrate(
                    conn, fakeDb, H2ToMongoMigrator.ConflictPolicy.SKIP_EXISTING, H2ToMongoMigrator.DEFAULT_STAGING_DB);
            assertEquals(0L, secondRun.get("total_migrated"));
            assertEquals(4L, secondRun.get("total_skipped"));
        }
    }

    @SuppressWarnings("unchecked")
    private MongoDatabase createInMemoryMongoDatabase(Map<String, Map<Object, Document>> store) {
        return (MongoDatabase) Proxy.newProxyInstance(
                MongoDatabase.class.getClassLoader(),
                new Class<?>[]{MongoDatabase.class},
                (proxy, method, args) -> {
                    if ("getCollection".equals(method.getName()) && args != null && args.length == 1) {
                        String colName = (String) args[0];
                        Map<Object, Document> colMap = store.computeIfAbsent(colName, k -> new HashMap<>());
                        return Proxy.newProxyInstance(
                                MongoCollection.class.getClassLoader(),
                                new Class<?>[]{MongoCollection.class},
                                (cp, cm, ca) -> switch (cm.getName()) {
                                    case "countDocuments" -> {
                                        if (ca == null || ca.length == 0) yield (long) colMap.size();
                                        Bson filter = (Bson) ca[0];
                                        org.bson.BsonDocument fDoc = filter.toBsonDocument(
                                                Document.class,
                                                com.mongodb.MongoClientSettings.getDefaultCodecRegistry());
                                        Object id = fDoc.containsKey("_id") && fDoc.get("_id").isString()
                                                ? fDoc.getString("_id").getValue()
                                                : null;
                                        yield colMap.containsKey(id) ? 1L : 0L;
                                    }
                                    case "insertOne" -> {
                                        Document d = (Document) ca[0];
                                        colMap.put(d.get("_id"), d);
                                        yield null;
                                    }
                                    case "replaceOne" -> {
                                        Document d = (Document) ca[1];
                                        colMap.put(d.get("_id"), d);
                                        yield null;
                                    }
                                    default -> null;
                                });
                    }
                    return null;
                });
    }
}
