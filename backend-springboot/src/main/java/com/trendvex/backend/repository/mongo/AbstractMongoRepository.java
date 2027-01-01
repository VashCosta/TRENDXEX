package com.trendvex.backend.repository.mongo;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shared MongoOperations-backed CRUD helper replacing JpaRepository boilerplate
 * without pulling JPA/Hibernate into the runtime.
 */
public abstract class AbstractMongoRepository<T> {

    protected final MongoOperations mongoOps;
    protected final Class<T> entityClass;

    protected AbstractMongoRepository(MongoOperations mongoOps, Class<T> entityClass) {
        this.mongoOps = mongoOps;
        this.entityClass = entityClass;
    }

    public T save(T entity) {
        return mongoOps.save(entity);
    }

    public List<T> saveAll(Iterable<T> entities) {
        List<T> saved = new ArrayList<>();
        for (T e : entities) {
            saved.add(mongoOps.save(e));
        }
        return saved;
    }

    public Optional<T> findById(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(mongoOps.findById(id, entityClass));
    }

    public boolean existsById(String id) {
        if (id == null) return false;
        return mongoOps.exists(Query.query(Criteria.where("_id").is(id)), entityClass);
    }

    public List<T> findAll() {
        return mongoOps.findAll(entityClass);
    }

    public List<T> findAll(Sort sort) {
        return mongoOps.find(new Query().with(sort), entityClass);
    }

    public void deleteById(String id) {
        if (id == null) return;
        mongoOps.remove(Query.query(Criteria.where("_id").is(id)), entityClass);
    }

    public void deleteAll() {
        mongoOps.remove(new Query(), entityClass);
    }

    public long count() {
        return mongoOps.count(new Query(), entityClass);
    }

    protected List<T> findLimited(Query query, int limit) {
        return mongoOps.find(query.limit(limit), entityClass);
    }

    protected List<T> findPaged(Query query, Pageable pageable) {
        return mongoOps.find(query.with(pageable), entityClass);
    }

    protected Optional<T> findOne(Query query) {
        return Optional.ofNullable(mongoOps.findOne(query, entityClass));
    }
}
