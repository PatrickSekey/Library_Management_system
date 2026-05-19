package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Patron {
    private String id;
    private String name;
    private String email;
    private String phone;
    private LocalDateTime membershipDate;
    private List<String> borrowingHistory;  // List of Loan IDs
    private List<String> preferredGenres;
    private List<String> preferredAuthors;

    public Patron(String id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.membershipDate = LocalDateTime.now();
        this.borrowingHistory = new ArrayList<>();
        this.preferredGenres = new ArrayList<>();
        this.preferredAuthors = new ArrayList<>();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDateTime getMembershipDate() { return membershipDate; }
    public List<String> getBorrowingHistory() { return borrowingHistory; }
    public List<String> getPreferredGenres() { return preferredGenres; }
    public List<String> getPreferredAuthors() { return preferredAuthors; }

    public void addToBorrowingHistory(String loanId) {
        this.borrowingHistory.add(loanId);
    }

    public void addPreferredGenre(String genre) {
        if (!this.preferredGenres.contains(genre)) {
            this.preferredGenres.add(genre);
        }
    }

    public void addPreferredAuthor(String author) {
        if (!this.preferredAuthors.contains(author)) {
            this.preferredAuthors.add(author);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Patron patron = (Patron) o;
        return Objects.equals(id, patron.id) || Objects.equals(email, patron.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        return String.format("Patron{id='%s', name='%s', email='%s'}", id, name, email);
    }
}