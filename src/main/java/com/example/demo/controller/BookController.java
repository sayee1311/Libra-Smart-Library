package com.example.demo.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.entity.Book;
import com.example.demo.repository.BookRepository;

@RestController
@RequestMapping("/api/books")
@CrossOrigin
public class BookController {

    @Autowired
    private BookRepository bookRepository;

    // =====================================
    // EXISTING SEARCH FEATURES
    // =====================================

    // SEARCH BY CATEGORY
    @GetMapping("/category/{category}")
    public List<Book> getBooksByCategory(
            @PathVariable String category) {

        return bookRepository.findByCategoryIgnoreCase(category);
    }

    // SEARCH BY TITLE
    @GetMapping("/search/title/{title}")
    public List<Book> searchByTitle(
            @PathVariable String title) {

        return bookRepository.findByBookTitleContainingIgnoreCase(title);
    }

    // SEARCH BY AUTHOR
    @GetMapping("/search/author/{author}")
    public List<Book> searchByAuthor(
            @PathVariable String author) {

        return bookRepository.findByAuthorContainingIgnoreCase(author);
    }

    // SEARCH BY LIBRARY
    @GetMapping("/search/library/{libraryId}")
    public List<Book> searchByLibrary(
            @PathVariable Integer libraryId) {

        return bookRepository.findByLibraryId(libraryId);
    }

    // SEARCH BY TITLE OR AUTHOR
    @GetMapping("/search/{keyword}")
    public List<Book> searchBooks(
            @PathVariable String keyword) {

        return bookRepository
                .findByBookTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
                        keyword, keyword);
    }

    // =====================================
    // ADMIN: GET ALL BOOKS
    // =====================================

    @GetMapping("/admin/all")
    public List<Book> getAllBooks() {

        return bookRepository.findAll();
    }

    // =====================================
    // ADMIN: ADD BOOK
    // =====================================

    @PostMapping("/admin/add")
    public ResponseEntity<?> addBook(@RequestBody Book book) {

        if (book.getBookTitle() == null
                || book.getBookTitle().isBlank()
                || book.getAuthor() == null
                || book.getAuthor().isBlank()
                || book.getCategory() == null
                || book.getCategory().isBlank()
                || book.getLibraryId() == null
                || book.getTotalCopies() == null
                || book.getTotalCopies() <= 0) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", "Please enter valid book details!")
            );
        }

        book.setAvailableCopies(book.getTotalCopies());

        Book savedBook = bookRepository.save(book);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "message", "Book added successfully!",
                        "book", savedBook
                )
        );
    }

    // =====================================
    // ADMIN: UPDATE BOOK
    // =====================================

    @PutMapping("/admin/update/{bookId}")
    public ResponseEntity<?> updateBook(
            @PathVariable Integer bookId,
            @RequestBody Book updatedBook) {

        Book existingBook = bookRepository.findById(bookId)
                .orElse(null);

        if (existingBook == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of("message", "Book not found!")
            );
        }

        if (updatedBook.getBookTitle() == null
                || updatedBook.getBookTitle().isBlank()
                || updatedBook.getAuthor() == null
                || updatedBook.getAuthor().isBlank()
                || updatedBook.getCategory() == null
                || updatedBook.getCategory().isBlank()
                || updatedBook.getTotalCopies() == null
                || updatedBook.getTotalCopies() <= 0) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", "Please enter valid book details!")
            );
        }

        int borrowedCopies =
                existingBook.getTotalCopies()
                - existingBook.getAvailableCopies();

        if (updatedBook.getTotalCopies() < borrowedCopies) {
            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Total copies cannot be less than borrowed copies!")
            );
        }

        existingBook.setBookTitle(updatedBook.getBookTitle().trim());
        existingBook.setAuthor(updatedBook.getAuthor().trim());
        existingBook.setCategory(updatedBook.getCategory().trim());
        existingBook.setTotalCopies(updatedBook.getTotalCopies());

        existingBook.setAvailableCopies(
                updatedBook.getTotalCopies() - borrowedCopies
        );

        Book savedBook = bookRepository.save(existingBook);

        return ResponseEntity.ok(
                Map.of(
                        "message", "Book updated successfully!",
                        "book", savedBook
                )
        );
    }

    // =====================================
    // ADMIN: DELETE BOOK
    // =====================================

    @DeleteMapping("/admin/delete/{bookId}")
    public ResponseEntity<?> deleteBook(
            @PathVariable Integer bookId) {

        if (!bookRepository.existsById(bookId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of("message", "Book not found!")
            );
        }

        try {
            bookRepository.deleteById(bookId);

            return ResponseEntity.ok(
                    Map.of("message", "Book deleted successfully!")
            );

        } catch (DataIntegrityViolationException exception) {

            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("message",
                            "This book cannot be deleted because it has borrowing records!")
            );
        }
    }
}