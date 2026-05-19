package service;

import model.*;
import enums.BookStatus;
import enums.LoanStatus;
import exception.LibraryException;
import repository.*;
import factory.LibraryFactory;
import observer.PatronNotifier;
import observer.BookAvailabilityObserver;
import service.NotificationService.NotificationType;
import service.NotificationService.Priority;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Core Library Service handling all library operations including:
 * - Book and Patron Management
 * - Checkout and Return processes
 * - Reservation management
 * - Book transfers between branches
 * - Notification handling
 */
public class LibraryService {
    private static final Logger logger = Logger.getLogger(LibraryService.class.getName());

    // Repositories
    private final BookRepository bookRepository;
    private final PatronRepository patronRepository;
    private final LoanRepository loanRepository;
    private final BranchRepository branchRepository;

    // Services
    private NotificationService notificationService;
    private ReservationService reservationService;
    private SearchService searchService;
    private RecommendationService recommendationService;

    // Observers and tracking
    private final Map<String, List<PatronNotifier>> bookObservers;
    private final Map<String, List<Reservation>> reservations;
    private final Map<String, List<BookAvailabilityObserver>> availabilityObservers;
    private final Map<String, List<String>> patronBorrowingHistory;

    // Configuration
    private static final int MAX_LOANS_PER_PATRON = 5;
    private static final int LOAN_PERIOD_DAYS = 14;
    private static final double LATE_FEE_PER_DAY = 0.50;

    public LibraryService(BookRepository bookRepository,
                          PatronRepository patronRepository,
                          LoanRepository loanRepository,
                          BranchRepository branchRepository) {
        this.bookRepository = bookRepository;
        this.patronRepository = patronRepository;
        this.loanRepository = loanRepository;
        this.branchRepository = branchRepository;
        this.bookObservers = new ConcurrentHashMap<>();
        this.reservations = new ConcurrentHashMap<>();
        this.availabilityObservers = new ConcurrentHashMap<>();
        this.patronBorrowingHistory = new ConcurrentHashMap<>();

        // Initialize services
        this.notificationService = new NotificationService();
        this.reservationService = new ReservationService(
                bookRepository, patronRepository, loanRepository, notificationService
        );
        this.searchService = new SearchService(bookRepository);
        this.recommendationService = new RecommendationService(bookRepository);

        // Start overdue checker
        startOverdueChecker();

        logger.info("LibraryService fully initialized with all sub-services");
    }

    // ==================== BOOK MANAGEMENT ====================

    /**
     * Adds a new book to the library
     */
    public Book addBook(String title, String author, String isbn,
                        int publicationYear, String branchId) throws LibraryException {

        // Validate branch exists
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new LibraryException("Branch not found: " + branchId));

        // Check for duplicate ISBN
        if (bookRepository.findByIsbn(isbn).isPresent()) {
            throw new LibraryException("Book with ISBN " + isbn + " already exists");
        }

        Book book = LibraryFactory.createBook(title, author, isbn, publicationYear, branchId);
        bookRepository.save(book);
        branch.addBook(book.getId());
        branchRepository.save(branch);

        // Log instead of sending notification with null patron
        logger.info(String.format("New book added: '%s' by %s to %s branch", title, author, branch.getName()));

        return book;
    }

    /**
     * Updates existing book information
     */
    public void updateBook(String bookId, String title, String author,
                           Integer publicationYear) throws LibraryException {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));

        boolean changed = false;
        if (title != null && !title.equals(book.getTitle())) {
            book.setTitle(title);
            changed = true;
        }
        if (author != null && !author.equals(book.getAuthor())) {
            book.setAuthor(author);
            changed = true;
        }
        if (publicationYear != null && publicationYear != book.getPublicationYear()) {
            book.setPublicationYear(publicationYear);
            changed = true;
        }

        if (changed) {
            book.setUpdatedAt(LocalDateTime.now());
            bookRepository.save(book);
            logger.info("Book updated: " + book);

            // Notify observers about book update
            notifyBookUpdate(book);
        }
    }

    /**
     * Removes a book from the library
     */
    public void removeBook(String bookId) throws LibraryException {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));

        if (book.getStatus() == BookStatus.BORROWED) {
            throw new LibraryException("Cannot remove borrowed book: " + bookId);
        }

        // Check for active reservations
        if (reservationService.hasActiveReservations(bookId)) {
            throw new LibraryException("Cannot remove book with active reservations: " + bookId);
        }

        // Remove from branch
        Branch branch = branchRepository.findById(book.getBranchId()).orElse(null);
        if (branch != null) {
            branch.removeBook(bookId);
            branchRepository.save(branch);
        }

        bookRepository.delete(bookId);
        logger.info("Book removed: " + bookId);
    }

    // ==================== PATRON MANAGEMENT ====================

    /**
     * Registers a new patron
     */
    public Patron addPatron(String name, String email, String phone) throws LibraryException {
        if (patronRepository.findByEmail(email).isPresent()) {
            throw new LibraryException("Patron with email " + email + " already exists");
        }

        Patron patron = LibraryFactory.createPatron(name, email, phone);
        patronRepository.save(patron);

        // Register for notifications
        PatronNotifier notifier = new PatronNotifier(patron);
        notificationService.registerNotifier(patron, notifier);

        // Send welcome notification
        notificationService.sendNotification(
                patron,
                NotificationType.MEMBERSHIP_RENEWAL,
                Priority.MEDIUM,
                "Welcome to the Library!",
                String.format("Welcome %s! Your library membership has been created successfully.", name)
        );

        logger.info("Patron added: " + patron);
        return patron;
    }

    /**
     * Updates patron information
     */
    public void updatePatron(String patronId, String name, String email, String phone)
            throws LibraryException {
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        if (name != null && !name.equals(patron.getName())) {
            patron.setName(name);
        }
        if (email != null && !email.equals(patron.getEmail())) {
            // Check if new email is already taken
            if (patronRepository.findByEmail(email).isPresent()) {
                throw new LibraryException("Email " + email + " is already in use");
            }
            patron.setEmail(email);
        }
        if (phone != null && !phone.equals(patron.getPhone())) {
            patron.setPhone(phone);
        }

        patronRepository.update(patron);
        logger.info("Patron updated: " + patron);
    }

    /**
     * Gets patron by ID with full details
     */
    public Patron getPatronDetails(String patronId) throws LibraryException {
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        // Load additional details
        List<Loan> activeLoans = loanRepository.findByPatron(patronId).stream()
                .filter(loan -> loan.getStatus() == LoanStatus.ACTIVE)
                .toList();

        List<Reservation> activeReservations = reservationService.getPatronReservations(patronId);

        logger.fine(String.format("Patron %s has %d active loans and %d reservations",
                patron.getName(), activeLoans.size(), activeReservations.size()));

        return patron;
    }

    // ==================== CHECKOUT PROCESS ====================

    /**
     * Checks out a book to a patron
     */
    public Loan checkoutBook(String bookId, String patronId, String branchId)
            throws LibraryException {

        // Validate book and patron
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        // Check if patron has reached loan limit
        long activeLoans = loanRepository.findByPatron(patronId).stream()
                .filter(loan -> loan.getStatus() == LoanStatus.ACTIVE)
                .count();

        if (activeLoans >= MAX_LOANS_PER_PATRON) {
            throw new LibraryException(String.format(
                    "Patron has reached maximum loan limit of %d books", MAX_LOANS_PER_PATRON));
        }

        // Check book availability
        if (book.getStatus() != BookStatus.AVAILABLE) {
            if (book.getStatus() == BookStatus.RESERVED) {
                // Check if this patron has a reservation
                if (reservationService.hasActiveReservation(patronId, bookId)) {
                    // Complete the reservation
                    Reservation reservation = reservationService.getPatronReservation(patronId, bookId);
                    if (reservation != null) {
                        reservationService.completeReservation(reservation.getId());
                    }
                } else {
                    throw new LibraryException("Book is reserved by another patron");
                }
            } else {
                throw new LibraryException("Book is not available for checkout. Status: " + book.getStatus());
            }
        }

        if (!book.getBranchId().equals(branchId)) {
            throw new LibraryException("Book is not available at this branch");
        }

        // Check for overdue loans
        boolean hasOverdue = loanRepository.findByPatron(patronId).stream()
                .anyMatch(Loan::isOverdue);

        if (hasOverdue) {
            throw new LibraryException("Patron has overdue books. Please return them first.");
        }

        // Create loan
        Loan loan = LibraryFactory.createLoan(bookId, patronId, branchId);
        book.setStatus(BookStatus.BORROWED);
        patron.addToBorrowingHistory(loan.getId());

        loanRepository.save(loan);
        bookRepository.save(book);
        patronRepository.update(patron);

        // Update borrowing history tracking
        patronBorrowingHistory.computeIfAbsent(patronId, k -> new ArrayList<>()).add(bookId);

        // Update patron preferences for recommendations
        patron.addPreferredAuthor(book.getAuthor());
        patronRepository.update(patron);

        // Send checkout confirmation
        notificationService.sendCheckoutConfirmation(patron, book, loan.getDueDate());

        // Remove availability observers
        removeAvailabilityObserver(bookId, patronId);

        logger.info(String.format("Book checked out: %s to patron: %s (Due: %s)",
                bookId, patronId, loan.getDueDate()));
        return loan;
    }

    // ==================== RETURN PROCESS ====================

    /**
     * Processes book return with fine calculation if overdue
     */
    public double returnBook(String bookId, String patronId) throws LibraryException {
        List<Loan> patronLoans = loanRepository.findByPatron(patronId);
        Loan activeLoan = patronLoans.stream()
                .filter(loan -> loan.getBookId().equals(bookId) &&
                        loan.getStatus() == LoanStatus.ACTIVE)
                .findFirst()
                .orElseThrow(() -> new LibraryException("No active loan found for book: " + bookId));

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));

        // Calculate fine if overdue
        double fine = 0;
        if (activeLoan.isOverdue()) {
            long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(
                    activeLoan.getDueDate(), LocalDateTime.now()
            );
            fine = daysOverdue * LATE_FEE_PER_DAY;
            logger.info(String.format("Book overdue by %d days. Fine: $%.2f", daysOverdue, fine));
        }

        // Check if book is reserved
        List<Reservation> bookReservations = reservationService.getBookReservations(bookId);
        boolean hasReservations = !bookReservations.isEmpty();

        if (hasReservations) {
            book.setStatus(BookStatus.RESERVED);
            // Notify next patron in queue
            reservationService.notifyNextPatron(bookId);

            // Send notification to next patron
            Reservation nextReservation = bookReservations.get(0);
            Patron nextPatron = patronRepository.findById(nextReservation.getPatronId()).orElse(null);
            if (nextPatron != null) {
                Branch branch = branchRepository.findById(book.getBranchId()).orElse(null);
                notificationService.notifyBookAvailable(nextPatron, book,
                        branch != null ? branch.getName() : "Library");
            }
        } else {
            book.setStatus(BookStatus.AVAILABLE);

            // Notify all availability observers
            notifyBookAvailable(book);
        }

        activeLoan.setReturnDate(LocalDateTime.now());
        activeLoan.setStatus(LoanStatus.RETURNED);

        loanRepository.update(activeLoan);
        bookRepository.save(book);

        // Send return confirmation
        Patron patron = patronRepository.findById(patronId).orElse(null);
        if (fine > 0) {
            notificationService.sendOverdueNotice(patron, book, (int)(fine / LATE_FEE_PER_DAY), fine);
        } else if (patron != null) {
            notificationService.sendNotification(
                    patron,
                    NotificationType.BOOK_RETURNED,
                    Priority.LOW,
                    "Book Returned Successfully",
                    String.format("You have successfully returned '%s' by %s",
                            book.getTitle(), book.getAuthor())
            );
        }

        logger.info(String.format("Book returned: %s by patron: %s. Fine: $%.2f",
                bookId, patronId, fine));
        return fine;
    }

    // ==================== RESERVATION SYSTEM ====================

    /**
     * Creates a reservation for a book
     */
    public Reservation reserveBook(String bookId, String patronId, String branchId)
            throws LibraryException {

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        // Check if patron already has this book checked out
        boolean hasCheckedOut = loanRepository.findByPatron(patronId).stream()
                .anyMatch(loan -> loan.getBookId().equals(bookId) &&
                        loan.getStatus() == LoanStatus.ACTIVE);

        if (hasCheckedOut) {
            throw new LibraryException("You already have this book checked out");
        }

        Reservation reservation = reservationService.createReservation(bookId, patronId, branchId);

        // If book is available, immediately mark as reserved
        if (book.getStatus() == BookStatus.AVAILABLE) {
            book.setStatus(BookStatus.RESERVED);
            bookRepository.save(book);
        }

        // Add to local tracking
        reservations.computeIfAbsent(bookId, k -> new ArrayList<>()).add(reservation);

        // Register for availability notification if book is borrowed
        if (book.getStatus() == BookStatus.BORROWED) {
            registerForAvailability(bookId, patronId);
        }

        logger.info(String.format("Book reserved: %s for patron: %s (Position: %d)",
                bookId, patronId, reservationService.getReservationPosition(bookId, patronId)));

        return reservation;
    }

    /**
     * Cancels an existing reservation
     */
    public void cancelReservation(String reservationId) throws LibraryException {
        Reservation reservation = reservationService.getReservation(reservationId);
        if (reservation == null) {
            throw new LibraryException("Reservation not found: " + reservationId);
        }

        String bookId = reservation.getBookId();
        String patronId = reservation.getPatronId();

        reservationService.cancelReservation(reservationId);

        // Remove from local tracking
        List<Reservation> bookReservations = reservations.get(bookId);
        if (bookReservations != null) {
            bookReservations.removeIf(r -> r.getId().equals(reservationId));
            if (bookReservations.isEmpty()) {
                reservations.remove(bookId);

                // Update book status if no more reservations
                Book book = bookRepository.findById(bookId).orElse(null);
                if (book != null && book.getStatus() == BookStatus.RESERVED) {
                    book.setStatus(BookStatus.AVAILABLE);
                    bookRepository.save(book);
                }
            }
        }

        // Remove from availability observers
        removeAvailabilityObserver(bookId, patronId);

        logger.info(String.format("Reservation cancelled: %s for book %s", reservationId, bookId));
    }

    /**
     * Gets reservation queue position for a patron
     */
    public int getReservationPosition(String bookId, String patronId) {
        return reservationService.getReservationPosition(bookId, patronId);
    }

    /**
     * Gets estimated wait time for a reservation
     */
    public long getEstimatedWaitTime(String bookId, String patronId) {
        return reservationService.getEstimatedWaitTime(bookId, patronId);
    }

    // ==================== BOOK TRANSFERS ====================

    /**
     * Transfers a book between branches
     */
    public void transferBook(String bookId, String fromBranchId, String toBranchId)
            throws LibraryException {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));

        if (!book.getBranchId().equals(fromBranchId)) {
            throw new LibraryException("Book is not at the source branch");
        }

        if (book.getStatus() == BookStatus.BORROWED) {
            throw new LibraryException("Cannot transfer borrowed book");
        }

        Branch fromBranch = branchRepository.findById(fromBranchId)
                .orElseThrow(() -> new LibraryException("Source branch not found"));
        Branch toBranch = branchRepository.findById(toBranchId)
                .orElseThrow(() -> new LibraryException("Destination branch not found"));

        // Update book
        book.setBranchId(toBranchId);
        book.setStatus(BookStatus.IN_TRANSIT);
        bookRepository.save(book);

        // Update branches
        fromBranch.removeBook(bookId);
        toBranch.addBook(bookId);
        branchRepository.save(fromBranch);
        branchRepository.save(toBranch);

        // Update repository branch mapping
        bookRepository.updateBookBranch(bookId, toBranchId);
        book.setStatus(BookStatus.AVAILABLE);
        bookRepository.save(book);

        // Notify patrons waiting for this book
        List<Reservation> reservations = reservationService.getBookReservations(bookId);
        for (Reservation reservation : reservations) {
            Patron patron = patronRepository.findById(reservation.getPatronId()).orElse(null);
            if (patron != null) {
                notificationService.sendNotification(
                        patron,
                        NotificationType.TRANSFER_COMPLETE,
                        Priority.MEDIUM,
                        "Book Transfer Update",
                        String.format("The book '%s' has been transferred to %s branch and is ready for pickup",
                                book.getTitle(), toBranch.getName())
                );
            }
        }

        logger.info(String.format("Book transferred: %s from %s to %s",
                bookId, fromBranch.getName(), toBranch.getName()));
    }

    // ==================== SEARCH FUNCTIONALITY ====================

    /**
     * Search books by various criteria
     */
    public List<Book> searchBooks(String query, SearchType type) {
        return switch (type) {
            case TITLE -> searchService.searchByTitle(query);
            case AUTHOR -> searchService.searchByAuthor(query);
            case ISBN -> searchService.searchByIsbn(query);
            case ALL -> {
                Set<Book> results = new HashSet<>();
                results.addAll(searchService.searchByTitle(query));
                results.addAll(searchService.searchByAuthor(query));
                yield new ArrayList<>(results);
            }
        };
    }

    /**
     * Gets available books in a branch
     */
    public List<Book> getAvailableBooks(String branchId) {
        return searchService.searchByBranch(branchId).stream()
                .filter(book -> book.getStatus() == BookStatus.AVAILABLE)
                .toList();
    }

    // ==================== RECOMMENDATIONS ====================

    /**
     * Gets book recommendations for a patron
     */
    public List<Book> getRecommendations(String patronId) throws LibraryException {
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        return recommendationService.getRecommendations(patron);
    }

    // ==================== NOTIFICATION SYSTEM ====================

    /**
     * Registers a patron to be notified when a book becomes available
     */
    public void registerForAvailability(String bookId, String patronId) throws LibraryException {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        BookAvailabilityObserver observer = new BookAvailabilityObserver(book, patron);
        availabilityObservers.computeIfAbsent(bookId, k -> new ArrayList<>()).add(observer);

        logger.info(String.format("Patron %s registered for availability of book %s",
                patronId, bookId));
    }

    /**
     * Removes an availability observer
     */
    private void removeAvailabilityObserver(String bookId, String patronId) {
        List<BookAvailabilityObserver> observers = availabilityObservers.get(bookId);
        if (observers != null) {
            observers.removeIf(obs -> obs.getPatron().getId().equals(patronId));
            if (observers.isEmpty()) {
                availabilityObservers.remove(bookId);
            }
        }
    }

    /**
     * Notifies all registered observers that a book is available
     */
    private void notifyBookAvailable(Book book) {
        List<BookAvailabilityObserver> observers = availabilityObservers.get(book.getId());
        if (observers != null) {
            String message = String.format("Book '%s' by %s is now available at branch %s",
                    book.getTitle(), book.getAuthor(), book.getBranchId());

            for (BookAvailabilityObserver observer : observers) {
                observer.update(message);
            }
        }
    }

    /**
     * Notifies observers about book updates
     */
    private void notifyBookUpdate(Book book) {
        List<PatronNotifier> notifiers = bookObservers.get(book.getId());
        if (notifiers != null) {
            String message = String.format("Book information updated: '%s'", book.getTitle());
            notifiers.forEach(notifier -> notifier.update(message));
        }
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Starts a scheduled task to check for overdue books
     */
    private void startOverdueChecker() {
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                checkOverdueBooks();
            }
        }, 0, 3600000); // Check every hour
    }

    /**
     * Checks for overdue books and sends notifications
     */
    private void checkOverdueBooks() {
        List<Loan> allLoans = loanRepository.findAll();
        LocalDateTime now = LocalDateTime.now();

        for (Loan loan : allLoans) {
            if (loan.getStatus() == LoanStatus.ACTIVE && now.isAfter(loan.getDueDate())) {
                try {
                    Patron patron = patronRepository.findById(loan.getPatronId()).orElse(null);
                    Book book = bookRepository.findById(loan.getBookId()).orElse(null);

                    if (patron != null && book != null) {
                        long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(
                                loan.getDueDate(), now);

                        // Send notification only once per day
                        if (daysOverdue > 0 && daysOverdue % 1 == 0) {
                            double fine = daysOverdue * LATE_FEE_PER_DAY;
                            notificationService.sendOverdueNotice(patron, book, (int) daysOverdue, fine);

                            // Mark as overdue in system
                            if (daysOverdue > 0) {
                                loan.setStatus(LoanStatus.OVERDUE);
                                loanRepository.update(loan);
                            }
                        }
                    }
                } catch (Exception e) {
                    logger.warning("Error processing overdue book: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Gets patron's borrowing history
     */
    public List<Loan> getPatronBorrowingHistory(String patronId) throws LibraryException {
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        return loanRepository.findByPatron(patronId);
    }

    /**
     * Gets currently borrowed books for a patron
     */
    public List<Loan> getPatronCurrentLoans(String patronId) throws LibraryException {
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        return loanRepository.findByPatron(patronId).stream()
                .filter(loan -> loan.getStatus() == LoanStatus.ACTIVE)
                .toList();
    }

    /**
     * Renews a book loan
     */
    public void renewBookLoan(String loanId) throws LibraryException {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new LibraryException("Loan not found: " + loanId));

        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new LibraryException("Cannot renew inactive loan");
        }

        if (loan.isOverdue()) {
            throw new LibraryException("Cannot renew overdue loan. Please return the book first.");
        }

        // Check if book is reserved
        if (reservationService.hasActiveReservations(loan.getBookId())) {
            throw new LibraryException("Cannot renew - book has pending reservations");
        }

        // Extend due date by loan period
        LocalDateTime newDueDate = loan.getDueDate().plusDays(LOAN_PERIOD_DAYS);
        loan.setDueDate(newDueDate);
        loanRepository.update(loan);

        Patron patron = patronRepository.findById(loan.getPatronId()).orElse(null);
        Book book = bookRepository.findById(loan.getBookId()).orElse(null);

        if (patron != null && book != null) {
            notificationService.sendNotification(
                    patron,
                    NotificationType.BOOK_DUE_REMINDER,
                    Priority.MEDIUM,
                    "Book Renewed",
                    String.format("Your loan for '%s' has been renewed. New due date: %s",
                            book.getTitle(),
                            newDueDate.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")))
            );
        }

        logger.info(String.format("Book renewed: %s for patron %s until %s",
                loan.getBookId(), loan.getPatronId(), newDueDate));
    }

    /**
     * Gets library statistics
     */
    public LibraryStatistics getStatistics() {
        return new LibraryStatistics(
                bookRepository.findAll().size(),
                patronRepository.findAll().size(),
                loanRepository.findAll().size(),
                (int) loanRepository.findAll().stream().filter(l -> l.getStatus() == LoanStatus.ACTIVE).count(),
                reservationService.getStatistics(),
                notificationService.getStatistics()
        );
    }

    /**
     * Shuts down the library service gracefully
     */
    public void shutdown() {
        notificationService.shutdown();
        logger.info("LibraryService shutdown complete");
    }

    // ==================== INNER CLASSES ====================

    public enum SearchType {
        TITLE, AUTHOR, ISBN, ALL
    }

    public static class LibraryStatistics {
        private final int totalBooks;
        private final int totalPatrons;
        private final int totalLoans;
        private final int activeLoans;
        private final ReservationService.ReservationStatistics reservationStats;
        private final Map<String, Object> notificationStats;

        public LibraryStatistics(int totalBooks, int totalPatrons, int totalLoans,
                                 int activeLoans, ReservationService.ReservationStatistics reservationStats,
                                 Map<String, Object> notificationStats) {
            this.totalBooks = totalBooks;
            this.totalPatrons = totalPatrons;
            this.totalLoans = totalLoans;
            this.activeLoans = activeLoans;
            this.reservationStats = reservationStats;
            this.notificationStats = notificationStats;
        }

        // Getters
        public int getTotalBooks() { return totalBooks; }
        public int getTotalPatrons() { return totalPatrons; }
        public int getTotalLoans() { return totalLoans; }
        public int getActiveLoans() { return activeLoans; }
        public ReservationService.ReservationStatistics getReservationStats() { return reservationStats; }
        public Map<String, Object> getNotificationStats() { return notificationStats; }

        @Override
        public String toString() {
            return String.format(
                    "LibraryStatistics{books=%d, patrons=%d, loans=%d, active=%d, reservations=%s}",
                    totalBooks, totalPatrons, totalLoans, activeLoans, reservationStats
            );
        }
    }
}