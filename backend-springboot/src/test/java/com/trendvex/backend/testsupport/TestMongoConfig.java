package com.trendvex.backend.testsupport;

import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Provides a thread-safe, hermetic in-memory MongoOperations bean for @Profile("test")
 * when no external MongoDB instance is running.
 */
@Configuration
@Profile("test")
public class TestMongoConfig {

    @Bean
    public MongoOperations mongoOperations() {
        InMemoryStore store = new InMemoryStore();
        return (MongoOperations) Proxy.newProxyInstance(
                MongoOperations.class.getClassLoader(),
                new Class<?>[]{MongoOperations.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    return switch (name) {
                        case "getCollectionName" -> store.getCollectionName((Class<?>) args[0]);
                        case "save" -> args.length == 1
                                ? store.save(args[0])
                                : store.save(args[0], (String) args[1]);
                        case "insert" -> args.length == 1
                                ? store.insert(args[0])
                                : store.insert(args[0], (String) args[1]);
                        case "findById" -> args.length == 2
                                ? store.findById(args[0], (Class<?>) args[1])
                                : store.findById(args[0], (Class<?>) args[1], (String) args[2]);
                        case "exists" -> args.length == 2
                                ? store.exists((Query) args[0], (Class<?>) args[1])
                                : store.exists((Query) args[0], (Class<?>) args[1], (String) args[2]);
                        case "findAll" -> args.length == 1
                                ? store.findAll((Class<?>) args[0])
                                : store.findAll((Class<?>) args[0], (String) args[1]);
                        case "findOne" -> args.length == 2
                                ? store.findOne((Query) args[0], (Class<?>) args[1])
                                : store.findOne((Query) args[0], (Class<?>) args[1], (String) args[2]);
                        case "find" -> args.length == 2
                                ? store.find((Query) args[0], (Class<?>) args[1])
                                : store.find((Query) args[0], (Class<?>) args[1], (String) args[2]);
                        case "count" -> {
                            if (args.length == 2 && args[1] instanceof Class<?> c) {
                                yield store.count((Query) args[0], c);
                            } else if (args.length == 2 && args[1] instanceof String s) {
                                yield store.count((Query) args[0], Object.class, s);
                            } else {
                                yield store.count((Query) args[0], (Class<?>) args[1], (String) args[2]);
                            }
                        }
                        case "remove" -> {
                            if (args.length == 1) {
                                yield store.removeObject(args[0]);
                            } else if (args.length == 2 && args[1] instanceof Class<?> c) {
                                yield store.remove((Query) args[0], c);
                            } else if (args.length == 2 && args[1] instanceof String s) {
                                yield store.remove((Query) args[0], Object.class, s);
                            } else {
                                yield store.remove((Query) args[0], (Class<?>) args[1], (String) args[2]);
                            }
                        }
                        case "updateFirst" -> store.update(
                                (Query) args[0], (UpdateDefinition) args[1], (Class<?>) args[2], false);
                        case "updateMulti" -> store.update(
                                (Query) args[0], (UpdateDefinition) args[1], (Class<?>) args[2], true);
                        case "findAndModify" -> args.length == 4
                                ? store.findAndModify((Query) args[0], (UpdateDefinition) args[1],
                                (FindAndModifyOptions) args[2], (Class<?>) args[3])
                                : store.findAndModify((Query) args[0], (UpdateDefinition) args[1],
                                (FindAndModifyOptions) args[2], (Class<?>) args[3], (String) args[4]);
                        case "toString" -> "InMemoryMongoOperationsProxy";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException("Unsupported MongoOperations method in test proxy: " + name);
                    };
                }
        );
    }

    static final class InMemoryStore {
        private final Map<String, Map<String, Object>> collections = new ConcurrentHashMap<>();
        private final Map<String, Object> collectionLocks = new ConcurrentHashMap<>();

        private Object lockFor(String col) {
            return collectionLocks.computeIfAbsent(col, k -> new Object());
        }

        private Map<String, Object> storeFor(String col) {
            return collections.computeIfAbsent(col, k -> new ConcurrentHashMap<>());
        }

        String getCollectionName(Class<?> entityClass) {
            org.springframework.data.mongodb.core.mapping.Document doc =
                    entityClass.getAnnotation(org.springframework.data.mongodb.core.mapping.Document.class);
            if (doc != null) {
                if (!doc.collection().isBlank()) return doc.collection();
                if (!doc.value().isBlank()) return doc.value();
            }
            return entityClass.getSimpleName().toLowerCase();
        }

        <T> T save(T objectToSave) {
            return save(objectToSave, getCollectionName(objectToSave.getClass()));
        }

        <T> T save(T objectToSave, String collectionName) {
            synchronized (lockFor(collectionName)) {
                String id = ensureId(objectToSave);
                checkUniqueConstraints(collectionName, objectToSave, id);
                storeFor(collectionName).put(id, objectToSave);
                return objectToSave;
            }
        }

        <T> T insert(T objectToSave) {
            return insert(objectToSave, getCollectionName(objectToSave.getClass()));
        }

        <T> T insert(T objectToSave, String collectionName) {
            synchronized (lockFor(collectionName)) {
                String id = ensureId(objectToSave);
                Map<String, Object> store = storeFor(collectionName);
                if (store.containsKey(id)) {
                    throw new DuplicateKeyException("Duplicate _id in " + collectionName + ": " + id);
                }
                checkUniqueConstraints(collectionName, objectToSave, id);
                store.put(id, objectToSave);
                return objectToSave;
            }
        }

        <T> T findById(Object id, Class<T> entityClass) {
            return findById(id, entityClass, getCollectionName(entityClass));
        }

        @SuppressWarnings("unchecked")
        <T> T findById(Object id, Class<T> entityClass, String collectionName) {
            if (id == null) return null;
            Object found = storeFor(collectionName).get(String.valueOf(id));
            return entityClass.isInstance(found) ? (T) found : null;
        }

        boolean exists(Query query, Class<?> entityClass) {
            return exists(query, entityClass, getCollectionName(entityClass));
        }

        boolean exists(Query query, Class<?> entityClass, String collectionName) {
            return !find(query, entityClass, collectionName).isEmpty();
        }

        <T> List<T> findAll(Class<T> entityClass) {
            return findAll(entityClass, getCollectionName(entityClass));
        }

        @SuppressWarnings("unchecked")
        <T> List<T> findAll(Class<T> entityClass, String collectionName) {
            synchronized (lockFor(collectionName)) {
                List<T> out = new ArrayList<>();
                for (Object v : storeFor(collectionName).values()) {
                    if (entityClass.isInstance(v)) out.add((T) v);
                }
                return out;
            }
        }

        <T> T findOne(Query query, Class<T> entityClass) {
            return findOne(query, entityClass, getCollectionName(entityClass));
        }

        <T> T findOne(Query query, Class<T> entityClass, String collectionName) {
            List<T> list = find(query, entityClass, collectionName);
            return list.isEmpty() ? null : list.get(0);
        }

        <T> List<T> find(Query query, Class<T> entityClass) {
            return find(query, entityClass, getCollectionName(entityClass));
        }

        @SuppressWarnings("unchecked")
        <T> List<T> find(Query query, Class<T> entityClass, String collectionName) {
            synchronized (lockFor(collectionName)) {
                Document criteriaDoc = query != null ? query.getQueryObject() : new Document();
                List<T> matched = new ArrayList<>();
                for (Object v : storeFor(collectionName).values()) {
                    if (entityClass.isInstance(v) && matches(v, criteriaDoc)) {
                        matched.add((T) v);
                    }
                }
                if (query != null && query.getSortObject() != null && !query.getSortObject().isEmpty()) {
                    matched.sort(buildComparator(query.getSortObject()));
                }
                long skip = query != null ? Math.max(0, query.getSkip()) : 0;
                int limit = query != null && query.getLimit() > 0 ? query.getLimit() : Integer.MAX_VALUE;
                int from = (int) Math.min(skip, matched.size());
                int to = (int) Math.min((long) from + limit, matched.size());
                return new ArrayList<>(matched.subList(from, to));
            }
        }

        long count(Query query, Class<?> entityClass) {
            return count(query, entityClass, getCollectionName(entityClass));
        }

        long count(Query query, Class<?> entityClass, String collectionName) {
            synchronized (lockFor(collectionName)) {
                Document criteriaDoc = query != null ? query.getQueryObject() : new Document();
                long c = 0;
                for (Object v : storeFor(collectionName).values()) {
                    if ((entityClass == Object.class || entityClass.isInstance(v)) && matches(v, criteriaDoc)) {
                        c++;
                    }
                }
                return c;
            }
        }

        DeleteResult remove(Query query, Class<?> entityClass) {
            return remove(query, entityClass, getCollectionName(entityClass));
        }

        DeleteResult remove(Query query, Class<?> entityClass, String collectionName) {
            synchronized (lockFor(collectionName)) {
                Document criteriaDoc = query != null ? query.getQueryObject() : new Document();
                Map<String, Object> store = storeFor(collectionName);
                List<String> keysToRemove = new ArrayList<>();
                for (Map.Entry<String, Object> e : store.entrySet()) {
                    if ((entityClass == Object.class || entityClass.isInstance(e.getValue()))
                            && matches(e.getValue(), criteriaDoc)) {
                        keysToRemove.add(e.getKey());
                    }
                }
                keysToRemove.forEach(store::remove);
                return DeleteResult.acknowledged(keysToRemove.size());
            }
        }

        DeleteResult removeObject(Object object) {
            String col = getCollectionName(object.getClass());
            synchronized (lockFor(col)) {
                Object idVal = readFieldValue(object, "_id");
                if (idVal == null) return DeleteResult.acknowledged(0);
                Object removed = storeFor(col).remove(String.valueOf(idVal));
                return DeleteResult.acknowledged(removed != null ? 1 : 0);
            }
        }

        UpdateResult update(Query query, UpdateDefinition update, Class<?> entityClass, boolean multi) {
            String col = getCollectionName(entityClass);
            synchronized (lockFor(col)) {
                Document criteriaDoc = query != null ? query.getQueryObject() : new Document();
                long modified = 0;
                for (Object v : storeFor(col).values()) {
                    if (entityClass.isInstance(v) && matches(v, criteriaDoc)) {
                        applyUpdate(v, update.getUpdateObject());
                        modified++;
                        if (!multi) break;
                    }
                }
                return UpdateResult.acknowledged(modified, modified, null);
            }
        }

        <T> T findAndModify(Query query, UpdateDefinition update, FindAndModifyOptions options, Class<T> entityClass) {
            return findAndModify(query, update, options, entityClass, getCollectionName(entityClass));
        }

        <T> T findAndModify(
                Query query,
                UpdateDefinition update,
                FindAndModifyOptions options,
                Class<T> entityClass,
                String collectionName
        ) {
            synchronized (lockFor(collectionName)) {
                List<T> matched = find(query, entityClass, collectionName);
                if (matched.isEmpty()) return null;
                T target = matched.get(0);
                applyUpdate(target, update.getUpdateObject());
                return target;
            }
        }

        private void checkUniqueConstraints(String collectionName, Object obj, String currentId) {
            if ("users".equals(collectionName)) {
                Object norm = readFieldValue(obj, "normalizedEmail");
                Object sub = readFieldValue(obj, "googleSub");
                for (Map.Entry<String, Object> e : storeFor(collectionName).entrySet()) {
                    if (e.getKey().equals(currentId)) continue;
                    if (norm != null && norm.equals(readFieldValue(e.getValue(), "normalizedEmail"))) {
                        throw new DuplicateKeyException("Duplicate normalizedEmail in users");
                    }
                    if (sub != null && sub.equals(readFieldValue(e.getValue(), "googleSub"))) {
                        throw new DuplicateKeyException("Duplicate googleSub in users");
                    }
                }
            } else if ("email_outbox".equals(collectionName)) {
                Object key = readFieldValue(obj, "idempotencyKey");
                for (Map.Entry<String, Object> e : storeFor(collectionName).entrySet()) {
                    if (e.getKey().equals(currentId)) continue;
                    if (key != null && key.equals(readFieldValue(e.getValue(), "idempotencyKey"))) {
                        throw new DuplicateKeyException("Duplicate idempotencyKey in email_outbox");
                    }
                }
            }
        }

        private String ensureId(Object obj) {
            Object idVal = readFieldValue(obj, "_id");
            if (idVal == null || String.valueOf(idVal).isBlank()) {
                String generated = UUID.randomUUID().toString();
                writeFieldValue(obj, "_id", generated);
                return generated;
            }
            return String.valueOf(idVal);
        }

        private boolean matches(Object obj, Document criteria) {
            if (criteria == null || criteria.isEmpty()) return true;
            for (Map.Entry<String, Object> entry : criteria.entrySet()) {
                String key = entry.getKey();
                Object expected = entry.getValue();
                if ("$and".equals(key) && expected instanceof List<?> andList) {
                    for (Object sub : andList) {
                        if (sub instanceof Document d && !matches(obj, d)) return false;
                    }
                    continue;
                }
                Object actual = readFieldValue(obj, key);
                if (!matchesCondition(actual, expected)) {
                    return false;
                }
            }
            return true;
        }

        private boolean matchesCondition(Object actual, Object expected) {
            if (expected instanceof Pattern p) {
                return actual != null && p.matcher(String.valueOf(actual)).find();
            }
            if (expected instanceof Document opDoc) {
                for (Map.Entry<String, Object> op : opDoc.entrySet()) {
                    String k = op.getKey();
                    Object v = op.getValue();
                    switch (k) {
                        case "$in" -> {
                            if (!(v instanceof Collection<?> col) || !col.contains(actual)) return false;
                        }
                        case "$ne" -> {
                            if (Objects.equals(actual, v)) return false;
                        }
                        case "$gt" -> {
                            if (compareValues(actual, v) <= 0) return false;
                        }
                        case "$gte" -> {
                            if (compareValues(actual, v) < 0) return false;
                        }
                        case "$lt" -> {
                            if (compareValues(actual, v) >= 0) return false;
                        }
                        case "$lte" -> {
                            if (compareValues(actual, v) > 0) return false;
                        }
                        case "$regularExpression" -> {
                            if (v instanceof org.bson.BsonRegularExpression bre) {
                                int flags = bre.getOptions().contains("i") ? Pattern.CASE_INSENSITIVE : 0;
                                if (actual == null || !Pattern.compile(bre.getPattern(), flags).matcher(String.valueOf(actual)).find()) {
                                    return false;
                                }
                            }
                        }
                        default -> {
                            if (!Objects.equals(actual, v)) return false;
                        }
                    }
                }
                return true;
            }
            return Objects.equals(actual, expected);
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private int compareValues(Object a, Object b) {
            if (a == null && b == null) return 0;
            if (a == null) return -1;
            if (b == null) return 1;
            if (a instanceof Comparable c && a.getClass().isAssignableFrom(b.getClass())) {
                return c.compareTo(b);
            }
            if (a instanceof Instant ia && b instanceof Instant ib) {
                return ia.compareTo(ib);
            }
            return String.valueOf(a).compareTo(String.valueOf(b));
        }

        private Comparator<Object> buildComparator(Document sortDoc) {
            return (o1, o2) -> {
                for (Map.Entry<String, Object> e : sortDoc.entrySet()) {
                    int dir = e.getValue() instanceof Number n && n.intValue() < 0 ? -1 : 1;
                    int cmp = compareValues(readFieldValue(o1, e.getKey()), readFieldValue(o2, e.getKey()));
                    if (cmp != 0) return cmp * dir;
                }
                return 0;
            };
        }

        private void applyUpdate(Object target, Document updateDoc) {
            if (updateDoc == null) return;
            if (updateDoc.get("$set") instanceof Document setDoc) {
                for (Map.Entry<String, Object> e : setDoc.entrySet()) {
                    writeFieldValue(target, e.getKey(), e.getValue());
                }
            }
            if (updateDoc.get("$inc") instanceof Document incDoc) {
                for (Map.Entry<String, Object> e : incDoc.entrySet()) {
                    Object cur = readFieldValue(target, e.getKey());
                    int delta = e.getValue() instanceof Number n ? n.intValue() : 1;
                    int next = (cur instanceof Number cn ? cn.intValue() : 0) + delta;
                    writeFieldValue(target, e.getKey(), next);
                }
            }
        }

        private java.lang.reflect.Field locateField(Class<?> cls, String mongoName) {
            for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if ("_id".equals(mongoName) && f.isAnnotationPresent(Id.class)) return f;
                    Field fa = f.getAnnotation(Field.class);
                    if (fa != null && mongoName.equals(fa.value())) return f;
                    if (f.getName().equals(mongoName)) return f;
                }
            }
            return null;
        }

        private Object readFieldValue(Object obj, String mongoName) {
            try {
                java.lang.reflect.Field f = locateField(obj.getClass(), mongoName);
                if (f == null) return null;
                f.setAccessible(true);
                return f.get(obj);
            } catch (Exception e) {
                return null;
            }
        }

        private void writeFieldValue(Object obj, String mongoName, Object val) {
            try {
                java.lang.reflect.Field f = locateField(obj.getClass(), mongoName);
                if (f == null) return;
                f.setAccessible(true);
                f.set(obj, val);
            } catch (Exception ignored) {
            }
        }
    }
}
