package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ResearchNote;
import com.trendvex.backend.repository.ResearchNoteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoResearchNoteRepository extends AbstractMongoRepository<ResearchNote> implements ResearchNoteRepository {

    public MongoResearchNoteRepository(MongoOperations mongoOps) {
        super(mongoOps, ResearchNote.class);
    }

    @Override
    public List<ResearchNote> findTop50ByOrderByRetrievedAtDesc() {
        return findLimited(new Query().with(Sort.by(Sort.Direction.DESC, "retrievedAt")), 50);
    }
}
