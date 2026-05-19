package strategy;

import model.Book;
import model.Patron;
import java.util.*;
import java.util.stream.Collectors;

public class GenreBasedStrategy implements RecommendationStrategy {
    @Override
    public List<Book> recommend(Patron patron, List<Book> availableBooks) {
        Set<String> preferredGenres = new HashSet<>(patron.getPreferredGenres());

        return availableBooks.stream()
                .filter(book -> preferredGenres.contains(extractGenre(book)))
                .limit(5)
                .collect(Collectors.toList());
    }

    private String extractGenre(Book book) {
        // Simplified genre extraction - in reality would use book metadata
        return "Fiction"; // Placeholder
    }
}
