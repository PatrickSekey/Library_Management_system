package strategy;

import model.Book;
import model.Patron;
import java.util.*;
import java.util.stream.Collectors;

public class AuthorBasedStrategy implements RecommendationStrategy {
    @Override
    public List<Book> recommend(Patron patron, List<Book> availableBooks) {
        Set<String> preferredAuthors = new HashSet<>(patron.getPreferredAuthors());

        return availableBooks.stream()
                .filter(book -> preferredAuthors.contains(book.getAuthor()))
                .limit(5)
                .collect(Collectors.toList());
    }
}