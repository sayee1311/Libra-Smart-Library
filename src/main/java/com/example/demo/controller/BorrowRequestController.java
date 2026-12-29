package com.example.demo.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Book;
import com.example.demo.entity.BorrowRequest;
import com.example.demo.entity.IssueRecord;
import com.example.demo.entity.Student;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.BorrowRequestRepository;
import com.example.demo.repository.IssueRecordRepository;
import com.example.demo.repository.StudentRepository;

@RestController
@RequestMapping("/api/borrow")
@CrossOrigin
public class BorrowRequestController {

    private static final int MAX_BORROW_LIMIT = 3;

    private static final BigDecimal FINE_PER_DAY =
            new BigDecimal("10.00");

    private static final List<String> ACTIVE_STATUSES =
            List.of("ISSUED", "RETURN_REQUESTED");

    @Autowired
    private BorrowRequestRepository borrowRequestRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private IssueRecordRepository issueRecordRepository;


    // AUTOMATIC FINE CALCULATION
    private void calculateFine(IssueRecord issue) {

        if (issue.getDueDate() == null) {
            return;
        }

        LocalDate calculationDate;

        if ("RETURNED".equals(issue.getStatus())) {

            calculationDate = issue.getReturnDate();

            if (calculationDate == null) {
                return;
            }

        } else if (ACTIVE_STATUSES.contains(issue.getStatus())) {

            calculationDate = LocalDate.now();

        } else {
            return;
        }

        long overdueDays = ChronoUnit.DAYS.between(
                issue.getDueDate(),
                calculationDate
        );

        if (overdueDays > 0) {

            BigDecimal fine = FINE_PER_DAY.multiply(
                    BigDecimal.valueOf(overdueDays)
            );

            issue.setFineAmount(fine);

        } else {

            issue.setFineAmount(BigDecimal.ZERO);
        }
    }


    // STUDENT REQUESTS A BOOK
    @PostMapping("/request")
    @Transactional
    public ResponseEntity<?> requestBook(
            @RequestBody Map<String, Integer> data) {

        Integer studentId = data.get("studentId");
        Integer bookId = data.get("bookId");

        if (studentId == null || bookId == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Missing student or book ID!"));
        }

        if (!studentRepository.existsById(studentId)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Student not found!"));
        }

        Book book = bookRepository
                .findByIdForUpdate(bookId)
                .orElse(null);

        if (book == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Book not found!"));
        }

        if (book.getAvailableCopies() == null
                || book.getAvailableCopies() <= 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "This book is currently out of stock!"));
        }

        boolean duplicateRequest =
                borrowRequestRepository
                        .existsByStudentIdAndBookIdAndStatus(
                                studentId,
                                bookId,
                                "PENDING");

        if (duplicateRequest) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "You already have a pending request for this book!"));
        }

        BorrowRequest request = new BorrowRequest();

        request.setStudentId(studentId);
        request.setBookId(bookId);

        borrowRequestRepository.save(request);

        return ResponseEntity.ok(
                Map.of("message",
                        "Borrow request submitted successfully!")
        );
    }


    // GET ALL PENDING BORROW REQUESTS
    @GetMapping("/pending")
    public List<BorrowRequest> getPendingRequests() {

        return borrowRequestRepository.findByStatus("PENDING");
    }


    // APPROVE BORROW REQUEST WITH 3-BOOK LIMIT
    @PutMapping("/approve/{requestId}")
    @Transactional
    public ResponseEntity<?> approveRequest(
            @PathVariable Integer requestId) {

        BorrowRequest request = borrowRequestRepository
                .findByIdForUpdate(requestId)
                .orElse(null);

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Request not found!"));
        }

        if (!"PENDING".equals(request.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Request already processed!"));
        }

        Student student = studentRepository
                .findByIdForUpdate(request.getStudentId())
                .orElse(null);

        if (student == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Student not found!"));
        }

        long activeBooks =
                issueRecordRepository
                        .countByStudentIdAndStatusIn(
                                request.getStudentId(),
                                ACTIVE_STATUSES);

        if (activeBooks >= MAX_BORROW_LIMIT) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Borrowing limit reached! A student can borrow a maximum of 3 active books."));
        }

        Book book = bookRepository
                .findByIdForUpdate(request.getBookId())
                .orElse(null);

        if (book == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Book not found!"));
        }

        Integer available = book.getAvailableCopies();

        if (available == null || available <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Book is unavailable! No copies left."));
        }

        book.setAvailableCopies(available - 1);

        bookRepository.save(book);

        IssueRecord issue = new IssueRecord();

        issue.setStudentId(request.getStudentId());
        issue.setBookId(request.getBookId());
        issue.setIssueDate(LocalDate.now());
        issue.setDueDate(LocalDate.now().plusDays(14));
        issue.setFineAmount(BigDecimal.ZERO);
        issue.setFinePaid(false);

        issueRecordRepository.save(issue);

        request.setStatus("APPROVED");

        borrowRequestRepository.save(request);

        return ResponseEntity.ok(
                Map.of("message",
                        "Book request approved successfully!")
        );
    }


    // REJECT BORROW REQUEST
    @PutMapping("/reject/{requestId}")
    @Transactional
    public ResponseEntity<?> rejectRequest(
            @PathVariable Integer requestId) {

        BorrowRequest request = borrowRequestRepository
                .findByIdForUpdate(requestId)
                .orElse(null);

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Request not found!"));
        }

        if (!"PENDING".equals(request.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Request already processed!"));
        }

        request.setStatus("REJECTED");

        borrowRequestRepository.save(request);

        return ResponseEntity.ok(
                Map.of("message",
                        "Borrow request rejected!")
        );
    }


    // GET STUDENT'S BORROWED BOOKS
    @GetMapping("/my-books/{studentId}")
    @Transactional
    public List<IssueRecord> getMyBooks(
            @PathVariable Integer studentId) {

        List<IssueRecord> records =
                issueRecordRepository.findByStudentId(studentId);

        for (IssueRecord issue : records) {

            calculateFine(issue);

        }

        return issueRecordRepository.saveAll(records);
    }


    // STUDENT REQUESTS BOOK RETURN
    @PutMapping("/return/{issueId}")
    @Transactional
    public ResponseEntity<?> requestReturn(
            @PathVariable Integer issueId) {

        IssueRecord issue = issueRecordRepository
                .findByIdForUpdate(issueId)
                .orElse(null);

        if (issue == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Issue record not found!"));
        }

        if (!"ISSUED".equals(issue.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Return request cannot be submitted!"));
        }

        issue.setStatus("RETURN_REQUESTED");

        issueRecordRepository.save(issue);

        return ResponseEntity.ok(
                Map.of("message",
                        "Return request submitted! Please give the book to the librarian.")
        );
    }


    // ADMIN CONFIRMS BOOK RETURN
    @PutMapping("/confirm-return/{issueId}")
    @Transactional
    public ResponseEntity<?> confirmReturn(
            @PathVariable Integer issueId) {

        IssueRecord issue = issueRecordRepository
                .findByIdForUpdate(issueId)
                .orElse(null);

        if (issue == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Issue record not found!"));
        }

        if (!"RETURN_REQUESTED".equals(issue.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "No pending return request!"));
        }

        Student student = studentRepository
                .findByIdForUpdate(issue.getStudentId())
                .orElse(null);

        if (student == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Student not found!"));
        }

        Book book = bookRepository
                .findByIdForUpdate(issue.getBookId())
                .orElse(null);

        if (book == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Book not found!"));
        }

        Integer available = book.getAvailableCopies();
        Integer total = book.getTotalCopies();

        if (available == null || available < 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Invalid book stock information!"));
        }

        if (total != null && available >= total) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Stock limit reached! Please check book records."));
        }

        issue.setReturnDate(LocalDate.now());
        issue.setStatus("RETURNED");

        // CALCULATE FINAL FINE ON RETURN
        calculateFine(issue);

        issueRecordRepository.save(issue);

        book.setAvailableCopies(available + 1);

        bookRepository.save(book);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Book return confirmed successfully!",
                        "fineAmount",
                        issue.getFineAmount(),
                        "finePaid",
                        issue.isFinePaid()
                )
        );
    }


    // GET PENDING RETURN REQUESTS
    @GetMapping("/pending-returns")
    public List<IssueRecord> getPendingReturns() {

        return issueRecordRepository
                .findByStatus("RETURN_REQUESTED");
    }


    // GET OVERDUE BOOKS FOR ADMIN
    @GetMapping("/overdue")
    @Transactional
    public List<IssueRecord> getOverdueBooks() {

        List<IssueRecord> records =
                issueRecordRepository
                        .findByStatusInAndDueDateBefore(
                                ACTIVE_STATUSES,
                                LocalDate.now());

        for (IssueRecord issue : records) {

            calculateFine(issue);

        }

        return issueRecordRepository.saveAll(records);
    }


    // GET STUDENT'S FINE DETAILS
    @GetMapping("/my-fines/{studentId}")
    @Transactional
    public List<IssueRecord> getMyFines(
            @PathVariable Integer studentId) {

        List<IssueRecord> records =
                issueRecordRepository.findByStudentId(studentId);

        for (IssueRecord issue : records) {

            calculateFine(issue);

        }

        issueRecordRepository.saveAll(records);

        return records.stream()
                .filter(issue ->
                        issue.getFineAmount() != null
                        && issue.getFineAmount()
                                .compareTo(BigDecimal.ZERO) > 0)
                .toList();
    }


    // GET ALL UNPAID FINES FOR ADMIN
    @GetMapping("/unpaid-fines")
    public List<IssueRecord> getUnpaidFines() {

        return issueRecordRepository
                .findByFinePaidFalseAndFineAmountGreaterThan(
                        BigDecimal.ZERO);
    }


    // ADMIN MARKS FINE AS PAID
    @PutMapping("/pay-fine/{issueId}")
    @Transactional
    public ResponseEntity<?> payFine(
            @PathVariable Integer issueId) {

        IssueRecord issue = issueRecordRepository
                .findByIdForUpdate(issueId)
                .orElse(null);

        if (issue == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Issue record not found!"));
        }

        if (!"RETURNED".equals(issue.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Fine can only be paid after the book is returned!"));
        }

        if (issue.getFineAmount() == null
                || issue.getFineAmount()
                        .compareTo(BigDecimal.ZERO) <= 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "No fine is pending for this book!"));
        }

        if (issue.isFinePaid()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Fine has already been paid!"));
        }

        issue.setFinePaid(true);

        issueRecordRepository.save(issue);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Fine payment marked successfully!",
                        "fineAmount",
                        issue.getFineAmount(),
                        "finePaid",
                        true
                )
        );
    }
@GetMapping("/admin/fines")
public ResponseEntity<?> getAdminFineManagement() {

    List<IssueRecord> allRecords = issueRecordRepository.findAll();

    BigDecimal totalFine = BigDecimal.ZERO;
    BigDecimal paidFine = BigDecimal.ZERO;
    BigDecimal unpaidFine = BigDecimal.ZERO;

    List<Map<String, Object>> records = new ArrayList<>();

    for (IssueRecord record : allRecords) {

        BigDecimal amount = record.getFineAmount() == null
                ? BigDecimal.ZERO
                : record.getFineAmount();

        if (amount.compareTo(BigDecimal.ZERO) > 0) {

            totalFine = totalFine.add(amount);

            if (record.isFinePaid()) {
                paidFine = paidFine.add(amount);
            } else {
                unpaidFine = unpaidFine.add(amount);
            }

            records.add(Map.of(
                    "issueId", record.getIssueId(),
                    "studentId", record.getStudentId(),
                    "bookId", record.getBookId(),
                    "fineAmount", amount,
                    "finePaid", record.isFinePaid(),
                    "status", record.isFinePaid() ? "PAID" : "UNPAID"
            ));
        }
    }

    return ResponseEntity.ok(Map.of(
            "totalFine", totalFine,
            "paidFine", paidFine,
            "unpaidFine", unpaidFine,
            "records", records
    ));
}
}