package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ManualResearchImport;
import com.trendvex.backend.repository.ManualResearchImportRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MongoManualResearchImportRepository extends AbstractMongoRepository<ManualResearchImport>
        implements ManualResearchImportRepository {

    public MongoManualResearchImportRepository(MongoOperations mongoOps) {
        super(mongoOps, ManualResearchImport.class);
    }

    @Override
    public List<ManualResearchImport> findAllByOrderByImportedAtDesc() {
        return findAll(Sort.by(Sort.Direction.DESC, "importedAt"));
    }
}
