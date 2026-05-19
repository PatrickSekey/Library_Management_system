package service;

import model.Book;
import repository.BookRepository;
import java.util.List;
import java.util.stream.Collectors;

public class SearchService {
    private final BookRepository bookRepository;

    public SearchService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public List<Book> searchByTitle(String title) {
        return bookRepository.findAll().stream()
                .filter(book -> book.getTitle().toLowerCase().contains(title.toLowerCase()))
                .collect(Collectors.toList());
    }

    public List<Book> searchByAuthor(String author) {
        return bookRepository.findAll().stream()
                .filter(book -> book.getAuthor().toLowerCase().contains(author.toLowerCase()))
                .collect(Collectors.toList());
    }

    public List<Book> searchByIsbn(String isbn) {
        return bookRepository.findByIsbn(isbn)
                .map(List::of)
                .orElse(List.of());
    }

    public List<Book> searchByBranch(String branchId) {
        return bookRepository.findByBranch(branchId);
    }

    public List<Book> searchAvailableBooks() {
        return bookRepository.findAll().stream()
                .filter(book -> book.getStatus() == enums.BookStatus.AVAILABLE)
                .collect(Collectors.toList());
    }
}