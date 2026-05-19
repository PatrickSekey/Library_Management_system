package strategy;

import model.Book;
import model.Patron;
import java.util.*;
import java.util.stream.Collectors;

public class HybridRecommendationStrategy implements RecommendationStrategy {
    private List<RecommendationStrategy> strategies;

    public HybridRecommendationStrategy() {
        this.strategies = Arrays.asList(
                new GenreBasedStrategy(),
                new AuthorBasedStrategy()
        );
    }

    @Override
    public List<Book> recommend(Patron patron, List<Book> availableBooks) {
        Set<Book> recommendations = new LinkedHashSet<>();

        for (RecommendationStrategy strategy : strategies) {
            recommendations.addAll(strategy.recommend(patron, availableBooks));
            if (recommendations.size() >= 10) break;
        }

        return new ArrayList<>(recommendations).subList(0, Math.min(10, recommendations.size()));
    }
}
