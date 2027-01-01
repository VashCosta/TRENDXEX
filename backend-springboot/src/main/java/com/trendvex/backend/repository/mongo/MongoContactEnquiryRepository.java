package com.trendvex.backend.repository.mongo;

import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Repository;

@Repository
public class MongoContactEnquiryRepository extends AbstractMongoRepository<ContactEnquiry> implements ContactEnquiryRepository {
    public MongoContactEnquiryRepository(MongoOperations mongoOps) {
        super(mongoOps, ContactEnquiry.class);
    }
}
