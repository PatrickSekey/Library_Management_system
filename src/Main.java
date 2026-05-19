import factory.LibraryFactory;
import model.*;
import service.*;
import repository.*;
import exception.LibraryException;
import strategy.GenreBasedStrategy;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Logger;

public class Main {
    private static final Logger logger = Logger.getLogger(Main.class.getName());
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║           LIBRARY MANAGEMENT SYSTEM - ENHANCED EDITION       ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝\n");

        // Initialize all repositories
        BookRepository bookRepository = new BookRepository();
        PatronRepository patronRepository = new PatronRepository();
        LoanRepository loanRepository = new LoanRepository();
        BranchRepository branchRepository = new BranchRepository();

        // Initialize services
        LibraryService libraryService = new LibraryService(
                bookRepository, patronRepository, loanRepository, branchRepository
        );
        SearchService searchService = new SearchService(bookRepository);
        RecommendationService recommendationService = new RecommendationService(bookRepository);

        // Get references to services from LibraryService (or they will be initialized internally)
        // The LibraryService already initializes these internally, so we don't need separate instances

        try {
            // ==================== SETUP PHASE ====================
            System.out.println("📚 PHASE 1: Library Setup");
            System.out.println("─".repeat(50));

            // Create branches
            System.out.println("\n🏛️ Creating Branches...");
            Branch downtown = LibraryFactory.createBranch("Downtown Library", "123 Main St", "555-0101");
            Branch northside = LibraryFactory.createBranch("Northside Library", "456 Oak Ave", "555-0102");
            Branch westside = LibraryFactory.createBranch("Westside Library", "789 Pine Blvd", "555-0103");

            branchRepository.save(downtown);
            branchRepository.save(northside);
            branchRepository.save(westside);

            System.out.println("✓ Created: " + downtown);
            System.out.println("✓ Created: " + northside);
            System.out.println("✓ Created: " + westside);

            // Add books
            System.out.println("\n📖 Adding Books to Inventory...");

            Book book1 = libraryService.addBook(
                    "The Great Gatsby", "F. Scott Fitzgerald", "978-0-7432-7356-5",
                    1925, downtown.getId()
            );
            Book book2 = libraryService.addBook(
                    "To Kill a Mockingbird", "Harper Lee", "978-0-06-112008-4",
                    1960, downtown.getId()
            );
            Book book3 = libraryService.addBook(
                    "1984", "George Orwell", "978-0-452-28423-4",
                    1949, northside.getId()
            );
            Book book4 = libraryService.addBook(
                    "Pride and Prejudice", "Jane Austen", "978-0-14-143951-8",
                    1813, downtown.getId()
            );
            Book book5 = libraryService.addBook(
                    "The Catcher in the Rye", "J.D. Salinger", "978-0-316-76948-0",
                    1951, downtown.getId()
            );
            Book book6 = libraryService.addBook(
                    "Moby Dick", "Herman Melville", "978-0-14-243724-7",
                    1851, downtown.getId()
            );
            Book book7 = libraryService.addBook(
                    "Animal Farm", "George Orwell", "978-0-452-28424-1",
                    1945, northside.getId()
            );
            Book book8 = libraryService.addBook(
                    "Brave New World", "Aldous Huxley", "978-0-06-085052-4",
                    1932, northside.getId()
            );
            Book book9 = libraryService.addBook(
                    "The Hobbit", "J.R.R. Tolkien", "978-0-547-92822-7",
                    1937, westside.getId()
            );
            Book book10 = libraryService.addBook(
                    "Fahrenheit 451", "Ray Bradbury", "978-0-451-52893-5",
                    1953, westside.getId()
            );

            System.out.println("✓ Added " + bookRepository.findAll().size() + " books to inventory");

            // Add patrons
            System.out.println("\n👥 Registering Patrons...");

            Patron patron1 = libraryService.addPatron(
                    "John Doe", "john.doe@email.com", "555-1001"
            );
            Patron patron2 = libraryService.addPatron(
                    "Jane Smith", "jane.smith@email.com", "555-1002"
            );
            Patron patron3 = libraryService.addPatron(
                    "Bob Johnson", "bob.johnson@email.com", "555-1003"
            );
            Patron patron4 = libraryService.addPatron(
                    "Alice Williams", "alice.williams@email.com", "555-1004"
            );

            // Set preferences
            patron1.addPreferredAuthor("George Orwell");
            patron1.addPreferredAuthor("Harper Lee");
            patron1.addPreferredGenre("Dystopian");

            patron2.addPreferredGenre("Classic Literature");
            patron2.addPreferredAuthor("Jane Austen");
            patron2.addPreferredAuthor("F. Scott Fitzgerald");

            patron3.addPreferredAuthor("J.R.R. Tolkien");
            patron3.addPreferredGenre("Fantasy");

            patron4.addPreferredGenre("Science Fiction");
            patron4.addPreferredAuthor("Ray Bradbury");
            patron4.addPreferredAuthor("Aldous Huxley");

            patronRepository.update(patron1);
            patronRepository.update(patron2);
            patronRepository.update(patron3);
            patronRepository.update(patron4);

            System.out.println("✓ Registered " + patronRepository.findAll().size() + " patrons");

            // ==================== SEARCH & DISCOVERY ====================
            System.out.println("\n🔍 PHASE 2: Search & Discovery");
            System.out.println("─".repeat(50));

            System.out.println("\n📌 Search by Author 'George Orwell':");
            searchService.searchByAuthor("George Orwell").forEach(book ->
                    System.out.println("   • " + book.getTitle() + " (" + book.getPublicationYear() + ")")
            );

            System.out.println("\n📌 Search by Title 'The Great Gatsby':");
            searchService.searchByTitle("Gatsby").forEach(book ->
                    System.out.println("   • " + book.getTitle() + " by " + book.getAuthor())
            );

            System.out.println("\n📌 Search by ISBN:");
            searchService.searchByIsbn("978-0-452-28423-4").forEach(book ->
                    System.out.println("   • Found: " + book.getTitle())
            );

            System.out.println("\n📌 Available Books at Downtown Branch:");
            libraryService.getAvailableBooks(downtown.getId()).forEach(book ->
                    System.out.println("   • " + book.getTitle() + " (Available)")
            );

            // ==================== CHECKOUT PROCESS ====================
            System.out.println("\n📋 PHASE 3: Checkout Process");
            System.out.println("─".repeat(50));

            System.out.println("\n✅ John Doe checking out '1984':");
            Loan loan1 = libraryService.checkoutBook(book3.getId(), patron1.getId(), northside.getId());
            System.out.println("   ✓ Checked out successfully");
            System.out.println("   ✓ Due date: " + loan1.getDueDate().format(DATE_FORMATTER));

            System.out.println("\n✅ Jane Smith checking out 'Pride and Prejudice':");
            Loan loan2 = libraryService.checkoutBook(book4.getId(), patron2.getId(), downtown.getId());
            System.out.println("   ✓ Checked out successfully");

            System.out.println("\n✅ Bob Johnson checking out 'The Hobbit':");
            Loan loan3 = libraryService.checkoutBook(book9.getId(), patron3.getId(), westside.getId());
            System.out.println("   ✓ Checked out successfully");

            // Try to checkout already borrowed book (should fail)
            System.out.println("\n❌ Attempting to checkout already borrowed book:");
            try {
                libraryService.checkoutBook(book3.getId(), patron2.getId(), northside.getId());
            } catch (LibraryException e) {
                System.out.println("   ✗ Expected error: " + e.getMessage());
            }

            // ==================== RESERVATION SYSTEM ====================
            System.out.println("\n📝 PHASE 4: Reservation System");
            System.out.println("─".repeat(50));

            System.out.println("\n🔖 Jane Smith reserving '1984':");
            libraryService.reserveBook(book3.getId(), patron2.getId(), northside.getId());
            System.out.println("   ✓ Reservation created");

            System.out.println("\n🔖 Alice Williams also reserving '1984':");
            libraryService.reserveBook(book3.getId(), patron4.getId(), northside.getId());
            System.out.println("   ✓ Reservation created");

            // Check reservation position
            int position1 = libraryService.getReservationPosition(book3.getId(), patron2.getId());
            int position2 = libraryService.getReservationPosition(book3.getId(), patron4.getId());
            System.out.println("\n📊 Reservation Queue Status:");
            System.out.println("   • Jane Smith is #" + position1 + " in line");
            System.out.println("   • Alice Williams is #" + position2 + " in line");

            // Get estimated wait time
            long waitDays = libraryService.getEstimatedWaitTime(book3.getId(), patron4.getId());
            System.out.println("   • Estimated wait time for Alice Williams: " + waitDays + " days");

            // Register for availability notification
            System.out.println("\n🔔 Registering for availability notifications:");
            libraryService.registerForAvailability(book5.getId(), patron1.getId());
            System.out.println("   ✓ John Doe will be notified when 'The Catcher in the Rye' becomes available");

            // ==================== RETURN PROCESS ====================
            System.out.println("\n🔄 PHASE 5: Return Process & Notifications");
            System.out.println("─".repeat(50));

            System.out.println("\n📚 John Doe returning '1984':");
            double fine = libraryService.returnBook(book3.getId(), patron1.getId());
            System.out.println("   ✓ Book returned");
            if (fine > 0) {
                System.out.println("   ⚠ Late fine: $" + String.format("%.2f", fine));
            }
            System.out.println("   📧 Notification sent to next patron in queue (Jane Smith)");

            // Now patron2 can pick up the reserved book
            System.out.println("\n📚 Jane Smith picking up reserved book:");
            Loan loan4 = libraryService.checkoutBook(book3.getId(), patron2.getId(), northside.getId());
            System.out.println("   ✓ Reserved book checked out successfully");

            // ==================== BOOK TRANSFERS ====================
            System.out.println("\n🚚 PHASE 6: Inter-Branch Book Transfers");
            System.out.println("─".repeat(50));

            System.out.println("\n📦 Transferring 'The Great Gatsby' from Downtown to Northside:");
            System.out.println("   • From: " + downtown.getName());
            System.out.println("   • To: " + northside.getName());
            libraryService.transferBook(book1.getId(), downtown.getId(), northside.getId());
            System.out.println("   ✓ Transfer completed successfully");

            // Verify transfer
            Book transferredBook = bookRepository.findById(book1.getId()).get();
            System.out.println("   ✓ Book now at: " + transferredBook.getBranchId());

            // ==================== RECOMMENDATION SYSTEM ====================
            System.out.println("\n🎯 PHASE 7: Personalized Recommendations");
            System.out.println("─".repeat(50));

            System.out.println("\n📖 Recommendations for John Doe (Dystopian fan):");
            List<Book> recs1 = libraryService.getRecommendations(patron1.getId());
            if (recs1.isEmpty()) {
                System.out.println("   • No recommendations available at this time");
            } else {
                recs1.forEach(book -> System.out.println("   • " + book.getTitle() + " by " + book.getAuthor()));
            }

            System.out.println("\n📖 Recommendations for Jane Smith (Classic Literature fan):");
            List<Book> recs2 = libraryService.getRecommendations(patron2.getId());
            if (recs2.isEmpty()) {
                System.out.println("   • No recommendations available at this time");
            } else {
                recs2.forEach(book -> System.out.println("   • " + book.getTitle() + " by " + book.getAuthor()));
            }

            // Change recommendation strategy
            System.out.println("\n🔄 Changing recommendation strategy to Genre-Based for Jane Smith:");
            recommendationService.setRecommendationStrategy(new GenreBasedStrategy());
            List<Book> recs3 = libraryService.getRecommendations(patron2.getId());
            System.out.println("   New recommendations:");
            if (recs3.isEmpty()) {
                System.out.println("   • No recommendations available");
            } else {
                recs3.forEach(book -> System.out.println("   • " + book.getTitle()));
            }

            // ==================== BORROWING HISTORY ====================
            System.out.println("\n📜 PHASE 8: Borrowing History");
            System.out.println("─".repeat(50));

            System.out.println("\n📚 John Doe's Borrowing History:");
            List<Loan> patron1History = libraryService.getPatronBorrowingHistory(patron1.getId());
            if (patron1History.isEmpty()) {
                System.out.println("   • No borrowing history");
            } else {
                patron1History.forEach(loan -> {
                    Book book = bookRepository.findById(loan.getBookId()).orElse(null);
                    if (book != null) {
                        System.out.println("   • " + book.getTitle() + " - " +
                                loan.getCheckoutDate().format(DATE_FORMATTER) +
                                " (" + loan.getStatus() + ")");
                    }
                });
            }

            System.out.println("\n📚 Jane Smith's Borrowing History:");
            List<Loan> patron2History = libraryService.getPatronBorrowingHistory(patron2.getId());
            if (patron2History.isEmpty()) {
                System.out.println("   • No borrowing history");
            } else {
                patron2History.forEach(loan -> {
                    Book book = bookRepository.findById(loan.getBookId()).orElse(null);
                    if (book != null) {
                        System.out.println("   • " + book.getTitle() + " - " +
                                loan.getCheckoutDate().format(DATE_FORMATTER) +
                                " (" + loan.getStatus() + ")");
                    }
                });
            }

            // ==================== CURRENT LOANS ====================
            System.out.println("\n📖 PHASE 9: Current Active Loans");
            System.out.println("─".repeat(50));

            System.out.println("\n📚 Jane Smith's Current Loans:");
            List<Loan> currentLoans = libraryService.getPatronCurrentLoans(patron2.getId());
            if (currentLoans.isEmpty()) {
                System.out.println("   • No active loans");
            } else {
                currentLoans.forEach(loan -> {
                    Book book = bookRepository.findById(loan.getBookId()).orElse(null);
                    if (book != null) {
                        System.out.println("   • " + book.getTitle() + " - Due: " +
                                loan.getDueDate().format(DATE_FORMATTER));
                    }
                });
            }

            // ==================== BOOK RENEWAL ====================
            System.out.println("\n🔄 PHASE 10: Book Renewal");
            System.out.println("─".repeat(50));

            System.out.println("\n📚 Renewing book for Jane Smith:");
            try {
                libraryService.renewBookLoan(loan4.getId());
                System.out.println("   ✓ Book renewed successfully");

                Loan renewedLoan = loanRepository.findById(loan4.getId()).get();
                System.out.println("   ✓ New due date: " + renewedLoan.getDueDate().format(DATE_FORMATTER));
            } catch (LibraryException e) {
                System.out.println("   ✗ Renewal failed: " + e.getMessage());
            }

            // ==================== SYSTEM STATISTICS ====================
            System.out.println("\n📊 PHASE 11: System Statistics");
            System.out.println("─".repeat(50));

            LibraryService.LibraryStatistics stats = libraryService.getStatistics();
            System.out.println("\n📈 Library Overview:");
            System.out.println("   • Total Books: " + stats.getTotalBooks());
            System.out.println("   • Total Patrons: " + stats.getTotalPatrons());
            System.out.println("   • Total Loans Processed: " + stats.getTotalLoans());
            System.out.println("   • Active Loans: " + stats.getActiveLoans());
            System.out.println("   • Reservation Stats: " + stats.getReservationStats());

            // ==================== ADVANCED SEARCH ====================
            System.out.println("\n🔎 PHASE 12: Advanced Search");
            System.out.println("─".repeat(50));

            System.out.println("\n📌 Search for books containing 'war' (any field):");
            List<Book> advancedSearch = libraryService.searchBooks("war", LibraryService.SearchType.ALL);
            if (advancedSearch.isEmpty()) {
                System.out.println("   • No books found");
            } else {
                advancedSearch.forEach(book -> System.out.println("   • " + book.getTitle() + " by " + book.getAuthor()));
            }

            System.out.println("\n📌 Available books across all branches:");
            List<Book> allAvailable = searchService.searchAvailableBooks();
            System.out.println("   • Total available: " + allAvailable.size());
            allAvailable.stream().limit(5).forEach(book ->
                    System.out.println("   • " + book.getTitle() + " (Branch: " + book.getBranchId() + ")")
            );

            // ==================== DEMO COMPLETE ====================
            System.out.println("\n╔══════════════════════════════════════════════════════════════╗");
            System.out.println("║                    DEMO COMPLETED SUCCESSFULLY               ║");
            System.out.println("╚══════════════════════════════════════════════════════════════╝");

            System.out.println("\n📋 Summary of Operations Performed:");
            System.out.println("   ✓ Added " + bookRepository.findAll().size() + " books across 3 branches");
            System.out.println("   ✓ Registered " + patronRepository.findAll().size() + " patrons");
            System.out.println("   ✓ Processed " + loanRepository.findAll().size() + " checkouts");
            System.out.println("   ✓ Completed inter-branch transfers");
            System.out.println("   ✓ Generated personalized recommendations");
            System.out.println("   ✓ Processed book renewals");
            System.out.println("   ✓ Sent notifications for available books");

            System.out.println("\n💡 Feature Highlights Demonstrated:");
            System.out.println("   • Multi-branch support with book transfers");
            System.out.println("   • Reservation queue management");
            System.out.println("   • Personalized recommendation engine");
            System.out.println("   • Real-time availability notifications");
            System.out.println("   • Strategy pattern for recommendations");
            System.out.println("   • Observer pattern for notifications");
            System.out.println("   • Factory pattern for object creation");

            System.out.println("\n👋 Thank you for using the Library Management System!\n");

            // Graceful shutdown
            libraryService.shutdown();

        } catch (LibraryException e) {
            logger.severe("Error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            logger.severe("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}