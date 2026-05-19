package observer;

import model.Patron;
import java.util.logging.Logger;

public class PatronNotifier implements Observer {
    private Patron patron;
    private static final Logger logger = Logger.getLogger(PatronNotifier.class.getName());

    public PatronNotifier(Patron patron) {
        this.patron = patron;
    }

    @Override
    public void update(String message) {
        // In a real system, this would send email/SMS
        logger.info(String.format("Notification sent to %s (%s): %s",
                patron.getName(), patron.getEmail(), message));
        System.out.printf("[NOTIFICATION] To: %s - %s%n", patron.getEmail(), message);
    }
}