package repository;

import model.Book;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class BookRepository {
    private final Map<String, Book> booksById;
    private final Map<String, Set<String>> booksByBranch;

    public BookRepository() {
        this.booksById = new ConcurrentHashMap<>();
        this.booksByBranch = new ConcurrentHashMap<>();
    }

    public void save(Book book) {
        booksById.put(book.getId(), book);
        booksByBranch.computeIfAbsent(book.getBranchId(), k -> new HashSet<>())
                .add(book.getId());
    }

    public Optional<Book> findById(String id) {
        return Optional.ofNullable(booksById.get(id));
    }

    public Optional<Book> findByIsbn(String isbn) {
        return booksById.values().stream()
                .filter(book -> book.getIsbn().equals(isbn))
                .findFirst();
    }

    public List<Book> findAll() {
        return new ArrayList<>(booksById.values());
    }

    public List<Book> findByBranch(String branchId) {
        Set<String> bookIds = booksByBranch.getOrDefault(branchId, new HashSet<>());
        return bookIds.stream()
                .map(booksById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public void delete(String id) {
        Book book = booksById.remove(id);
        if (book != null) {
            Set<String> branchBooks = booksByBranch.get(book.getBranchId());
            if (branchBooks != null) {
                branchBooks.remove(id);
            }
        }
    }

    public boolean exists(String id) {
        return booksById.containsKey(id);
    }

    public void updateBookBranch(String bookId, String newBranchId) {
        Book book = booksById.get(bookId);
        if (book != null) {
            // Remove from old branch
            Set<String> oldBranchBooks = booksByBranch.get(book.getBranchId());
            if (oldBranchBooks != null) {
                oldBranchBooks.remove(bookId);
            }

            // Add to new branch
            book.setBranchId(newBranchId);
            booksByBranch.computeIfAbsent(newBranchId, k -> new HashSet<>())
                    .add(bookId);
        }
    }
}