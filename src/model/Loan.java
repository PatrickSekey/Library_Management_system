package model;

import enums.LoanStatus;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class Loan {
    private String id;
    private String bookId;
    private String patronId;
    private String branchId;
    private LocalDateTime checkoutDate;
    private LocalDateTime dueDate;
    private LocalDateTime returnDate;
    private LoanStatus status;

    public Loan(String id, String bookId, String patronId, String branchId) {
        this.id = id;
        this.bookId = bookId;
        this.patronId = patronId;
        this.branchId = branchId;
        this.checkoutDate = LocalDateTime.now();
        this.dueDate = checkoutDate.plusDays(14);
        this.status = LoanStatus.ACTIVE;
    }

    // Existing getters
    public String getId() { return id; }
    public String getBookId() { return bookId; }
    public String getPatronId() { return patronId; }
    public String getBranchId() { return branchId; }
    public LocalDateTime getCheckoutDate() { return checkoutDate; }
    public LocalDateTime getDueDate() { return dueDate; }
    public LocalDateTime getReturnDate() { return returnDate; }
    public LoanStatus getStatus() { return status; }

    // Existing setters
    public void setReturnDate(LocalDateTime returnDate) {
        this.returnDate = returnDate;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    // NEW: Add setDueDate method
    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }

    public boolean isOverdue() {
        return status == LoanStatus.ACTIVE && LocalDateTime.now().isAfter(dueDate);
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return String.format("Loan{id='%s', bookId='%s', patronId='%s', dueDate=%s, status=%s}",
                id, bookId, patronId,
                dueDate != null ? dueDate.format(formatter) : "null",
                status);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Loan loan = (Loan) o;
        return Objects.equals(id, loan.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}