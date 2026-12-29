package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.Student;

import jakarta.persistence.LockModeType;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    boolean existsByEmail(String email);

    Optional<Student> findByEmail(String email);

    // LOCK STUDENT RECORD DURING BORROW APPROVAL
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Student s WHERE s.studentId = :studentId")
    Optional<Student> findByIdForUpdate(
            @Param("studentId") Integer studentId);
}