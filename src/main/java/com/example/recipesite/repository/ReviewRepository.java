package com.example.recipesite.repository;

import com.example.recipesite.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByAuthorUsernameOrderByCreatedAtDesc(String username);

    Optional<Review> findByAuthorUsernameAndRecipeId(String username, Long recipeId);

    /** Отзывы автора, на которые админ ответил, а автор ещё не видел ответ */
    List<Review> findByAuthorUsernameAndReplySeenFalse(String username);

    long countByAuthorUsernameAndReplySeenFalse(String username);
}