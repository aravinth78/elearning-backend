package com.elearning.service;

import com.elearning.model.Coupon;
import com.elearning.model.Exam;
import com.elearning.model.Payment;
import com.elearning.model.User;
import com.elearning.repository.CouponRepository;
import com.elearning.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentService {
    
    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private CouponRepository couponRepository;
    
    @Autowired
    private ExamService examService;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private EmailService emailService;
    
    @Value("${razorpay.key.id}")
    private String razorpayKeyId;
    
    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;
    
    public Payment createPaymentOrder(String userId, String examId, String couponCode) throws RazorpayException {
        Exam exam = examService.getExamById(examId);
        User user = userService.getUserById(userId);
        
        double originalAmount = exam.getFee();
        double finalAmount = originalAmount;
        double discount = 0;
        
        if (couponCode != null && !couponCode.isEmpty()) {
            Coupon coupon = couponRepository.findByCode(couponCode)
                    .orElseThrow(() -> new RuntimeException("Invalid coupon code"));
            
            if (!coupon.isActive() || coupon.getUsedCount() >= coupon.getUsageLimit()) {
                throw new RuntimeException("Coupon is not valid");
            }
            
            if (coupon.getValidUntil().isBefore(LocalDateTime.now())) {
                throw new RuntimeException("Coupon has expired");
            }
            
            discount = (originalAmount * coupon.getDiscountPercentage()) / 100;
            if (coupon.getMaxDiscountAmount() > 0 && discount > coupon.getMaxDiscountAmount()) {
                discount = coupon.getMaxDiscountAmount();
            }
            
            finalAmount = originalAmount - discount;
            
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            couponRepository.save(coupon);
        }
        
        RazorpayClient razorpay = new RazorpayClient(razorpayKeyId, razorpayKeySecret);
        
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", (int)(finalAmount * 100));
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "exam_" + examId + "_" + System.currentTimeMillis());
        
        Order order = razorpay.orders.create(orderRequest);
        
        Payment payment = new Payment();
        payment.setUserId(userId);
        payment.setExamId(examId);
        payment.setOriginalAmount(originalAmount);
        payment.setDiscount(discount);
        payment.setAmount(finalAmount);
        payment.setCouponCode(couponCode);
        payment.setStatus(Payment.PaymentStatus.PENDING);
        payment.setRazorpayOrderId(order.get("id"));
        payment.setCreatedAt(LocalDateTime.now());
        
        return paymentRepository.save(payment);
    }
    
    public Payment verifyPayment(String orderId, String paymentId, String signature) {
        Payment payment = paymentRepository.findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
        
        payment.setRazorpayPaymentId(paymentId);
        payment.setRazorpaySignature(signature);
        payment.setStatus(Payment.PaymentStatus.COMPLETED);
        payment.setCompletedAt(LocalDateTime.now());
        
        Payment savedPayment = paymentRepository.save(payment);
        
        User user = userService.getUserById(payment.getUserId());
        Exam exam = examService.getExamById(payment.getExamId());
        
        String receiptUrl = "receipt_" + payment.getId() + ".pdf";
        payment.setReceiptUrl(receiptUrl);
        paymentRepository.save(payment);
        
        emailService.sendPaymentReceipt(user.getEmail(), user.getFullName(), exam.getTitle(), 
                payment.getAmount(), receiptUrl);
        
        return savedPayment;
    }
    
    public List<Payment> getUserPayments(String userId) {
        return paymentRepository.findByUserId(userId);
    }
    
    public List<Payment> getExamPayments(String examId) {
        return paymentRepository.findByExamId(examId);
    }
}
