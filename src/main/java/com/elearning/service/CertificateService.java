package com.elearning.service;

import com.elearning.model.Certificate;
import com.elearning.model.Course;
import com.elearning.model.Notification;
import com.elearning.model.User;
import com.elearning.repository.CertificateRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CertificateService {
    
    @Autowired
    private CertificateRepository certificateRepository;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private CourseService courseService;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private GroqService groqService;
    
    @Autowired
    private NotificationService notificationService;
    
    @Value("${app.backend.url}")
    private String backendUrl;
    
    private static final String CERTIFICATE_DIR = "certificates/";
    private static final String LOGO_PATH = "src/main/resources/templates/logo.png";
    
    // Colors for the certificate
    private static final Color GOLD_COLOR = new DeviceRgb(184, 134, 11); // Dark Gold
    private static final Color DARK_BLUE = new DeviceRgb(13, 59, 102);   // #0d3b66
    private static final Color LIGHT_GOLD = new DeviceRgb(218, 165, 32); // Golden
    private static final Color CREAM_BG = new DeviceRgb(255, 253, 248);  // Cream background
    private static final Color BORDER_GOLD = new DeviceRgb(205, 173, 0); // Border gold
    
    public Certificate generateCertificate(String userId, String courseId) {
        User user = userService.getUserById(userId);
        Course course = courseService.getCourseById(courseId);
        
        String verificationCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String fileName = "certificate_" + userId + "_" + courseId + "_" + System.currentTimeMillis() + ".pdf";
        String filePath = CERTIFICATE_DIR + fileName;
        
        try {
            new File(CERTIFICATE_DIR).mkdirs();
            
            // Generate skills summary using AI
            String skillsCovered = generateSkillsSummary(course);
            
            // Generate beautiful certificate
            generateBeautifulCertificate(filePath, user.getFullName(), course.getTitle(), 
                    skillsCovered, verificationCode, course.getCreatorName());
            
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error generating certificate: " + e.getMessage());
        }
        
        Certificate certificate = new Certificate();
        certificate.setUserId(userId);
        certificate.setUserName(user.getFullName());
        certificate.setCourseId(courseId);
        certificate.setCourseName(course.getTitle());
        certificate.setCertificateUrl(backendUrl + "/api/certificates/download/" + fileName);
        certificate.setVerificationCode(verificationCode);
        certificate.setIssuedAt(LocalDateTime.now());
        certificate.setIssuedBy(course.getCreatorName());
        
        Certificate savedCertificate = certificateRepository.save(certificate);
        
        // Send notification about certificate availability
        notificationService.createNotification(
            userId,
            Notification.NotificationType.CERTIFICATE_AVAILABLE,
            "🎓 Certificate Ready!",
            "Congratulations! Your certificate for completing '" + course.getTitle() + "' is now available. Download it from your profile.",
            savedCertificate.getId(),
            "CERTIFICATE"
        );
        
        emailService.sendCertificate(user.getEmail(), user.getFullName(), course.getTitle(), 
                certificate.getCertificateUrl(), verificationCode);
        
        return savedCertificate;
    }
    
    public List<Certificate> getUserCertificates(String userId) {
        return certificateRepository.findByUserId(userId);
    }
    
    public List<Certificate> getCourseCertificates(String courseId) {
        return certificateRepository.findByCourseId(courseId);
    }
    
    public Certificate verifyCertificate(String verificationCode) {
        return certificateRepository.findByVerificationCode(verificationCode)
                .orElseThrow(() -> new RuntimeException("Invalid verification code"));
    }
    
    public void revokeCertificate(String certificateId) {
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new RuntimeException("Certificate not found"));
        
        // Delete the PDF file if it exists
        try {
            String certificateUrl = certificate.getCertificateUrl();
            if (certificateUrl != null && certificateUrl.contains("/download/")) {
                String fileName = certificateUrl.substring(certificateUrl.lastIndexOf("/download/") + 10);
                File file = new File(CERTIFICATE_DIR + fileName);
                if (file.exists()) {
                    file.delete();
                }
            }
        } catch (Exception e) {
            System.err.println("Error deleting certificate file: " + e.getMessage());
        }
        
        // Notify the user
        Course course = courseService.getCourseById(certificate.getCourseId());
        notificationService.createNotification(
            certificate.getUserId(),
            Notification.NotificationType.COURSE_UPDATE,
            "Certificate Revoked",
            "Your certificate for the course '" + course.getTitle() + "' has been revoked by the instructor.",
            certificate.getCourseId(),
            "COURSE"
        );
        
        // Delete the certificate from database
        certificateRepository.deleteById(certificateId);
    }
    
    /**
     * Generate skills summary using AI based on course content
     */
    private String generateSkillsSummary(Course course) {
        try {
            // Build context from course modules
            String modulesList = course.getModules().stream()
                    .map(module -> module.getTitle())
                    .collect(Collectors.joining(", "));
            
            String prompt = String.format(
                "Based on the course '%s' with these modules: %s, " +
                "generate a concise 2-3 line summary of the key skills covered. " +
                "Focus on technical skills, concepts, and competencies learned. " +
                "Keep it professional and suitable for a certificate. " +
                "Do not use bullet points, just write it as a flowing sentence or two.",
                course.getTitle(),
                modulesList.length() > 200 ? modulesList.substring(0, 200) + "..." : modulesList
            );
            
            String aiResponse = groqService.getChatResponse(prompt, course.getDescription());
            
            // Clean up the response (remove quotes, extra spaces)
            aiResponse = aiResponse.trim()
                    .replaceAll("^\"|\"$", "")
                    .replaceAll("\\n", " ")
                    .replaceAll("\\s+", " ");
            
            // Limit to reasonable length for certificate
            if (aiResponse.length() > 200) {
                aiResponse = aiResponse.substring(0, 197) + "...";
            }
            
            return aiResponse;
            
        } catch (Exception e) {
            System.err.println("Error generating skills summary with AI: " + e.getMessage());
            // Fallback to simple description
            return "Various technical skills and practical knowledge in " + course.getCategory();
        }
    }
    
    /**
     * Generate a beautiful, professional certificate with elegant design
     */
    private void generateBeautifulCertificate(String outputPath, String studentName, String courseName, 
                                              String skillsCovered, String verificationCode, String instructorName) throws Exception {
        
        PdfWriter writer = new PdfWriter(outputPath);
        PdfDocument pdfDoc = new PdfDocument(writer);
        
        // LANDSCAPE A4 page
        PageSize pageSize = PageSize.A4.rotate();
        pdfDoc.setDefaultPageSize(pageSize);
        Document document = new Document(pdfDoc);
        document.setMargins(0, 0, 0, 0);
        
        float pageWidth = pageSize.getWidth();
        float pageHeight = pageSize.getHeight();
        
        // Get the canvas for drawing borders and decorations
        PdfCanvas canvas = new PdfCanvas(pdfDoc.addNewPage());
        
        // Draw elegant multi-layer border
        drawDecorativeBorder(canvas, pageWidth, pageHeight);
        
        // Draw corner ornaments
        drawCornerOrnaments(canvas, pageWidth, pageHeight);
        
        // Fonts
        PdfFont titleFont = PdfFontFactory.createFont(StandardFonts.TIMES_BOLD);
        PdfFont elegantFont = PdfFontFactory.createFont(StandardFonts.TIMES_BOLDITALIC);
        PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.TIMES_ROMAN);
        PdfFont italicFont = PdfFontFactory.createFont(StandardFonts.TIMES_ITALIC);
        
        // Add logo if exists
        try {
            File logoFile = new File(LOGO_PATH);
            if (logoFile.exists()) {
                ImageData logoData = ImageDataFactory.create(LOGO_PATH);
                Image logo = new Image(logoData);
                logo.setWidth(60);
                logo.setFixedPosition((pageWidth - 60) / 2, pageHeight - 95);
                document.add(logo);
            }
        } catch (Exception e) {
            System.out.println("Logo not found, continuing without logo");
        }
        
        // "CERTIFICATE" Title with decorative underline
        Paragraph certTitle = new Paragraph("CERTIFICATE")
                .setFont(titleFont)
                .setFontSize(48)
                .setFontColor(DARK_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(70)
                .setCharacterSpacing(8);
        document.add(certTitle);
        
        // "OF ACHIEVEMENT" subtitle
        Paragraph subtitle = new Paragraph("OF ACHIEVEMENT")
                .setFont(titleFont)
                .setFontSize(20)
                .setFontColor(GOLD_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(-5)
                .setCharacterSpacing(6);
        document.add(subtitle);
        
        // Decorative gold line
        drawGoldLine(canvas, pageWidth / 2 - 150, pageHeight - 175, 300);
        
        // "This is to certify that"
        Paragraph certifyText = new Paragraph("This is to certify that")
                .setFont(italicFont)
                .setFontSize(16)
                .setFontColor(DARK_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(35);
        document.add(certifyText);
        
        // Student Name - Large, elegant, golden
        Paragraph nameText = new Paragraph(studentName)
                .setFont(elegantFont)
                .setFontSize(42)
                .setFontColor(GOLD_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(8);
        document.add(nameText);
        
        // Line under name
        drawGoldLine(canvas, pageWidth / 2 - 180, pageHeight - 290, 360);
        
        // "has successfully completed"
        Paragraph completedText = new Paragraph("has successfully completed the course")
                .setFont(regularFont)
                .setFontSize(16)
                .setFontColor(DARK_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(20);
        document.add(completedText);
        
        // Course Name - Prominent
        Paragraph courseText = new Paragraph("\"" + courseName + "\"")
                .setFont(titleFont)
                .setFontSize(24)
                .setFontColor(DARK_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10);
        document.add(courseText);
        
        // Draw seal/badge at upper right corner (before adding more text)
        drawCertificateSeal(canvas, pageWidth - 120, pageHeight - 120);
        
        // Skills covered section - with proper spacing and contained width
        Paragraph skillsLabel = new Paragraph("Skills & Competencies Acquired:")
                .setFont(italicFont)
                .setFontSize(12)
                .setFontColor(GOLD_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(15);
        document.add(skillsLabel);
        
        // Truncate skills text if too long to fit nicely
        String displaySkills = skillsCovered;
        if (displaySkills.length() > 150) {
            displaySkills = displaySkills.substring(0, 147) + "...";
        }
        
        Paragraph skillsText = new Paragraph(displaySkills)
                .setFont(regularFont)
                .setFontSize(10)
                .setFontColor(DARK_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(5)
                .setMarginLeft(120)
                .setMarginRight(120);
        document.add(skillsText);
        
        // Date and Instructor section
        String issueDate = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"));
        
        // Bottom section with date and instructor
        // Layout: Name/Value (top) → Gold Line (middle) → Label text (bottom)
        float bottomY = 45;
        
        // Line width for signature lines
        float lineHalfWidth = 90;
        
        // Left section: Calculate center based on line position
        float leftLineStart = 80;
        float leftLineEnd = leftLineStart + (lineHalfWidth * 2);
        float leftCenter = (leftLineStart + leftLineEnd) / 2;
        
        // Right section: Calculate center based on line position
        float rightLineEnd = pageWidth - 80;
        float rightLineStart = rightLineEnd - (lineHalfWidth * 2);
        float rightCenter = (rightLineStart + rightLineEnd) / 2;
        
        // === LEFT SIDE: DATE ===
        // 1. Date value (TOP - above line) - centered on line
        float dateWidth = titleFont.getWidth(issueDate, 14) / 1000 * 14;
        canvas.beginText()
                .setFontAndSize(titleFont, 14)
                .setColor(DARK_BLUE, true)
                .moveText(leftCenter - dateWidth / 2, bottomY + 55)
                .showText(issueDate)
                .endText();
        
        // 2. Draw gold signature line (MIDDLE)
        canvas.setStrokeColor(GOLD_COLOR);
        canvas.setLineWidth(1.5f);
        canvas.moveTo(leftLineStart, bottomY + 38);
        canvas.lineTo(leftLineEnd, bottomY + 38);
        canvas.stroke();
        
        // 3. Date label (BOTTOM - below line) - centered on line
        String dateLabel = "Date of Issue";
        float dateLabelWidth = regularFont.getWidth(dateLabel, 11) / 1000 * 11;
        canvas.beginText()
                .setFontAndSize(regularFont, 11)
                .setColor(DARK_BLUE, true)
                .moveText(leftCenter - dateLabelWidth / 2, bottomY + 20)
                .showText(dateLabel)
                .endText();
        
        // === RIGHT SIDE: INSTRUCTOR ===
        // 1. Instructor name (TOP - above line) - centered on line
        String displayInstructor = instructorName != null ? instructorName : "E-Learning Platform";
        float instructorNameWidth = elegantFont.getWidth(displayInstructor, 14) / 1000 * 14;
        canvas.beginText()
                .setFontAndSize(elegantFont, 14)
                .setColor(DARK_BLUE, true)
                .moveText(rightCenter - instructorNameWidth / 2, bottomY + 55)
                .showText(displayInstructor)
                .endText();
        
        // 2. Draw gold signature line (MIDDLE)
        canvas.moveTo(rightLineStart, bottomY + 38);
        canvas.lineTo(rightLineEnd, bottomY + 38);
        canvas.stroke();
        
        // 3. Instructor label (BOTTOM - below line) - centered on line
        String instructorLabel = "Instructor";
        float instructorLabelWidth = regularFont.getWidth(instructorLabel, 11) / 1000 * 11;
        canvas.beginText()
                .setFontAndSize(regularFont, 11)
                .setColor(DARK_BLUE, true)
                .moveText(rightCenter - instructorLabelWidth / 2, bottomY + 20)
                .showText(instructorLabel)
                .endText();
        
        // Center bottom - Verification code only
        canvas.beginText()
                .setFontAndSize(regularFont, 9)
                .setColor(new DeviceRgb(128, 128, 128), true)
                .moveText(pageWidth / 2 - 50, bottomY - 5)
                .showText("Verification: " + verificationCode)
                .endText();
        
        document.close();
    }
    
    /**
     * Draw decorative multi-layer border
     */
    private void drawDecorativeBorder(PdfCanvas canvas, float pageWidth, float pageHeight) {
        // Outer border - thick gold
        canvas.saveState();
        canvas.setStrokeColor(BORDER_GOLD);
        canvas.setLineWidth(4);
        canvas.rectangle(15, 15, pageWidth - 30, pageHeight - 30);
        canvas.stroke();
        
        // Second border - thin dark blue
        canvas.setStrokeColor(DARK_BLUE);
        canvas.setLineWidth(1);
        canvas.rectangle(22, 22, pageWidth - 44, pageHeight - 44);
        canvas.stroke();
        
        // Inner border - decorative gold
        canvas.setStrokeColor(LIGHT_GOLD);
        canvas.setLineWidth(2);
        canvas.rectangle(28, 28, pageWidth - 56, pageHeight - 56);
        canvas.stroke();
        
        // Innermost border - thin line
        canvas.setStrokeColor(BORDER_GOLD);
        canvas.setLineWidth(0.5f);
        canvas.rectangle(35, 35, pageWidth - 70, pageHeight - 70);
        canvas.stroke();
        
        canvas.restoreState();
    }
    
    /**
     * Draw elegant corner ornaments
     */
    private void drawCornerOrnaments(PdfCanvas canvas, float pageWidth, float pageHeight) {
        canvas.saveState();
        canvas.setStrokeColor(GOLD_COLOR);
        canvas.setLineWidth(2);
        
        float cornerSize = 40;
        float offset = 40;
        
        // Top-left corner
        canvas.moveTo(offset, pageHeight - offset);
        canvas.lineTo(offset + cornerSize, pageHeight - offset);
        canvas.moveTo(offset, pageHeight - offset);
        canvas.lineTo(offset, pageHeight - offset - cornerSize);
        // Diagonal accent
        canvas.moveTo(offset + 5, pageHeight - offset - 5);
        canvas.lineTo(offset + 20, pageHeight - offset - 5);
        canvas.moveTo(offset + 5, pageHeight - offset - 5);
        canvas.lineTo(offset + 5, pageHeight - offset - 20);
        
        // Top-right corner
        canvas.moveTo(pageWidth - offset, pageHeight - offset);
        canvas.lineTo(pageWidth - offset - cornerSize, pageHeight - offset);
        canvas.moveTo(pageWidth - offset, pageHeight - offset);
        canvas.lineTo(pageWidth - offset, pageHeight - offset - cornerSize);
        canvas.moveTo(pageWidth - offset - 5, pageHeight - offset - 5);
        canvas.lineTo(pageWidth - offset - 20, pageHeight - offset - 5);
        canvas.moveTo(pageWidth - offset - 5, pageHeight - offset - 5);
        canvas.lineTo(pageWidth - offset - 5, pageHeight - offset - 20);
        
        // Bottom-left corner
        canvas.moveTo(offset, offset);
        canvas.lineTo(offset + cornerSize, offset);
        canvas.moveTo(offset, offset);
        canvas.lineTo(offset, offset + cornerSize);
        canvas.moveTo(offset + 5, offset + 5);
        canvas.lineTo(offset + 20, offset + 5);
        canvas.moveTo(offset + 5, offset + 5);
        canvas.lineTo(offset + 5, offset + 20);
        
        // Bottom-right corner
        canvas.moveTo(pageWidth - offset, offset);
        canvas.lineTo(pageWidth - offset - cornerSize, offset);
        canvas.moveTo(pageWidth - offset, offset);
        canvas.lineTo(pageWidth - offset, offset + cornerSize);
        canvas.moveTo(pageWidth - offset - 5, offset + 5);
        canvas.lineTo(pageWidth - offset - 20, offset + 5);
        canvas.moveTo(pageWidth - offset - 5, offset + 5);
        canvas.lineTo(pageWidth - offset - 5, offset + 20);
        
        canvas.stroke();
        canvas.restoreState();
    }
    
    /**
     * Draw a gold decorative line
     */
    private void drawGoldLine(PdfCanvas canvas, float x, float y, float width) {
        canvas.saveState();
        canvas.setStrokeColor(GOLD_COLOR);
        canvas.setLineWidth(1.5f);
        
        // Main line
        canvas.moveTo(x, y);
        canvas.lineTo(x + width, y);
        canvas.stroke();
        
        // Small decorative elements at ends
        float dotSize = 3;
        canvas.setFillColor(GOLD_COLOR);
        canvas.circle(x - dotSize, y, dotSize);
        canvas.circle(x + width + dotSize, y, dotSize);
        canvas.fill();
        
        canvas.restoreState();
    }
    
    /**
     * Draw a certificate seal/badge
     */
    private void drawCertificateSeal(PdfCanvas canvas, float centerX, float centerY) {
        canvas.saveState();
        
        float radius = 25;
        
        // Outer circle
        canvas.setStrokeColor(GOLD_COLOR);
        canvas.setLineWidth(2);
        canvas.circle(centerX, centerY, radius);
        canvas.stroke();
        
        // Inner circle
        canvas.setLineWidth(1);
        canvas.circle(centerX, centerY, radius - 5);
        canvas.stroke();
        
        // Star pattern inside
        canvas.setFillColor(GOLD_COLOR);
        drawStar(canvas, centerX, centerY, 12, 6, 5);
        
        canvas.restoreState();
    }
    
    /**
     * Draw a star shape
     */
    private void drawStar(PdfCanvas canvas, float cx, float cy, float outerR, float innerR, int points) {
        double angle = Math.PI / points;
        
        canvas.moveTo(cx, cy + outerR);
        for (int i = 1; i < points * 2; i++) {
            float r = (i % 2 == 0) ? outerR : innerR;
            float x = (float) (cx + r * Math.sin(i * angle));
            float y = (float) (cy + r * Math.cos(i * angle));
            canvas.lineTo(x, y);
        }
        canvas.closePath();
        canvas.fill();
    }
}
