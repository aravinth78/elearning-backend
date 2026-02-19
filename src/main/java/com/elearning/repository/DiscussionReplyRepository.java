package com.elearning.repository;

import com.elearning.model.DiscussionReply;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiscussionReplyRepository extends MongoRepository<DiscussionReply, String> {
    List<DiscussionReply> findByDiscussionId(String discussionId);
    long countByUserId(String userId);
}
