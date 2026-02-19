package com.elearning.repository;

import com.elearning.model.Badge;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BadgeRepository extends MongoRepository<Badge, String> {
    List<Badge> findByUserId(String userId);
    List<Badge> findByType(Badge.BadgeType type);
    boolean existsByUserIdAndType(String userId, Badge.BadgeType type);
}
