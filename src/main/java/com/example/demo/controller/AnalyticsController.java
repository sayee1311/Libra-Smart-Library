package com.example.demo.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Book;
import com.example.demo.entity.BorrowRequest;
import com.example.demo.entity.IssueRecord;
import com.example.demo.entity.Library;
import com.example.demo.entity.Student;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.BorrowRequestRepository;
import com.example.demo.repository.IssueRecordRepository;
import com.example.demo.repository.LibraryRepository;
import com.example.demo.repository.StudentRepository;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private IssueRecordRepository issueRecordRepository;

    @Autowired
    private BorrowRequestRepository borrowRequestRepository;

    @Autowired
    private LibraryRepository libraryRepository;


    // DASHBOARD SUMMARY
    @GetMapping("/summary")
    public Map<String, Object> getSummary() {

        List<Book> books = bookRepository.findAll();
        List<Student> students = studentRepository.findAll();
        List<IssueRecord> issues = issueRecordRepository.findAll();
        List<BorrowRequest> requests =
                borrowRequestRepository.findAll();

        int totalBooks = 0;
        int availableBooks = 0;

        for (Book book : books) {

            totalBooks += book.getTotalCopies() == null
                    ? 0 : book.getTotalCopies();

            availableBooks += book.getAvailableCopies() == null
                    ? 0 : book.getAvailableCopies();
        }

        long currentlyIssued = issues.stream()
                .filter(i ->
                        "ISSUED".equals(i.getStatus())
                        || "RETURN_REQUESTED".equals(i.getStatus()))
                .count();

        long returnedBooks = issues.stream()
                .filter(i -> "RETURNED".equals(i.getStatus()))
                .count();

        long pendingRequests = requests.stream()
                .filter(r -> "PENDING".equals(r.getStatus()))
                .count();

        long overdueBooks = issues.stream()
                .filter(i ->
                        ("ISSUED".equals(i.getStatus())
                        || "RETURN_REQUESTED".equals(i.getStatus()))
                        && i.getDueDate() != null
                        && i.getDueDate().isBefore(LocalDate.now()))
                .count();

        BigDecimal unpaidFine = BigDecimal.ZERO;

        for (IssueRecord issue : issues) {

            if (!issue.isFinePaid()) {

                unpaidFine = unpaidFine.add(
                        calculateCurrentFine(issue)
                );
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalBooks", totalBooks);
        result.put("availableBooks", availableBooks);
        result.put("totalBookTitles", books.size());
        result.put("totalStudents", students.size());
        result.put("currentlyIssued", currentlyIssued);
        result.put("returnedBooks", returnedBooks);
        result.put("totalBorrowings", issues.size());
        result.put("pendingRequests", pendingRequests);
        result.put("overdueBooks", overdueBooks);
        result.put("unpaidFine", unpaidFine);

        return result;
    }


    // CALCULATE CURRENT FINE
    private BigDecimal calculateCurrentFine(IssueRecord issue) {

        if (issue.getDueDate() == null) {
            return BigDecimal.ZERO;
        }

        LocalDate calculationDate;

        if ("RETURNED".equals(issue.getStatus())) {

            calculationDate = issue.getReturnDate();

            if (calculationDate == null) {
                return BigDecimal.ZERO;
            }

        } else if ("ISSUED".equals(issue.getStatus())
                || "RETURN_REQUESTED".equals(issue.getStatus())) {

            calculationDate = LocalDate.now();

        } else {

            return BigDecimal.ZERO;
        }

        long overdueDays = java.time.temporal.ChronoUnit.DAYS
                .between(issue.getDueDate(), calculationDate);

        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal("10.00")
                .multiply(BigDecimal.valueOf(overdueDays));
    }


    // MOST BORROWED BOOKS
    @GetMapping("/top-books")
    public List<Map<String, Object>> getTopBooks() {

        List<Book> books = bookRepository.findAll();
        List<IssueRecord> issues =
                issueRecordRepository.findAll();

        Map<Integer, Long> counts = new HashMap<>();

        for (IssueRecord issue : issues) {

            counts.merge(
                    issue.getBookId(),
                    1L,
                    Long::sum
            );
        }

        List<Map<String, Object>> result = new ArrayList<>();

        for (Book book : books) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("bookId", book.getBookId());
            item.put("bookTitle", book.getBookTitle());
            item.put("author", book.getAuthor());
            item.put("category", book.getCategory());

            item.put(
                    "borrowCount",
                    counts.getOrDefault(book.getBookId(), 0L)
            );

            result.add(item);
        }

        result.sort(
                Comparator.comparingLong(
                        item -> -((Number) item.get("borrowCount"))
                                .longValue()
                )
        );

        return result.stream()
                .limit(5)
                .toList();
    }


    // MOST ACTIVE STUDENTS
    @GetMapping("/top-students")
    public List<Map<String, Object>> getTopStudents() {

        List<Student> students = studentRepository.findAll();

        List<IssueRecord> issues =
                issueRecordRepository.findAll();

        Map<Integer, Long> counts = new HashMap<>();

        for (IssueRecord issue : issues) {

            counts.merge(
                    issue.getStudentId(),
                    1L,
                    Long::sum
            );
        }

        List<Map<String, Object>> result = new ArrayList<>();

        for (Student student : students) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("studentId", student.getStudentId());
            item.put("studentName", student.getStudentName());
            item.put("department", student.getDepartment());

            item.put(
                    "borrowCount",
                    counts.getOrDefault(student.getStudentId(), 0L)
            );

            result.add(item);
        }

        result.sort(
                Comparator.comparingLong(
                        item -> -((Number) item.get("borrowCount"))
                                .longValue()
                )
        );

        return result.stream()
                .limit(5)
                .toList();
    }


    // MONTHLY BORROWING STATISTICS
    @GetMapping("/monthly")
    public List<Map<String, Object>> getMonthlyStatistics() {

        List<IssueRecord> issues =
                issueRecordRepository.findAll();

        List<Map<String, Object>> result = new ArrayList<>();

        YearMonth currentMonth = YearMonth.now();

        for (int i = 5; i >= 0; i--) {

            YearMonth month = currentMonth.minusMonths(i);

            long count = issues.stream()
                    .filter(issue ->
                            issue.getIssueDate() != null
                            && YearMonth.from(issue.getIssueDate())
                                    .equals(month))
                    .count();

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("month", month.toString());
            item.put("borrowCount", count);

            result.add(item);
        }

        return result;
    }


    // LIBRARY-WISE ANALYTICS
    @GetMapping("/libraries")
    public List<Map<String, Object>> getLibraryStatistics() {

        List<Library> libraries = libraryRepository.findAll();
        List<Book> books = bookRepository.findAll();

        List<IssueRecord> issues =
                issueRecordRepository.findAll();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Library library : libraries) {

            long bookTitles = books.stream()
                    .filter(book ->
                            library.getLibraryId()
                                    .equals(book.getLibraryId()))
                    .count();

            long totalCopies = books.stream()
                    .filter(book ->
                            library.getLibraryId()
                                    .equals(book.getLibraryId()))
                    .mapToLong(book ->
                            book.getTotalCopies() == null
                                    ? 0 : book.getTotalCopies())
                    .sum();

            long borrowingCount = issues.stream()
                    .filter(issue ->
                            books.stream().anyMatch(book ->
                                    library.getLibraryId()
                                            .equals(book.getLibraryId())
                                    && book.getBookId()
                                            .equals(issue.getBookId())))
                    .count();

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("libraryId", library.getLibraryId());
            item.put("libraryName", library.getLibraryName());
            item.put("address", library.getAddress());
            item.put("bookTitles", bookTitles);
            item.put("totalCopies", totalCopies);
            item.put("borrowingCount", borrowingCount);

            result.add(item);
        }

        return result;
    }


    // EXPORT ANALYTICS AS CSV
    @GetMapping(
            value = "/export.csv",
            produces = "text/csv"
    )
    public ResponseEntity<String> exportAnalytics() {

        List<Map<String, Object>> libraries =
                getLibraryStatistics();

        StringBuilder csv = new StringBuilder();

        csv.append("Library ID,Library Name,Address,")
                .append("Book Titles,Total Copies,Borrowings\n");

        for (Map<String, Object> library : libraries) {

            csv.append(csvValue(library.get("libraryId")))
                    .append(",")
                    .append(csvValue(library.get("libraryName")))
                    .append(",")
                    .append(csvValue(library.get("address")))
                    .append(",")
                    .append(csvValue(library.get("bookTitles")))
                    .append(",")
                    .append(csvValue(library.get("totalCopies")))
                    .append(",")
                    .append(csvValue(library.get("borrowingCount")))
                    .append("\n");
        }

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(
                MediaType.parseMediaType("text/csv")
        );

        headers.set(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=libra_library_analytics.csv"
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(csv.toString());
    }


    // CSV VALUE FORMATTING
    private String csvValue(Object value) {

        if (value == null) {
            return "";
        }

        String text = value.toString()
                .replace("\"", "\"\"");

        return "\"" + text + "\"";
    }

}