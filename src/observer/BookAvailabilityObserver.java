package observer;

import model.Book;
import model.Patron;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Observer that monitors book availability and notifies interested patrons
 * when a book becomes available.
 */
public class BookAvailabilityObserver implements Observer {
    private static final Logger logger = Logger.getLogger(BookAvailabilityObserver.class.getName());

    private String observerId;
    private Book book;
    private Patron patron;
    private List<String> notificationHistory;

    // Fix: Add constructor with Book and Patron parameters
    public BookAvailabilityObserver(Book book, Patron patron) {
        this.observerId = "OBS-" + System.currentTimeMillis();
        this.book = book;
        this.patron = patron;
        this.notificationHistory = new ArrayList<>();
    }

    public BookAvailabilityObserver(String observerId, Book book, Patron patron) {
        this.observerId = observerId;
        this.book = book;
        this.patron = patron;
        this.notificationHistory = new ArrayList<>();
    }

    @Override
    public void update(String message) {
        String notificationMessage = String.format(
                "[BOOK AVAILABILITY] Book: '%s' (ISBN: %s) - %s - Notifying patron: %s (%s)",
                book.getTitle(),
                book.getIsbn(),
                message,
                patron.getName(),
                patron.getEmail()
        );

        logger.info(notificationMessage);
        notificationHistory.add(notificationMessage);
        sendRealNotification(message);

        System.out.println("🔔 NOTIFICATION: " + notificationMessage);
    }

    private void sendRealNotification(String message) {
        sendEmailNotification(message);
        sendSmsNotification(message);
        sendPushNotification(message);
    }

    private void sendEmailNotification(String message) {
        String emailContent = String.format(
                "Subject: Book Availability Update\n\n" +
                        "Dear %s,\n\n" +
                        "The book '%s' you've been waiting for is now available!\n\n" +
                        "Status: %s\n\n" +
                        "Please visit the library to check it out.\n\n" +
                        "Best regards,\nLibrary Management System",
                patron.getName(),
                book.getTitle(),
                message
        );

        logger.fine(String.format("Email sent to %s: %s", patron.getEmail(), emailContent));
    }

    private void sendSmsNotification(String message) {
        String smsContent = String.format(
                "Library Alert: '%s' is now available for checkout. %s",
                book.getTitle(),
                message
        );

        logger.fine(String.format("SMS sent to %s: %s", patron.getPhone(), smsContent));
    }

    private void sendPushNotification(String message) {
        String pushContent = String.format(
                "📚 %s is now available! %s",
                book.getTitle(),
                message
        );

        logger.fine(String.format("Push notification sent to patron %s", patron.getId()));
    }

    // Getters
    public String getObserverId() { return observerId; }
    public Book getBook() { return book; }
    public Patron getPatron() { return patron; }  // Fix: Add getPatron() method
    public List<String> getNotificationHistory() { return new ArrayList<>(notificationHistory); }
    public boolean hasBeenNotified() { return !notificationHistory.isEmpty(); }

    public void setBook(Book book) {
        this.book = book;
        update("Book information has been updated. New title: " + book.getTitle());
    }

    public void clearNotificationHistory() { notificationHistory.clear(); }

    @Override
    public String toString() {
        return String.format(
                "BookAvailabilityObserver{id='%s', book='%s', patron='%s', notifications=%d}",
                observerId,
                book.getTitle(),
                patron.getName(),
                notificationHistory.size()
        );
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        BookAvailabilityObserver that = (BookAvailabilityObserver) obj;

        if (!observerId.equals(that.observerId)) return false;
        if (!book.equals(that.book)) return false;
        return patron.equals(that.patron);
    }

    @Override
    public int hashCode() {
        int result = observerId.hashCode();
        result = 31 * result + book.hashCode();
        result = 31 * result + patron.hashCode();
        return result;
    }
}