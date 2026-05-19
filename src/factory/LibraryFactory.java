package factory;

import model.*;
import java.util.UUID;

public class LibraryFactory {

    public static Book createBook(String title, String author, String isbn,
                                  int publicationYear, String branchId) {
        String id = "BK-" + UUID.randomUUID().toString().substring(0, 8);
        return new Book(id, title, author, isbn, publicationYear, branchId);
    }

    public static Patron createPatron(String name, String email, String phone) {
        String id = "PT-" + UUID.randomUUID().toString().substring(0, 8);
        return new Patron(id, name, email, phone);
    }

    public static Branch createBranch(String name, String address, String phone) {
        String id = "BR-" + UUID.randomUUID().toString().substring(0, 8);
        return new Branch(id, name, address, phone);
    }

    public static Loan createLoan(String bookId, String patronId, String branchId) {
        String id = "LN-" + UUID.randomUUID().toString().substring(0, 8);
        return new Loan(id, bookId, patronId, branchId);
    }

    public static Reservation createReservation(String bookId, String patronId, String branchId) {
        String id = "RS-" + UUID.randomUUID().toString().substring(0, 8);
        return new Reservation(id, bookId, patronId, branchId);
    }
}