package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.Book;

import jakarta.persistence.LockModeType;

public interface BookRepository extends JpaRepository<Book, Integer> {

    // SEARCH BY CATEGORY
    List<Book> findByCategoryIgnoreCase(String category);

    // SEARCH BY BOOK TITLE
    List<Book> findByBookTitleContainingIgnoreCase(String bookTitle);

    // SEARCH BY AUTHOR
    List<Book> findByAuthorContainingIgnoreCase(String author);

    // SEARCH BY LIBRARY
    List<Book> findByLibraryId(Integer libraryId);

    // SEARCH BY TITLE AND AUTHOR
    List<Book> findByBookTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(
            String title, String author);

    // LOCK BOOK DURING STOCK UPDATE
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.bookId = :bookId")
    Optional<Book> findByIdForUpdate(
            @Param("bookId") Integer bookId);
}