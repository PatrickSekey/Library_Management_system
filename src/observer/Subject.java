package observer;

import java.util.List;

/**
 * Subject interface for the Observer design pattern.
 * Subjects maintain a list of observers and notify them of state changes.
 */
public interface Subject {
    /**
     * Attaches an observer to this subject
     * @param observer The observer to attach
     */
    void attach(Observer observer);

    /**
     * Detaches an observer from this subject
     * @param observer The observer to detach
     */
    void detach(Observer observer);

    /**
     * Notifies all attached observers of a state change
     * @param message The notification message
     */
    void notifyObservers(String message);

    /**
     * Gets all attached observers
     * @return List of observers
     */
    List<Observer> getObservers();
}