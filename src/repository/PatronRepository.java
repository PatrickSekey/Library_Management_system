package repository;

import model.Patron;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PatronRepository {
    private final Map<String, Patron> patronsById;
    private final Map<String, Patron> patronsByEmail;

    public PatronRepository() {
        this.patronsById = new ConcurrentHashMap<>();
        this.patronsByEmail = new ConcurrentHashMap<>();
    }

    public void save(Patron patron) {
        patronsById.put(patron.getId(), patron);
        patronsByEmail.put(patron.getEmail(), patron);
    }

    public Optional<Patron> findById(String id) {
        return Optional.ofNullable(patronsById.get(id));
    }

    public Optional<Patron> findByEmail(String email) {
        return Optional.ofNullable(patronsByEmail.get(email));
    }

    public List<Patron> findAll() {
        return new ArrayList<>(patronsById.values());
    }

    public void delete(String id) {
        Patron patron = patronsById.remove(id);
        if (patron != null) {
            patronsByEmail.remove(patron.getEmail());
        }
    }

    public boolean exists(String id) {
        return patronsById.containsKey(id);
    }

    public void update(Patron patron) {
        patronsById.put(patron.getId(), patron);
        patronsByEmail.put(patron.getEmail(), patron);
    }
}
