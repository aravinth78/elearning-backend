package com.elearning.repository;

import com.elearning.model.College;
import com.elearning.model.College.CollegeStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CollegeRepository extends MongoRepository<College, String> {
    Optional<College> findByPlaceId(String placeId);
    List<College> findByStatus(CollegeStatus status);
    List<College> findByNameContainingIgnoreCaseAndStatus(String name, CollegeStatus status);
    boolean existsByName(String name);
}
