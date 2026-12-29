package com.example.demo.controller;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Student;
import com.example.demo.repository.StudentRepository;

@RestController
@RequestMapping("/api/students")
@CrossOrigin
public class StudentController {

    @Autowired
    private StudentRepository studentRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(@RequestBody Student student) {

        if (studentRepository.existsByEmail(student.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already registered!"));
        }

        String hashedPassword =
                passwordEncoder.encode(student.getPassword());

        student.setPasswordHash(hashedPassword);

        studentRepository.save(student);

        return ResponseEntity.ok(
                Map.of("message", "Registration successful!")
        );
    }
    @PostMapping("/login")
public ResponseEntity<?> loginStudent(@RequestBody Map<String, String> loginData) {

    String email = loginData.get("email");
    String password = loginData.get("password");

    Student student = studentRepository.findByEmail(email)
            .orElse(null);

    if (student == null ||
            !passwordEncoder.matches(password, student.getPasswordHash())) {

        return ResponseEntity.badRequest()
                .body(Map.of("message", "Invalid email or password!"));
    }

    return ResponseEntity.ok(
    Map.of(
        "message", "Login successful!",
        "studentName", student.getStudentName(),
        "studentId", student.getStudentId()
    )
);
}
// VIEW STUDENT PROFILE
@GetMapping("/profile/{studentId}")
public ResponseEntity<?> getStudentProfile(
        @PathVariable Integer studentId) {

    Student student = studentRepository.findById(studentId)
            .orElse(null);

    if (student == null) {
        return ResponseEntity.badRequest()
                .body(Map.of("message", "Student not found!"));
    }

    return ResponseEntity.ok(
            Map.of(
                "studentId", student.getStudentId(),
                "studentName", student.getStudentName(),
                "email", student.getEmail(),
                "phone", student.getPhone(),
                "department", student.getDepartment()
            )
    );
}
// UPDATE STUDENT PHONE
@PutMapping("/profile/update-phone/{studentId}")
public ResponseEntity<?> updatePhone(
        @PathVariable Integer studentId,
        @RequestBody Map<String, String> data) {

    Student student = studentRepository.findById(studentId)
            .orElse(null);

    if (student == null) {
        return ResponseEntity.badRequest()
                .body(Map.of("message", "Student not found!"));
    }

    String phone = data.get("phone");

    if (phone == null || !phone.matches("[0-9]{10}")) {
        return ResponseEntity.badRequest()
                .body(Map.of("message", "Enter a valid 10-digit phone number!"));
    }

    student.setPhone(phone);
    studentRepository.save(student);

    return ResponseEntity.ok(
            Map.of("message", "Phone number updated successfully!")
    );
}
}