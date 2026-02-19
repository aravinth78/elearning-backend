package com.elearning.repository;

import com.elearning.model.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends MongoRepository<Payment, String> {
    List<Payment> findByUserId(String userId);
    List<Payment> findByExamId(String examId);
    Optional<Payment> findByRazorpayOrderId(String orderId);
    List<Payment> findByStatus(Payment.PaymentStatus status);
}
