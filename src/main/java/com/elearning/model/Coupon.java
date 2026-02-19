package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "coupons")
public class Coupon {
    @Id
    private String id;
    
    private String code;
    
    private double discountPercentage;
    
    private double maxDiscountAmount;
    
    private LocalDateTime validFrom;
    
    private LocalDateTime validUntil;
    
    private int usageLimit;
    
    private int usedCount = 0;
    
    private boolean isActive = true;
    
    private String applicableExamId;
}
