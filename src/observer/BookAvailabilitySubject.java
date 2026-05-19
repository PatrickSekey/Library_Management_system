package observer;

import model.Book;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * Subject that monitors book availability and notifies registered observers
 * when a book's status changes.
 */
public class BookAvailabilitySubject implements Subject {
    private static final Logger logger = Logger.getLogger(BookAvailabilitySubject.class.getName());

    private String subjectId;
    private Book book;
    private List<Observer> observers;
    private boolean available;

    public BookAvailabilitySubject(String subjectId, Book book) {
        this.subjectId = subjectId;
        this.book = book;
        this.observers = new CopyOnWriteArrayList<>(); // Thread-safe for concurrent access
        this.available = book.getStatus() == enums.BookStatus.AVAILABLE;
    }

    public BookAvailabilitySubject(Book book) {
        this("SUB-" + System.currentTimeMillis(), book);
    }

    @Override
    public void attach(Observer observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
            logger.info(String.format("Observer attached to book '%s'. Total observers: %d",
                    book.getTitle(), observers.size()));
        }
    }

    @Override
    public void detach(Observer observer) {
        if (observer != null && observers.remove(observer)) {
            logger.info(String.format("Observer detached from book '%s'. Remaining observers: %d",
                    book.getTitle(), observers.size()));
        }
    }

    @Override
    public void notifyObservers(String message) {
        if (observers.isEmpty()) {
            logger.fine(String.format("No observers to notify for book '%s'", book.getTitle()));
            return;
        }

        logger.info(String.format("Notifying %d observers about book '%s': %s",
                observers.size(), book.getTitle(), message));

        for (Observer observer : observers) {
            try {
                observer.update(message);
            } catch (Exception e) {
                logger.severe(String.format("Error notifying observer %s: %s",
                        observer.getClass().getSimpleName(), e.getMessage()));
            }
        }
    }

    @Override
    public List<Observer> getObservers() {
        return new ArrayList<>(observers);
    }

    /**
     * Updates the book's availability status and notifies observers if status changed
     */
    public void setAvailable(boolean available) {
        boolean wasAvailable = this.available;
        this.available = available;

        if (!wasAvailable && available) {
            // Book became available - notify all observers
            String message = String.format(
                    "Book '%s' (ISBN: %s) is now AVAILABLE for checkout at branch %s",
                    book.getTitle(),
                    book.getIsbn(),
                    book.getBranchId()
            );
            notifyObservers(message);
        } else if (wasAvailable && !available) {
            // Book became unavailable - optional notification
            String message = String.format(
                    "Book '%s' has been checked out. Next available date: %s",
                    book.getTitle(),
                    java.time.LocalDateTime.now().plusDays(14)
            );
            notifyObservers(message);
        }

        this.available = available;
    }

    /**
     * Gets the current availability status
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * Gets the book being monitored
     */
    public Book getBook() {
        return book;
    }

    /**
     * Gets the subject ID
     */
    public String getSubjectId() {
        return subjectId;
    }

    /**
     * Updates the book information
     */
    public void updateBook(Book newBook) {
        this.book = newBook;
        setAvailable(newBook.getStatus() == enums.BookStatus.AVAILABLE);
    }

    /**
     * Removes all observers
     */
    public void clearAllObservers() {
        int count = observers.size();
        observers.clear();
        logger.info(String.format("Cleared all %d observers for book '%s'", count, book.getTitle()));
    }

    @Override
    public String toString() {
        return String.format(
                "BookAvailabilitySubject{id='%s', book='%s', observers=%d, available=%s}",
                subjectId,
                book.getTitle(),
                observers.size(),
                available
        );
    }
}