package com.example.demo.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.IssueRecord;

import jakarta.persistence.LockModeType;

public interface IssueRecordRepository
        extends JpaRepository<IssueRecord, Integer> {

    List<IssueRecord> findByStudentId(Integer studentId);

    List<IssueRecord> findByStatus(String status);

    // COUNT ACTIVE BORROWED BOOKS
    long countByStudentIdAndStatusIn(
            Integer studentId,
            List<String> statuses);

    // FIND OVERDUE ACTIVE BOOKS
    List<IssueRecord> findByStatusInAndDueDateBefore(
            List<String> statuses,
            LocalDate date);

    // FIND STUDENT'S UNPAID FINES
    List<IssueRecord> findByStudentIdAndFinePaidFalseAndFineAmountGreaterThan(
            Integer studentId,
            BigDecimal amount);

    // FIND ALL UNPAID FINES
    List<IssueRecord> findByFinePaidFalseAndFineAmountGreaterThan(
            BigDecimal amount);

    // LOCK ISSUE RECORD DURING RETURN CONFIRMATION
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM IssueRecord i WHERE i.issueId = :issueId")
    Optional<IssueRecord> findByIdForUpdate(
            @Param("issueId") Integer issueId);
}