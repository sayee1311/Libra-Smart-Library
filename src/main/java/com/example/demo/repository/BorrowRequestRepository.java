package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.BorrowRequest;

import jakarta.persistence.LockModeType;

public interface BorrowRequestRepository
        extends JpaRepository<BorrowRequest, Integer> {

    List<BorrowRequest> findByStatus(String status);

    // LOCK BORROW REQUEST DURING APPROVAL
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM BorrowRequest r WHERE r.requestId = :requestId")
    Optional<BorrowRequest> findByIdForUpdate(
            @Param("requestId") Integer requestId);

    // CHECK DUPLICATE PENDING REQUEST
    boolean existsByStudentIdAndBookIdAndStatus(
            Integer studentId,
            Integer bookId,
            String status);
}