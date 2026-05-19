package service;

import model.Patron;
import model.Book;
import model.Reservation;
import observer.PatronNotifier;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class NotificationService {
    private static final Logger logger = Logger.getLogger(NotificationService.class.getName());

    public enum NotificationType {
        BOOK_AVAILABLE,
        BOOK_DUE_REMINDER,
        BOOK_OVERDUE,
        RESERVATION_CONFIRMATION,
        RESERVATION_CANCELLED,
        BOOK_CHECKOUT,
        BOOK_RETURNED,
        TRANSFER_COMPLETE,
        MEMBERSHIP_RENEWAL,
        PROMOTIONAL
    }

    public enum Priority {
        HIGH, MEDIUM, LOW
    }

    private static class Notification {
        private final String id;
        private final Patron patron;
        private final NotificationType type;
        private final Priority priority;
        private final String subject;
        private final String message;
        private final LocalDateTime createdAt;
        private boolean sent;
        private int retryCount;

        public Notification(String id, Patron patron, NotificationType type,
                            Priority priority, String subject, String message) {
            this.id = id;
            this.patron = patron;
            this.type = type;
            this.priority = priority;
            this.subject = subject;
            this.message = message;
            this.createdAt = LocalDateTime.now();
            this.sent = false;
            this.retryCount = 0;
        }

        public String getId() { return id; }
        public Patron getPatron() { return patron; }
        public NotificationType getType() { return type; }
        public Priority getPriority() { return priority; }
        public String getSubject() { return subject; }
        public String getMessage() { return message; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public boolean isSent() { return sent; }
        public int getRetryCount() { return retryCount; }

        public void markAsSent() { this.sent = true; }
        public void incrementRetry() { this.retryCount++; }
    }

    private final Map<String, List<PatronNotifier>> patronNotifiers;
    private final BlockingQueue<Notification> notificationQueue;
    private final Map<String, Notification> notificationHistory;
    private final ExecutorService executorService;
    private final ScheduledExecutorService scheduler;
    private boolean running;

    private static final int MAX_RETRIES = 3;
    private static final int RETRY_DELAY_SECONDS = 30;

    public NotificationService() {
        this.patronNotifiers = new ConcurrentHashMap<>();
        this.notificationQueue = new LinkedBlockingQueue<>();
        this.notificationHistory = new ConcurrentHashMap<>();
        this.executorService = Executors.newCachedThreadPool();
        this.scheduler = Executors.newScheduledThreadPool(2);
        this.running = true;

        startNotificationProcessors();
        startRetryScheduler();

        logger.info("NotificationService initialized");
    }

    private void startNotificationProcessors() {
        int processorCount = Runtime.getRuntime().availableProcessors();
        for (int i = 0; i < processorCount; i++) {
            executorService.submit(new NotificationWorker());
        }
        logger.info(String.format("Started %d notification workers", processorCount));
    }

    private void startRetryScheduler() {
        scheduler.scheduleAtFixedRate(this::retryFailedNotifications,
                RETRY_DELAY_SECONDS, RETRY_DELAY_SECONDS,
                TimeUnit.SECONDS);
    }

    private class NotificationWorker implements Runnable {
        @Override
        public void run() {
            while (running) {
                try {
                    Notification notification = notificationQueue.take();
                    processNotification(notification);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.severe("Error processing notification: " + e.getMessage());
                }
            }
        }
    }

    private void processNotification(Notification notification) {
        // Skip if patron is null (system notifications)
        if (notification.getPatron() == null) {
            logger.fine("System notification (no patron): " + notification.getMessage());
            notification.markAsSent();
            return;
        }

        try {
            boolean success = sendEmail(notification);

            if (success) {
                notification.markAsSent();
                logger.info(String.format("Notification %s sent successfully to %s",
                        notification.getId(), notification.getPatron().getEmail()));
            } else if (notification.getRetryCount() >= MAX_RETRIES) {
                logger.severe(String.format("Notification %s failed after %d retries",
                        notification.getId(), MAX_RETRIES));
            } else {
                notification.incrementRetry();
                scheduler.schedule(() -> {
                    try {
                        notificationQueue.put(notification);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }, RETRY_DELAY_SECONDS, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            logger.severe("Failed to process notification: " + e.getMessage());
        }
    }

    private boolean sendEmail(Notification notification) {
        try {
            // Safe handling for null patron
            String patronEmail = notification.getPatron() != null ?
                    notification.getPatron().getEmail() : "system@library.com";
            String patronName = notification.getPatron() != null ?
                    notification.getPatron().getName() : "Library User";

            String emailContent = String.format(
                    "Subject: %s\n\nDear %s,\n\n%s\n\nBest regards,\nLibrary Management System",
                    notification.getSubject(),
                    patronName,
                    notification.getMessage()
            );

            logger.info(String.format("📧 EMAIL to %s: %s", patronEmail, notification.getSubject()));
            return true;
        } catch (Exception e) {
            logger.warning("Failed to send email: " + e.getMessage());
            return false;
        }
    }

    public void sendNotification(Patron patron, NotificationType type,
                                 Priority priority, String subject, String message) {
        String notificationId = generateNotificationId();
        Notification notification = new Notification(notificationId, patron, type,
                priority, subject, message);

        notificationQueue.offer(notification);
        notificationHistory.put(notificationId, notification);

        logger.fine(String.format("Notification queued: %s", notificationId));
    }

    public void notifyBookAvailable(Patron patron, Book book, String branchName) {
        if (patron == null) {
            logger.fine("Cannot send book available notification - patron is null");
            return;
        }

        String subject = String.format("Book Available: %s", book.getTitle());
        String message = String.format(
                "Great news! The book '%s' by %s is now available for checkout at %s branch. " +
                        "Please visit the library to borrow it. The book will be held for 48 hours.",
                book.getTitle(),
                book.getAuthor(),
                branchName
        );

        sendNotification(patron, NotificationType.BOOK_AVAILABLE,
                Priority.HIGH, subject, message);
    }

    public void sendDueReminder(Patron patron, Book book, LocalDateTime dueDate) {
        if (patron == null) return;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        String formattedDueDate = dueDate.format(formatter);

        String subject = String.format("Book Due Reminder: %s", book.getTitle());
        String message = String.format(
                "Reminder: The book '%s' is due on %s. Please return it on time to avoid late fees.",
                book.getTitle(),
                formattedDueDate
        );

        sendNotification(patron, NotificationType.BOOK_DUE_REMINDER,
                Priority.MEDIUM, subject, message);
    }

    public void sendOverdueNotice(Patron patron, Book book, int daysOverdue, double fine) {
        if (patron == null) return;

        String subject = String.format("OVERDUE: %s - Action Required", book.getTitle());
        String message = String.format(
                "URGENT: The book '%s' is %d days overdue. A late fee of $%.2f has been accrued. " +
                        "Please return the book immediately to avoid additional charges.",
                book.getTitle(),
                daysOverdue,
                fine
        );

        sendNotification(patron, NotificationType.BOOK_OVERDUE,
                Priority.HIGH, subject, message);
    }

    public void sendReservationConfirmation(Patron patron, Book book, String branchName) {
        if (patron == null) return;

        String subject = String.format("Reservation Confirmed: %s", book.getTitle());
        String message = String.format(
                "Your reservation for '%s' by %s has been confirmed. You will be notified " +
                        "when the book becomes available at %s branch.",
                book.getTitle(),
                book.getAuthor(),
                branchName
        );

        sendNotification(patron, NotificationType.RESERVATION_CONFIRMATION,
                Priority.MEDIUM, subject, message);
    }

    public void sendCheckoutConfirmation(Patron patron, Book book, LocalDateTime dueDate) {
        if (patron == null) return;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        String subject = String.format("Book Checked Out: %s", book.getTitle());
        String message = String.format(
                "You have successfully checked out '%s' by %s. Please return it by %s. Enjoy your reading!",
                book.getTitle(),
                book.getAuthor(),
                dueDate.format(formatter)
        );

        sendNotification(patron, NotificationType.BOOK_CHECKOUT,
                Priority.LOW, subject, message);
    }

    public void registerNotifier(Patron patron, PatronNotifier notifier) {
        if (patron == null) return;
        patronNotifiers.computeIfAbsent(patron.getId(), k -> new CopyOnWriteArrayList<>())
                .add(notifier);
    }

    private void retryFailedNotifications() {
        notificationHistory.values().stream()
                .filter(n -> !n.isSent() && n.getRetryCount() < MAX_RETRIES && n.getPatron() != null)
                .forEach(n -> {
                    try {
                        notificationQueue.offer(n);
                        logger.info(String.format("Retrying notification %s (attempt %d)",
                                n.getId(), n.getRetryCount() + 1));
                    } catch (Exception e) {
                        logger.warning("Failed to retry notification: " + e.getMessage());
                    }
                });
    }

    private String generateNotificationId() {
        return "NOT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        long sentCount = notificationHistory.values().stream().filter(Notification::isSent).count();
        long pendingCount = notificationHistory.values().stream()
                .filter(n -> !n.isSent() && n.getRetryCount() < MAX_RETRIES)
                .count();

        stats.put("totalNotifications", notificationHistory.size());
        stats.put("sentNotifications", sentCount);
        stats.put("pendingNotifications", pendingCount);
        stats.put("queueSize", notificationQueue.size());

        return stats;
    }

    public void shutdown() {
        running = false;
        executorService.shutdown();
        scheduler.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("NotificationService shutdown complete");
    }
}