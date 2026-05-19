# Library Management System

A comprehensive Library Management System implemented in Java, demonstrating Object-Oriented Programming principles, SOLID principles, and various design patterns.

## Features

### Core Features
- **Book Management**: Add, remove, update, and search books
- **Patron Management**: Register patrons and track borrowing history
- **Lending Process**: Checkout and return books with due dates
- **Inventory Management**: Track book availability across branches

### Advanced Features
- **Multi-branch Support**: Manage multiple library locations
- **Book Transfer**: Transfer books between branches
- **Reservation System**: Reserve checked-out books with notifications
- **Recommendation System**: Personalized book recommendations

## Design Patterns Used

1. **Factory Pattern** (`LibraryFactory`)
    - Centralized object creation
    - Ensures consistent ID generation

2. **Observer Pattern** (`PatronNotifier`, `Observer`)
    - Notifies patrons when reserved books become available
    - Decouples notification logic from core business logic

3. **Strategy Pattern** (`RecommendationStrategy`, implementations)
    - Pluggable recommendation algorithms
    - Easy to add new recommendation strategies

## SOLID Principles Applied

- **Single Responsibility**: Each class has one reason to change (BookRepository handles only book storage)
- **Open/Closed**: Recommendation strategies can be extended without modifying existing code
- **Liskov Substitution**: All strategy implementations can be used interchangeably
- **Interface Segregation**: Small, focused interfaces (Observer, RecommendationStrategy)
- **Dependency Inversion**: Services depend on abstractions (repositories) not concrete implementations

## Class Diagram
