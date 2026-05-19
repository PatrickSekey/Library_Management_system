package model;

import java.util.HashSet;
import java.util.Set;

public class Branch {
    private String id;
    private String name;
    private String address;
    private String phone;
    private Set<String> bookIds;
    private Set<String> patronIds;

    public Branch(String id, String name, String address, String phone) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.bookIds = new HashSet<>();
        this.patronIds = new HashSet<>();
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Set<String> getBookIds() { return bookIds; }
    public Set<String> getPatronIds() { return patronIds; }

    public void addBook(String bookId) {
        this.bookIds.add(bookId);
    }

    public void removeBook(String bookId) {
        this.bookIds.remove(bookId);
    }

    public void addPatron(String patronId) {
        this.patronIds.add(patronId);
    }

    public void removePatron(String patronId) {
        this.patronIds.remove(patronId);
    }

    @Override
    public String toString() {
        return String.format("Branch{id='%s', name='%s', address='%s'}", id, name, address);
    }
}