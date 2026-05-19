package model;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a reservation made by a patron for a book.
 * Includes expiry tracking, completion status, and queue position management.
 */
public class Reservation {

    // Core fields
    private String id;
    private String bookId;
    private String patronId;
    private String branchId;
    private LocalDateTime reservationDate;
    private boolean notified;

    // Enhanced fields for advanced reservation management
    private LocalDateTime expiryDate;
    private LocalDateTime completedAt;
    private LocalDateTime lastNotifiedAt;
    private int notificationCount;
    private String queuePosition;
    private ReservationStatus status;
    private String cancellationReason;

    // Additional metadata
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int priority; // 1-5, where 5 is highest priority
    private String notes;

    /**
     * Enum for reservation status
     */
    public enum ReservationStatus {
        PENDING,      // Waiting in queue
        NOTIFIED,     // Patron has been notified that book is available
        READY,        // Book is ready for pickup
        COMPLETED,    // Patron has picked up the book
        CANCELLED,    // Reservation was cancelled
        EXPIRED,      // Reservation expired before pickup
        HOLD          // On hold (waiting for patron response)
    }

    /**
     * Default constructor with auto-generated ID
     */
    public Reservation(String bookId, String patronId, String branchId) {
        this.id = generateReservationId();
        this.bookId = bookId;
        this.patronId = patronId;
        this.branchId = branchId;
        this.reservationDate = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.notified = false;
        this.notificationCount = 0;
        this.status = ReservationStatus.PENDING;
        this.priority = 3; // Default medium priority

        // Set expiry date (default 7 days from reservation)
        this.expiryDate = this.reservationDate.plusDays(7);
    }

    /**
     * Full constructor with explicit ID
     */
    public Reservation(String id, String bookId, String patronId, String branchId) {
        this.id = id;
        this.bookId = bookId;
        this.patronId = patronId;
        this.branchId = branchId;
        this.reservationDate = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.notified = false;
        this.notificationCount = 0;
        this.status = ReservationStatus.PENDING;
        this.priority = 3;
        this.expiryDate = this.reservationDate.plusDays(7);
    }

    /**
     * Constructor with custom expiry date
     */
    public Reservation(String id, String bookId, String patronId, String branchId,
                       LocalDateTime expiryDate) {
        this(id, bookId, patronId, branchId);
        this.expiryDate = expiryDate;
    }

    /**
     * Generates a unique reservation ID
     */
    private String generateReservationId() {
        return "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * Checks if the reservation has expired
     */
    public boolean isExpired() {
        if (status == ReservationStatus.COMPLETED || status == ReservationStatus.CANCELLED) {
            return false;
        }
        return LocalDateTime.now().isAfter(expiryDate);
    }

    /**
     * Checks if the reservation is ready for pickup
     */
    public boolean isReadyForPickup() {
        return status == ReservationStatus.READY ||
                (status == ReservationStatus.NOTIFIED && !isExpired());
    }

    /**
     * Calculates days until expiry
     */
    public long getDaysUntilExpiry() {
        if (isExpired()) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDateTime.now(), expiryDate);
    }

    /**
     * Calculates hours until expiry
     */
    public long getHoursUntilExpiry() {
        if (isExpired()) {
            return 0;
        }
        return ChronoUnit.HOURS.between(LocalDateTime.now(), expiryDate);
    }

    /**
     * Extends the reservation expiry date
     * @param additionalDays Number of days to extend
     * @return true if extension was successful
     */
    public boolean extendExpiry(int additionalDays) {
        if (status == ReservationStatus.COMPLETED || status == ReservationStatus.CANCELLED) {
            return false;
        }

        this.expiryDate = this.expiryDate.plusDays(additionalDays);
        this.updatedAt = LocalDateTime.now();
        return true;
    }

    /**
     * Marks the reservation as completed
     */
    public void complete() {
        this.status = ReservationStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Cancels the reservation
     */
    public void cancel(String reason) {
        this.status = ReservationStatus.CANCELLED;
        this.cancellationReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Marks the reservation as ready for pickup
     */
    public void markAsReady() {
        this.status = ReservationStatus.READY;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Records a notification sent to the patron
     */
    public void recordNotification() {
        this.notified = true;
        this.notificationCount++;
        this.lastNotifiedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        if (this.status == ReservationStatus.PENDING) {
            this.status = ReservationStatus.NOTIFIED;
        }
    }

    /**
     * Updates the queue position
     */
    public void updateQueuePosition(int position) {
        this.queuePosition = String.valueOf(position);
        this.updatedAt = LocalDateTime.now();
    }

    // Standard Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
        this.updatedAt = LocalDateTime.now();
    }

    public String getBookId() {
        return bookId;
    }

    public void setBookId(String bookId) {
        this.bookId = bookId;
        this.updatedAt = LocalDateTime.now();
    }

    public String getPatronId() {
        return patronId;
    }

    public void setPatronId(String patronId) {
        this.patronId = patronId;
        this.updatedAt = LocalDateTime.now();
    }

    public String getBranchId() {
        return branchId;
    }

    public void setBranchId(String branchId) {
        this.branchId = branchId;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getReservationDate() {
        return reservationDate;
    }

    public boolean isNotified() {
        return notified;
    }

    public void setNotified(boolean notified) {
        this.notified = notified;
        if (notified) {
            this.lastNotifiedAt = LocalDateTime.now();
            this.notificationCount++;
            if (this.status == ReservationStatus.PENDING) {
                this.status = ReservationStatus.NOTIFIED;
            }
        }
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getLastNotifiedAt() {
        return lastNotifiedAt;
    }

    public void setLastNotifiedAt(LocalDateTime lastNotifiedAt) {
        this.lastNotifiedAt = lastNotifiedAt;
        this.updatedAt = LocalDateTime.now();
    }

    public int getNotificationCount() {
        return notificationCount;
    }

    public void setNotificationCount(int notificationCount) {
        this.notificationCount = notificationCount;
    }

    public String getQueuePosition() {
        return queuePosition;
    }

    public void setQueuePosition(String queuePosition) {
        this.queuePosition = queuePosition;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        if (priority < 1 || priority > 5) {
            throw new IllegalArgumentException("Priority must be between 1 and 5");
        }
        this.priority = priority;
        this.updatedAt = LocalDateTime.now();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Checks if the reservation can be renewed
     */
    public boolean canBeRenewed() {
        return status == ReservationStatus.PENDING ||
                status == ReservationStatus.NOTIFIED ||
                status == ReservationStatus.READY;
    }

    /**
     * Gets the age of the reservation in days
     */
    public long getAgeInDays() {
        return ChronoUnit.DAYS.between(reservationDate, LocalDateTime.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reservation that = (Reservation) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format(
                "Reservation{id='%s', bookId='%s', patronId='%s', branchId='%s', " +
                        "status=%s, reservationDate=%s, expiryDate=%s, notified=%s, completed=%s}",
                id, bookId, patronId, branchId, status,
                reservationDate, expiryDate, notified, completedAt != null
        );
    }

    /**
     * Returns a detailed string representation for debugging
     */
    public String toDetailedString() {
        return String.format(
                "Reservation {\n" +
                        "  id: '%s'\n" +
                        "  bookId: '%s'\n" +
                        "  patronId: '%s'\n" +
                        "  branchId: '%s'\n" +
                        "  status: %s\n" +
                        "  priority: %d\n" +
                        "  reservationDate: %s\n" +
                        "  expiryDate: %s\n" +
                        "  completedAt: %s\n" +
                        "  notified: %s\n" +
                        "  notificationCount: %d\n" +
                        "  lastNotifiedAt: %s\n" +
                        "  queuePosition: %s\n" +
                        "  cancellationReason: %s\n" +
                        "  notes: %s\n" +
                        "  createdAt: %s\n" +
                        "  updatedAt: %s\n" +
                        "}",
                id, bookId, patronId, branchId, status, priority,
                reservationDate, expiryDate, completedAt,
                notified, notificationCount, lastNotifiedAt,
                queuePosition, cancellationReason, notes,
                createdAt, updatedAt
        );
    }

    /**
     * Creates a copy of this reservation
     */
    public Reservation copy() {
        Reservation copy = new Reservation(this.id, this.bookId, this.patronId, this.branchId);
        copy.reservationDate = this.reservationDate;
        copy.expiryDate = this.expiryDate;
        copy.completedAt = this.completedAt;
        copy.lastNotifiedAt = this.lastNotifiedAt;
        copy.notificationCount = this.notificationCount;
        copy.queuePosition = this.queuePosition;
        copy.status = this.status;
        copy.cancellationReason = this.cancellationReason;
        copy.createdAt = this.createdAt;
        copy.updatedAt = this.updatedAt;
        copy.priority = this.priority;
        copy.notes = this.notes;
        copy.notified = this.notified;
        return copy;
    }

    /**
     * Builder class for creating Reservation instances
     */
    public static class Builder {
        private String id;
        private String bookId;
        private String patronId;
        private String branchId;
        private LocalDateTime expiryDate;
        private int priority = 3;
        private String notes;
        private ReservationStatus initialStatus = ReservationStatus.PENDING;

        public Builder(String bookId, String patronId, String branchId) {
            this.bookId = bookId;
            this.patronId = patronId;
            this.branchId = branchId;
        }

        public Builder withId(String id) {
            this.id = id;
            return this;
        }

        public Builder withExpiryDate(LocalDateTime expiryDate) {
            this.expiryDate = expiryDate;
            return this;
        }

        public Builder withPriority(int priority) {
            this.priority = priority;
            return this;
        }

        public Builder withNotes(String notes) {
            this.notes = notes;
            return this;
        }

        public Builder withStatus(ReservationStatus status) {
            this.initialStatus = status;
            return this;
        }

        public Reservation build() {
            Reservation reservation;
            if (id != null) {
                if (expiryDate != null) {
                    reservation = new Reservation(id, bookId, patronId, branchId, expiryDate);
                } else {
                    reservation = new Reservation(id, bookId, patronId, branchId);
                }
            } else {
                reservation = new Reservation(bookId, patronId, branchId);
                if (expiryDate != null) {
                    reservation.setExpiryDate(expiryDate);
                }
            }

            reservation.setPriority(priority);
            reservation.setNotes(notes);
            reservation.setStatus(initialStatus);

            return reservation;
        }
    }
}