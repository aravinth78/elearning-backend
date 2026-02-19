package com.elearning.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "colleges")
public class College {
    @Id
    private String id;

    @Indexed(unique = true)
    private String placeId;

    private String name;

    private String formattedAddress;

    private String country;

    private String logoUrl;

    private CollegeStatus status = CollegeStatus.ACTIVE;

    private List<String> teacherIds = new ArrayList<>();

    private List<String> studentIds = new ArrayList<>();

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    public enum CollegeStatus {
        ACTIVE,
        HIDDEN
    }
}
