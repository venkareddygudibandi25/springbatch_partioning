package com.example.demo.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.SkippedRecord;

public interface SkippedRecordRepository extends JpaRepository<SkippedRecord, Long> { }

