package com.elearning.config;

import com.elearning.model.User;
import com.elearning.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder {
    
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @EventListener(ApplicationReadyEvent.class)
    public void seedAdminUser() {
        // Check if admin user already exists
        long adminCount = userRepository.findByRole(User.Role.ADMIN).size();
        
        if (adminCount == 0) {
            log.info("No admin user found. Creating default admin user...");
            
            User admin = new User();
            admin.setEmail("admin@elearning.com");
            admin.setPassword(passwordEncoder.encode("admin123")); // Default password
            admin.setFullName("System Administrator");
            admin.setRole(User.Role.ADMIN);
            admin.setEnabled(true);
            
            userRepository.save(admin);
            
            log.info("✅ Default admin user created successfully!");
            log.info("📧 Email: admin@elearning.com");
            log.info("🔑 Password: admin123");
            log.info("⚠️  Please change the password after first login!");
        } else {
            log.info("Admin user(s) already exist. Skipping admin creation.");
        }
    }
}
