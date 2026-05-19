package service;

import model.*;
import enums.BookStatus;
import exception.LibraryException;
import repository.BookRepository;
import repository.PatronRepository;
import repository.LoanRepository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class ReservationService {
    private static final Logger logger = Logger.getLogger(ReservationService.class.getName());

    private final BookRepository bookRepository;
    private final PatronRepository patronRepository;
    private final LoanRepository loanRepository;
    private final NotificationService notificationService;

    private final Map<String, Queue<Reservation>> reservationQueues;
    private final Map<String, Reservation> activeReservations;
    private final List<Reservation> reservationHistory;

    private static final int HOLD_PERIOD_HOURS = 48;
    private static final int MAX_RESERVATIONS_PER_PATRON = 5;
    private static final int RESERVATION_EXPIRY_DAYS = 7;

    public ReservationService(BookRepository bookRepository,
                              PatronRepository patronRepository,
                              LoanRepository loanRepository,
                              NotificationService notificationService) {
        this.bookRepository = bookRepository;
        this.patronRepository = patronRepository;
        this.loanRepository = loanRepository;
        this.notificationService = notificationService;
        this.reservationQueues = new ConcurrentHashMap<>();
        this.activeReservations = new ConcurrentHashMap<>();
        this.reservationHistory = new CopyOnWriteArrayList<>();

        logger.info("ReservationService initialized");
    }

    // ==================== EXISTING METHODS ====================

    public Reservation createReservation(String bookId, String patronId, String branchId)
            throws LibraryException {

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new LibraryException("Book not found: " + bookId));
        Patron patron = patronRepository.findById(patronId)
                .orElseThrow(() -> new LibraryException("Patron not found: " + patronId));

        if (hasActiveReservation(patronId, bookId)) {
            throw new LibraryException("Patron already has an active reservation for this book");
        }

        if (getActiveReservationCount(patronId) >= MAX_RESERVATIONS_PER_PATRON) {
            throw new LibraryException(String.format(
                    "Patron has reached maximum reservation limit of %d", MAX_RESERVATIONS_PER_PATRON));
        }

        String reservationId = generateReservationId();
        Reservation reservation = new Reservation(reservationId, bookId, patronId, branchId);

        Queue<Reservation> queue = reservationQueues.computeIfAbsent(bookId, k -> new LinkedList<>());
        queue.add(reservation);
        activeReservations.put(reservationId, reservation);

        if (book.getStatus() == BookStatus.AVAILABLE) {
            book.setStatus(BookStatus.RESERVED);
            bookRepository.save(book);
        }

        if (notificationService != null) {
            notificationService.sendReservationConfirmation(patron, book, branchId);
        }

        logger.info(String.format("Reservation created: %s for book %s by patron %s",
                reservationId, bookId, patronId));

        return reservation;
    }

    public void cancelReservation(String reservationId) throws LibraryException {
        Reservation reservation = activeReservations.get(reservationId);
        if (reservation == null) {
            throw new LibraryException("Reservation not found: " + reservationId);
        }

        Queue<Reservation> queue = reservationQueues.get(reservation.getBookId());
        if (queue != null) {
            queue.remove(reservation);
        }

        activeReservations.remove(reservationId);
        reservationHistory.add(reservation);

        if (queue == null || queue.isEmpty()) {
            Book book = bookRepository.findById(reservation.getBookId()).orElse(null);
            if (book != null && book.getStatus() == BookStatus.RESERVED) {
                book.setStatus(BookStatus.AVAILABLE);
                bookRepository.save(book);
            }
        }

        logger.info(String.format("Reservation cancelled: %s", reservationId));
    }

    public void notifyNextPatron(String bookId) {
        Queue<Reservation> queue = reservationQueues.get(bookId);
        if (queue == null || queue.isEmpty()) {
            return;
        }

        Reservation nextReservation = queue.peek();
        if (nextReservation != null) {
            try {
                Patron patron = patronRepository.findById(nextReservation.getPatronId())
                        .orElse(null);
                Book book = bookRepository.findById(bookId).orElse(null);

                if (patron != null && book != null && notificationService != null) {
                    notificationService.notifyBookAvailable(patron, book,
                            nextReservation.getBranchId());
                    nextReservation.setNotified(true);
                    logger.info(String.format("Notified patron %s that book %s is available",
                            patron.getId(), bookId));
                }
            } catch (Exception e) {
                logger.severe("Failed to notify patron: " + e.getMessage());
            }
        }
    }

    public void completeReservation(String reservationId) throws LibraryException {
        Reservation reservation = activeReservations.get(reservationId);
        if (reservation == null) {
            throw new LibraryException("Reservation not found: " + reservationId);
        }

        Queue<Reservation> queue = reservationQueues.get(reservation.getBookId());
        if (queue != null && !queue.isEmpty()) {
            queue.poll();
        }

        activeReservations.remove(reservationId);
        reservationHistory.add(reservation);

        Book book = bookRepository.findById(reservation.getBookId()).orElse(null);
        if (book != null) {
            if (queue == null || queue.isEmpty()) {
                book.setStatus(BookStatus.AVAILABLE);
            } else {
                book.setStatus(BookStatus.RESERVED);
            }
            bookRepository.save(book);
        }

        logger.info(String.format("Reservation completed: %s", reservationId));
    }

    // ==================== NEW METHODS TO FIX ERRORS ====================

    /**
     * Checks if a book has any active reservations
     */
    public boolean hasActiveReservations(String bookId) {
        Queue<Reservation> queue = reservationQueues.get(bookId);
        return queue != null && !queue.isEmpty();
    }

    /**
     * Gets a specific reservation by ID
     */
    public Reservation getReservation(String reservationId) {
        return activeReservations.get(reservationId);
    }

    /**
     * Gets a patron's reservation for a specific book
     */
    public Reservation getPatronReservation(String patronId, String bookId) {
        return activeReservations.values().stream()
                .filter(r -> r.getPatronId().equals(patronId) && r.getBookId().equals(bookId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Checks if a patron has an active reservation for a book
     */
    public boolean hasActiveReservation(String patronId, String bookId) {
        return activeReservations.values().stream()
                .anyMatch(r -> r.getPatronId().equals(patronId) && r.getBookId().equals(bookId));
    }

    /**
     * Gets all reservations for a patron
     */
    public List<Reservation> getPatronReservations(String patronId) {
        return activeReservations.values().stream()
                .filter(r -> r.getPatronId().equals(patronId))
                .collect(Collectors.toList());
    }

    /**
     * Gets all active reservations for a book
     */
    public List<Reservation> getBookReservations(String bookId) {
        Queue<Reservation> queue = reservationQueues.get(bookId);
        if (queue == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(queue);
    }

    /**
     * Gets current position in reservation queue for a patron
     */
    public int getReservationPosition(String bookId, String patronId) {
        Queue<Reservation> queue = reservationQueues.get(bookId);
        if (queue == null) {
            return -1;
        }

        int position = 1;
        for (Reservation reservation : queue) {
            if (reservation.getPatronId().equals(patronId)) {
                return position;
            }
            position++;
        }
        return -1;
    }

    /**
     * Gets estimated wait time for a reservation
     */
    public long getEstimatedWaitTime(String bookId, String patronId) {
        int position = getReservationPosition(bookId, patronId);
        if (position <= 0) {
            return -1;
        }

        long averageLoanDays = 14;
        return position * averageLoanDays;
    }

    /**
     * Gets count of active reservations for a patron
     */
    public int getActiveReservationCount(String patronId) {
        return (int) activeReservations.values().stream()
                .filter(r -> r.getPatronId().equals(patronId))
                .count();
    }

    /**
     * Gets reservation statistics
     */
    public ReservationStatistics getStatistics() {
        return new ReservationStatistics(
                activeReservations.size(),
                reservationQueues.values().stream().mapToInt(Queue::size).sum(),
                reservationHistory.size(),
                0.0,
                new ArrayList<>(),
                new ArrayList<>()
        );
    }

    /**
     * Generates unique reservation ID
     */
    private String generateReservationId() {
        return "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // Inner class for statistics
    public static class ReservationStatistics {
        private final int activeReservations;
        private final int queueSize;
        private final int completedReservations;
        private final double averageWaitTimeDays;
        private final List<Object> mostReservedBooks;
        private final List<Object> mostActivePatrons;

        public ReservationStatistics(int activeReservations, int queueSize,
                                     int completedReservations, double averageWaitTimeDays,
                                     List<Object> mostReservedBooks,
                                     List<Object> mostActivePatrons) {
            this.activeReservations = activeReservations;
            this.queueSize = queueSize;
            this.completedReservations = completedReservations;
            this.averageWaitTimeDays = averageWaitTimeDays;
            this.mostReservedBooks = mostReservedBooks;
            this.mostActivePatrons = mostActivePatrons;
        }

        public int getActiveReservations() { return activeReservations; }
        public int getQueueSize() { return queueSize; }
        public int getCompletedReservations() { return completedReservations; }
        public double getAverageWaitTimeDays() { return averageWaitTimeDays; }

        @Override
        public String toString() {
            return String.format(
                    "active=%d, queue=%d, completed=%d",
                    activeReservations, queueSize, completedReservations
            );
        }
    }
}