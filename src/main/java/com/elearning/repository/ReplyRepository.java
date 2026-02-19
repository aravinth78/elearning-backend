package com.elearning.repository;

import com.elearning.model.Reply;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReplyRepository extends MongoRepository<Reply, String> {
    List<Reply> findByDiscussionId(String discussionId);
    List<Reply> findByUserId(String userId);
    List<Reply> findByDiscussionIdOrderByCreatedAtAsc(String discussionId);
}
