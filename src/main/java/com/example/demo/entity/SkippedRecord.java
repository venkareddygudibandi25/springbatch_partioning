package com.example.demo.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "SKIPPED_RECORDS")
@Data
@NoArgsConstructor
public class SkippedRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String recordData;
    private String errorMessage;
    private LocalDateTime createdAt;
}
