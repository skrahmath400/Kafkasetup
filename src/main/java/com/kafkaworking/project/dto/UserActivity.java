package com.kafkaworking.project.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserActivity {
    private String userId; // This will be our KAFKA KEY
    private String username;
    private String action;
    private String timestamp;
}