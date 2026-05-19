package service;

import model.Book;
import model.Patron;
import repository.BookRepository;
import strategy.RecommendationStrategy;
import strategy.HybridRecommendationStrategy;
import java.util.List;

public class RecommendationService {
    private final BookRepository bookRepository;
    private RecommendationStrategy recommendationStrategy;

    public RecommendationService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
        this.recommendationStrategy = new HybridRecommendationStrategy();
    }

    public void setRecommendationStrategy(RecommendationStrategy strategy) {
        this.recommendationStrategy = strategy;
    }

    public List<Book> getRecommendations(Patron patron) {
        List<Book> availableBooks = bookRepository.findAll().stream()
                .filter(book -> book.getStatus() == enums.BookStatus.AVAILABLE)
                .toList();

        return recommendationStrategy.recommend(patron, availableBooks);
    }
}