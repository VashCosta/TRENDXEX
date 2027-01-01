package com.trendvex.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

/**
 * Lightweight temporary document used solely to verify MongoDB Atlas read/write connectivity.
 */
@Document(collection = "mongo_health_checks")
public class MongoHealthDocument {

    @Id
    private String id;

    private String probe;

    @Field("created_at")
    private Instant createdAt;

    public MongoHealthDocument() {}

    public MongoHealthDocument(String id, String probe, Instant createdAt) {
        this.id = id;
        this.probe = probe;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProbe() { return probe; }
    public void setProbe(String probe) { this.probe = probe; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
