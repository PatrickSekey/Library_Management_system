
package repository;

import model.Loan;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class LoanRepository {
    private final Map<String, Loan> loansById;
    private final Map<String, List<String>> loansByPatron;
    private final Map<String, List<String>> loansByBook;

    public LoanRepository() {
        this.loansById = new ConcurrentHashMap<>();
        this.loansByPatron = new ConcurrentHashMap<>();
        this.loansByBook = new ConcurrentHashMap<>();
    }

    public void save(Loan loan) {
        loansById.put(loan.getId(), loan);
        loansByPatron.computeIfAbsent(loan.getPatronId(), k -> new ArrayList<>())
                .add(loan.getId());
        loansByBook.computeIfAbsent(loan.getBookId(), k -> new ArrayList<>())
                .add(loan.getId());
    }

    public Optional<Loan> findById(String id) {
        return Optional.ofNullable(loansById.get(id));
    }

    public List<Loan> findByPatron(String patronId) {
        return loansByPatron.getOrDefault(patronId, new ArrayList<>())
                .stream()
                .map(loansById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public List<Loan> findByBook(String bookId) {
        return loansByBook.getOrDefault(bookId, new ArrayList<>())
                .stream()
                .map(loansById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public Optional<Loan> findActiveLoanByBook(String bookId) {
        return findByBook(bookId).stream()
                .filter(loan -> loan.getStatus() == enums.LoanStatus.ACTIVE)
                .findFirst();
    }

    public void update(Loan loan) {
        loansById.put(loan.getId(), loan);
    }

    public List<Loan> findAll() {
        return new ArrayList<>(loansById.values());
    }
}