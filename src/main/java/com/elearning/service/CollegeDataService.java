package com.elearning.service;

import com.elearning.model.College;
import com.elearning.model.College.CollegeStatus;
import com.elearning.repository.CollegeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CollegeDataService {

    private static final Logger log = LoggerFactory.getLogger(CollegeDataService.class);
    private static final int MIN_QUERY_LENGTH = 2;

    @Value("${google.api.key:}")
    private String googleApiKey;

    @Value("${google.cse.id:9229654699d2c4347}")
    private String googleSearchEngineId;

    @Autowired
    private CollegeRepository collegeRepository;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<College> fallbackColleges = buildFallbackColleges();

    /**
     * Auto-import colleges from CSV on application startup
     * This will always sync the database with the CSV file on every startup
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Application started - importing/updating colleges from CSV...");
        List<College> imported = importCollegesFromCsv("data/colleges.csv");
        log.info("Successfully imported/updated {} colleges from CSV to MongoDB", imported.size());
    }

    public List<College> searchColleges(String query) {
        String trimmedQuery = query != null ? query.trim().toLowerCase() : "";

        if (!StringUtils.hasText(trimmedQuery) || trimmedQuery.length() < MIN_QUERY_LENGTH) {
            // Return all active colleges from database
            List<College> allColleges = collegeRepository.findByStatus(CollegeStatus.ACTIVE);
            return allColleges.isEmpty() ? new ArrayList<>(fallbackColleges) : allColleges;
        }

        // Search in database (colleges imported from CSV)
        List<College> dbResults = collegeRepository.findByNameContainingIgnoreCaseAndStatus(trimmedQuery, CollegeStatus.ACTIVE);
        
        // If no results in database, fall back to hardcoded list
        if (dbResults.isEmpty()) {
            List<College> fallbackResults = searchInFallback(trimmedQuery);
            return fallbackResults.isEmpty() ? new ArrayList<>(fallbackColleges) : fallbackResults;
        }
        
        return dbResults;
    }
    
    private List<College> searchInFallback(String query) {
        List<College> results = new ArrayList<>();
        String lowerQuery = query.toLowerCase();
        
        for (College college : fallbackColleges) {
            if (college.getName().toLowerCase().contains(lowerQuery) ||
                college.getFormattedAddress().toLowerCase().contains(lowerQuery)) {
                results.add(college);
            }
        }
        
        return results;
    }

    private List<College> fetchCollegesFromUniversityAPI(String searchQuery) {
        try {
            // Use University Domains and Names API - Free and reliable
            String encodedQuery = UriUtils.encode(searchQuery, StandardCharsets.UTF_8);
            String url = String.format(
                    "http://universities.hipolabs.com/search?name=%s&country=India",
                    encodedQuery
            );

            log.info("Fetching colleges from University API: {}", url);
            String response = restTemplate.getForObject(url, String.class);
            
            if (!StringUtils.hasText(response)) {
                log.warn("Empty response from University API");
                return Collections.emptyList();
            }

            JsonNode universities = objectMapper.readTree(response);
            if (!universities.isArray()) {
                log.warn("Invalid response format from University API");
                return Collections.emptyList();
            }

            List<College> colleges = new ArrayList<>();
            Set<String> seenNames = new LinkedHashSet<>();

            for (JsonNode uni : universities) {
                String name = uni.has("name") ? uni.get("name").asText() : null;
                if (!StringUtils.hasText(name) || !seenNames.add(name.toLowerCase())) {
                    continue;
                }

                String stateProvince = uni.has("state-province") && !uni.get("state-province").isNull() 
                    ? uni.get("state-province").asText() 
                    : "";
                String country = uni.has("country") ? uni.get("country").asText() : "India";
                String website = uni.has("web_pages") && uni.get("web_pages").isArray() && uni.get("web_pages").size() > 0
                    ? uni.get("web_pages").get(0).asText()
                    : "";

                College college = new College();
                college.setId(generateId(name, stateProvince));
                college.setName(name);
                college.setStatus(CollegeStatus.ACTIVE);
                college.setCountry(country);
                
                String address = name;
                if (StringUtils.hasText(stateProvince)) {
                    address += ", " + stateProvince;
                }
                address += ", " + country;
                college.setFormattedAddress(address);
                
                if (StringUtils.hasText(website)) {
                    college.setLogoUrl(website);
                }
                
                colleges.add(college);

                if (colleges.size() >= 50) {
                    break;
                }
            }

            log.info("Fetched {} colleges from University API", colleges.size());
            return colleges;
            
        } catch (Exception ex) {
            log.error("Failed to fetch college data from University API: {}", ex.getMessage(), ex);
            return Collections.emptyList();
        }
    }

    private List<College> buildFallbackColleges() {
        List<College> defaults = new ArrayList<>();
        
        // IITs
        addDefault(defaults, "iit-delhi", "Indian Institute of Technology Delhi", "Delhi");
        addDefault(defaults, "iit-bombay", "Indian Institute of Technology Bombay", "Mumbai, Maharashtra");
        addDefault(defaults, "iit-madras", "Indian Institute of Technology Madras", "Chennai, Tamil Nadu");
        addDefault(defaults, "iit-kanpur", "Indian Institute of Technology Kanpur", "Kanpur, Uttar Pradesh");
        addDefault(defaults, "iit-kharagpur", "Indian Institute of Technology Kharagpur", "Kharagpur, West Bengal");
        addDefault(defaults, "iit-roorkee", "Indian Institute of Technology Roorkee", "Roorkee, Uttarakhand");
        addDefault(defaults, "iit-guwahati", "Indian Institute of Technology Guwahati", "Guwahati, Assam");
        addDefault(defaults, "iit-hyderabad", "Indian Institute of Technology Hyderabad", "Hyderabad, Telangana");
        
        // NITs
        addDefault(defaults, "nit-trichy", "National Institute of Technology Tiruchirappalli", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "nit-surathkal", "National Institute of Technology Karnataka", "Surathkal, Karnataka");
        addDefault(defaults, "nit-warangal", "National Institute of Technology Warangal", "Warangal, Telangana");
        
        // Premier Institutions
        addDefault(defaults, "iisc-bangalore", "Indian Institute of Science Bangalore", "Bangalore, Karnataka");
        addDefault(defaults, "bits-pilani", "Birla Institute of Technology and Science Pilani", "Pilani, Rajasthan");
        addDefault(defaults, "vit-vellore", "Vellore Institute of Technology", "Vellore, Tamil Nadu");
        addDefault(defaults, "vit-chennai", "Vellore Institute of Technology Chennai", "Chennai, Tamil Nadu");
        
        // Tamil Nadu - Engineering Colleges (Chennai)
        addDefault(defaults, "anna-university", "Anna University", "Chennai, Tamil Nadu");
        addDefault(defaults, "ceg-chennai", "College of Engineering Guindy", "Chennai, Tamil Nadu");
        addDefault(defaults, "mit-chennai", "Madras Institute of Technology", "Chennai, Tamil Nadu");
        addDefault(defaults, "ssn-chennai", "SSN College of Engineering", "Chennai, Tamil Nadu");
        addDefault(defaults, "srm-chennai", "SRM Institute of Science and Technology", "Chennai, Tamil Nadu");
        addDefault(defaults, "sathyabama-chennai", "Sathyabama Institute of Science and Technology", "Chennai, Tamil Nadu");
        addDefault(defaults, "rajalakshmi-chennai", "Rajalakshmi Engineering College", "Chennai, Tamil Nadu");
        addDefault(defaults, "crescent-chennai", "B.S. Abdur Rahman Crescent Institute of Science and Technology", "Chennai, Tamil Nadu");
        addDefault(defaults, "vel-tech-chennai", "Vel Tech Rangarajan Dr. Sagunthala R&D Institute", "Chennai, Tamil Nadu");
        
        // Tamil Nadu - Tiruchirappalli (Trichy) Colleges
        addDefault(defaults, "nit-trichy", "National Institute of Technology Tiruchirappalli", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "bit-trichy", "Bharathidasan Institute of Technology", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "saranathan-trichy", "Saranathan College of Engineering", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "kcet-trichy", "K.C.E.T - K. Ramakrishnan College of Engineering", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "cte-trichy", "Central Polytechnic College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "jjcet-trichy", "J.J. College of Engineering and Technology", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "pec-trichy", "Ponnaiyah Ramajayam Institute of Science & Technology", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "irtt-trichy", "IRTT Polytechnic College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "bishop-heber-trichy", "Bishop Heber College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "st-josephs-trichy", "St. Joseph's College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "bharathidasan-university", "Bharathidasan University", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "jamal-mohamed-trichy", "Jamal Mohamed College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "urumu-trichy", "Urumu Dhanalakshmi College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "holy-cross-trichy", "Holy Cross College", "Tiruchirappalli, Tamil Nadu");
        addDefault(defaults, "annie-besant-trichy", "National College (Annie Besant)", "Tiruchirappalli, Tamil Nadu");
        
        // Tamil Nadu - Coimbatore Colleges
        addDefault(defaults, "psg-tech", "PSG College of Technology", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "cit-coimbatore", "Coimbatore Institute of Technology", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "kumaraguru-coimbatore", "Kumaraguru College of Technology", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "kct-coimbatore", "Karpagam College of Engineering", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "rvs-coimbatore", "RVS College of Engineering and Technology", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "amrita-coimbatore", "Amrita Vishwa Vidyapeetham", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "kgisl-coimbatore", "KGISL Institute of Technology", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "sona-salem", "Sona College of Technology", "Salem, Tamil Nadu");
        
        // Tamil Nadu - Other Major Cities
        addDefault(defaults, "sastra-thanjavur", "SASTRA Deemed University", "Thanjavur, Tamil Nadu");
        addDefault(defaults, "tce-madurai", "Thiagarajar College of Engineering", "Madurai, Tamil Nadu");
        addDefault(defaults, "kongu-erode", "Kongu Engineering College", "Erode, Tamil Nadu");
        addDefault(defaults, "bannari-amman", "Bannari Amman Institute of Technology", "Erode, Tamil Nadu");
        addDefault(defaults, "kln-madurai", "Kalasalingam Academy of Research and Education", "Madurai, Tamil Nadu");
        addDefault(defaults, "mepco-sivakasi", "Mepco Schlenk Engineering College", "Sivakasi, Tamil Nadu");
        addDefault(defaults, "karpagam-coimbatore", "Karpagam Academy of Higher Education", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "karunya-coimbatore", "Karunya Institute of Technology and Sciences", "Coimbatore, Tamil Nadu");
        
        // Tamil Nadu - Arts & Science Colleges
        addDefault(defaults, "loyola-chennai", "Loyola College Chennai", "Chennai, Tamil Nadu");
        addDefault(defaults, "mcc-chennai", "Madras Christian College", "Chennai, Tamil Nadu");
        addDefault(defaults, "stella-maris", "Stella Maris College", "Chennai, Tamil Nadu");
        addDefault(defaults, "psg-arts-science", "PSG College of Arts and Science", "Coimbatore, Tamil Nadu");
        addDefault(defaults, "avinashilingam-coimbatore", "Avinashilingam Institute for Home Science", "Coimbatore, Tamil Nadu");
        
        // Tamil Nadu - Medical Colleges
        addDefault(defaults, "cmc-vellore", "Christian Medical College Vellore", "Vellore, Tamil Nadu");
        addDefault(defaults, "aiims-madurai", "AIIMS Madurai", "Madurai, Tamil Nadu");
        addDefault(defaults, "madras-medical", "Madras Medical College", "Chennai, Tamil Nadu");
        
        // Delhi NCR
        addDefault(defaults, "dtu-delhi", "Delhi Technological University", "Delhi");
        addDefault(defaults, "nsit-delhi", "Netaji Subhas Institute of Technology", "Delhi");
        addDefault(defaults, "jnu-delhi", "Jawaharlal Nehru University", "Delhi");
        addDefault(defaults, "university-of-delhi", "University of Delhi", "Delhi");
        addDefault(defaults, "jamia-delhi", "Jamia Millia Islamia", "Delhi");
        
        // Maharashtra
        addDefault(defaults, "coep-pune", "College of Engineering Pune", "Pune, Maharashtra");
        addDefault(defaults, "vjti-mumbai", "Veermata Jijabai Technological Institute", "Mumbai, Maharashtra");
        addDefault(defaults, "spit-mumbai", "Sardar Patel Institute of Technology", "Mumbai, Maharashtra");
        
        // Karnataka
        addDefault(defaults, "rvce-bangalore", "RV College of Engineering", "Bangalore, Karnataka");
        addDefault(defaults, "bmsce-bangalore", "BMS College of Engineering", "Bangalore, Karnataka");
        addDefault(defaults, "pesit-bangalore", "PES Institute of Technology", "Bangalore, Karnataka");
        addDefault(defaults, "christ-bangalore", "Christ University", "Bangalore, Karnataka");
        addDefault(defaults, "manipal-academy", "Manipal Academy of Higher Education", "Manipal, Karnataka");
        
        // West Bengal
        addDefault(defaults, "jadavpur-university", "Jadavpur University", "Kolkata, West Bengal");
        addDefault(defaults, "presidency-kolkata", "Presidency University", "Kolkata, West Bengal");
        
        // Uttar Pradesh
        addDefault(defaults, "bhu-varanasi", "Banaras Hindu University", "Varanasi, Uttar Pradesh");
        addDefault(defaults, "amu-aligarh", "Aligarh Muslim University", "Aligarh, Uttar Pradesh");
        
        // Others
        addDefault(defaults, "amity-noida", "Amity University", "Noida, Uttar Pradesh");
        addDefault(defaults, "jain-bangalore", "Jain University", "Bangalore, Karnataka");
        addDefault(defaults, "symbiosis-pune", "Symbiosis International University", "Pune, Maharashtra");
        
        return Collections.unmodifiableList(defaults);
    }

    private void addDefault(List<College> target, String id, String name, String location) {
        College college = new College();
        college.setId(id);
        college.setName(name);
        college.setCountry("India");
        college.setStatus(CollegeStatus.ACTIVE);
        college.setFormattedAddress(name + ", " + location + ", India");
        target.add(college);
    }

    /**
     * Import colleges from a CSV file placed under src/main/resources/ (classpath).
     * CSV format expected: college_code,name,location,website (header row optional)
     * Example row: "NITT001","National Institute of Technology Tiruchirappalli","Tiruchirappalli Tamil Nadu","https://www.nitt.edu"
     *
     * @param resourcePath path relative to classpath, e.g. "data/colleges.csv"
     */
    public List<College> importCollegesFromCsv(String resourcePath) {
        List<College> saved = new ArrayList<>();
        log.info("Starting CSV import from: {}", resourcePath);
        
        try (var is = this.getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                log.error("CSV resource not found on classpath: {}", resourcePath);
                return Collections.emptyList();
            }

            log.info("CSV file found, starting to read...");
            try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                int lineNumber = 0;
                int processedCount = 0;
                
                while ((line = reader.readLine()) != null) {
                    lineNumber++;
                    line = line.trim();
                    
                    if (line.isEmpty()) {
                        log.debug("Skipping empty line {}", lineNumber);
                        continue;
                    }
                    
                    // Skip header row (first line with college_code)
                    if (lineNumber == 1 && line.toLowerCase().contains("college_code")) {
                        log.info("Skipping header line: {}", line);
                        continue;
                    }

                    // Parse CSV line
                    List<String> cols = parseCsvLine(line);
                    if (cols.isEmpty()) {
                        log.warn("Empty columns at line {}", lineNumber);
                        continue;
                    }

                    String code = cols.size() > 0 ? cols.get(0).trim() : null;
                    String name = cols.size() > 1 ? cols.get(1).trim() : null;
                    String location = cols.size() > 2 ? cols.get(2).trim() : "";
                    String website = cols.size() > 3 ? cols.get(3).trim() : "";

                    if (!StringUtils.hasText(name)) {
                        log.warn("Missing name at line {}, code={}", lineNumber, code);
                        continue;
                    }

                    String collegeId = StringUtils.hasText(code) ? code.toLowerCase() : generateId(name, location);
                    
                    College college = new College();
                    college.setId(collegeId);
                    college.setPlaceId(collegeId); // Set placeId same as id to avoid duplicate key error
                    college.setName(name);
                    college.setFormattedAddress(name + (StringUtils.hasText(location) ? ", " + location + ", India" : ", India"));
                    college.setCountry("India");
                    college.setStatus(CollegeStatus.ACTIVE);
                    if (StringUtils.hasText(website)) {
                        college.setLogoUrl(website);
                    }

                    // Always save or update - if exists, update it
                    College savedCollege = collegeRepository.save(college);
                    saved.add(savedCollege);
                    processedCount++;
                    
                    if (processedCount % 50 == 0) {
                        log.info("Processed {} colleges so far...", processedCount);
                    }
                }
                
                log.info("Finished reading CSV. Total lines: {}, Colleges saved: {}", lineNumber, saved.size());
            }
        } catch (Exception ex) {
            log.error("Error importing colleges from CSV {}: {}", resourcePath, ex.getMessage(), ex);
            ex.printStackTrace();
            return Collections.emptyList();
        }

        return saved;
    }

    private List<String> parseCsvLine(String line) {
        List<String> cols = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    // escaped quote
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                cols.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        cols.add(cur.toString());
        return cols;
    }

    private String generateId(String name, String location) {
        String source = (name + "|" + location);
        return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public List<College> seedDefaultColleges() {
        List<College> savedColleges = new ArrayList<>();
        for (College college : fallbackColleges) {
            if (!collegeRepository.existsByName(college.getName())) {
                College saved = collegeRepository.save(college);
                savedColleges.add(saved);
            } else {
                savedColleges.add(college);
            }
        }
        return savedColleges;
    }

    public List<College> fetchAndSaveColleges(String searchQuery, int count) {
        List<College> fetchedColleges = fetchCollegesFromUniversityAPI(searchQuery);
        List<College> savedColleges = new ArrayList<>();
        
        int savedCount = 0;
        for (College college : fetchedColleges) {
            if (savedCount >= count) {
                break;
            }
            if (!collegeRepository.existsByName(college.getName())) {
                College saved = collegeRepository.save(college);
                savedColleges.add(saved);
                savedCount++;
            } else {
                savedColleges.add(college);
            }
        }
        
        return savedColleges;
    }
}
