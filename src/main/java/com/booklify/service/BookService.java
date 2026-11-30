package com.booklify.service;

import com.booklify.domain.Book;
import com.booklify.repository.BookRepository;
import com.booklify.repository.OrderItemRepository;
import com.booklify.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class BookService implements IBookService {
    @Autowired
    private BookRepository bookRepo;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    // Thrown when a book is still referenced by orders; controllers answer 409 with this message
    public static final String BOOK_IN_ORDERS = "This book is part of existing orders and cannot be deleted";

    @Override
    public Book save(Book entity) {
        return bookRepo.save(entity);
    }

    @Override
    public Book findById(Long id) {
        Optional<Book> optional = bookRepo.findById(id);
        return optional.orElse(null);
    }

    @Override
    public Book update(Book entity) {
        return bookRepo.save(entity);
    }

    // Reviews of the book go with it; a book in any order is kept so order history stays intact
    @Override
    @Transactional
    public boolean deleteById(Long aLong) {
        if (!bookRepo.existsById(aLong)) {
            return false;
        }
        if (!orderItemRepository.findByBook_BookID(aLong).isEmpty()) {
            throw new IllegalStateException(BOOK_IN_ORDERS);
        }
        reviewRepository.deleteAll(reviewRepository.findByBook_BookID(aLong));
        bookRepo.deleteById(aLong);
        return true;
    }

    @Override
    public List<Book> getAll() {
        return bookRepo.findAll();
    }

    @Override
    @Transactional
    public void deleteAll() {
        if (orderItemRepository.count() > 0) {
            throw new IllegalStateException(BOOK_IN_ORDERS);
        }
        reviewRepository.deleteAll();
        bookRepo.deleteAll();
    }

    @Override
    public List<Book> findByIsbn(String isbn) {
        return bookRepo.findByIsbn(isbn);
    }

    @Override
    public List<Book> findByTitleContainingIgnoreCase(String title) {
        return bookRepo.findByTitleContainingIgnoreCase(title);
    }

    @Override
    public List<Book> findByAuthor(String author) {
        return bookRepo.findByAuthor(author);
    }
}
