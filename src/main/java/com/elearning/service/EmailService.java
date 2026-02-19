package com.elearning.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmailService {
    
    @Autowired
    private JavaMailSender mailSender;
    
    @Value("${spring.mail.username}")
    private String fromEmail;
    
    @Async
    public void sendCourseInvite(String toEmail, String studentName, String courseName, String enrollmentLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Course Invitation: " + courseName);
            
            String htmlContent = "<html><body>" +
                    "<h2>Hi " + studentName + ",</h2>" +
                    "<p>You have been invited to enroll in the course: <strong>" + courseName + "</strong></p>" +
                    "<p>Click the link below to enroll:</p>" +
                    "<a href='" + enrollmentLink + "' style='background-color: #4CAF50; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px;'>Enroll Now</a>" +
                    "<br><br><p>Best regards,<br>E-Learning Platform</p>" +
                    "</body></html>";
            
            helper.setText(htmlContent, true);
            mailSender.send(message);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Async
    public void sendCertificate(String toEmail, String studentName, String courseName, String certificateUrl, String verificationCode) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Certificate of Completion - " + courseName);
            
            String htmlContent = "<html><body>" +
                    "<h2>Congratulations " + studentName + "!</h2>" +
                    "<p>You have successfully completed the course: <strong>" + courseName + "</strong></p>" +
                    "<p>Your certificate is ready for download.</p>" +
                    "<p><strong>Verification Code:</strong> " + verificationCode + "</p>" +
                    "<a href='" + certificateUrl + "' style='background-color: #2196F3; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px;'>Download Certificate</a>" +
                    "<br><br><p>Best regards,<br>E-Learning Platform</p>" +
                    "</body></html>";
            
            helper.setText(htmlContent, true);
            mailSender.send(message);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Async
    public void sendPaymentReceipt(String toEmail, String studentName, String examName, double amount, String receiptUrl) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Payment Receipt - " + examName);
            
            String htmlContent = "<html><body>" +
                    "<h2>Payment Confirmation</h2>" +
                    "<p>Dear " + studentName + ",</p>" +
                    "<p>Your payment for <strong>" + examName + "</strong> has been successfully processed.</p>" +
                    "<p><strong>Amount Paid:</strong> ₹" + amount + "</p>" +
                    "<a href='" + receiptUrl + "' style='background-color: #FF9800; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px;'>View Receipt</a>" +
                    "<br><br><p>Best regards,<br>E-Learning Platform</p>" +
                    "</body></html>";
            
            helper.setText(htmlContent, true);
            mailSender.send(message);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Async
    public void sendExamNotification(String toEmail, String studentName, String examName, String examDate, String examLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Exam Reminder - " + examName);
            
            String htmlContent = "<html><body>" +
                    "<h2>Exam Reminder</h2>" +
                    "<p>Dear " + studentName + ",</p>" +
                    "<p>This is a reminder about your upcoming exam: <strong>" + examName + "</strong></p>" +
                    "<p><strong>Date:</strong> " + examDate + "</p>" +
                    "<a href='" + examLink + "' style='background-color: #9C27B0; color: white; padding: 10px 20px; text-decoration: none; border-radius: 5px;'>Access Exam</a>" +
                    "<br><br><p>Best regards,<br>E-Learning Platform</p>" +
                    "</body></html>";
            
            helper.setText(htmlContent, true);
            mailSender.send(message);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Async
    public void sendBulkEmails(List<String> emails, String subject, String content) {
        for (String email : emails) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true);
                
                helper.setFrom(fromEmail);
                helper.setTo(email);
                helper.setSubject(subject);
                helper.setText(content, true);
                
                mailSender.send(message);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
