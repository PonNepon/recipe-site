package com.example.recipesite.service;

import com.example.recipesite.model.Review;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.ReviewRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Личный кабинет: свои отзывы, уведомления об ответах, смена пароля. */
@Service
public class AccountService {

    private final ReviewRepository reviews;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AccountService(ReviewRepository reviews, UserRepository users, PasswordEncoder encoder) {
        this.reviews = reviews;
        this.users = users;
        this.encoder = encoder;
    }

    // ---------- отзывы ----------

    @Transactional(readOnly = true)
    public List<Review> myReviews(String username) {
        return reviews.findByAuthorUsernameOrderByCreatedAtDesc(username);
    }

    /** Отзыв пользователя на рецепт или null, если он ещё не отзывался */
    @Transactional(readOnly = true)
    public Review findMyReview(String username, Long recipeId) {
        return reviews.findByAuthorUsernameAndRecipeId(username, recipeId).orElse(null);
    }

    /** Редактирование своего отзыва. @return id рецепта */
    @Transactional
    public Long editReview(String username, Long reviewId, int rating, String text) {
        Review review = ownReview(username, reviewId);
        review.setRating(Math.max(1, Math.min(5, rating)));
        review.setText(text == null ? "" : text.trim());
        review.setEditedAt(LocalDateTime.now());
        return review.getRecipe().getId();
    }

    /** Удаление своего отзыва. @return id рецепта */
    @Transactional
    public Long deleteReview(String username, Long reviewId) {
        Review review = ownReview(username, reviewId);
        Long recipeId = review.getRecipe().getId();
        reviews.delete(review);
        return recipeId;
    }

    private Review ownReview(String username, Long reviewId) {
        Review review = reviews.findById(reviewId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Отзыв не найден"));
        if (!review.getAuthor().getUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Это не ваш отзыв");
        }
        return review;
    }

    // ---------- уведомления «Баба Шура ответила» ----------

    @Transactional(readOnly = true)
    public long unreadReplies(String username) {
        return reviews.countByAuthorUsernameAndReplySeenFalse(username);
    }

    /** id отзывов, на которые есть новый (ещё не просмотренный) ответ админа */
    @Transactional(readOnly = true)
    public Set<Long> unseenReplyIds(String username) {
        Set<Long> ids = new HashSet<>();
        for (Review r : reviews.findByAuthorUsernameAndReplySeenFalse(username)) {
            if (r.getAdminReply() != null) {
                ids.add(r.getId());
            }
        }
        return ids;
    }

    @Transactional
    public void markRepliesSeen(String username) {
        for (Review r : reviews.findByAuthorUsernameAndReplySeenFalse(username)) {
            r.setReplySeen(true);
        }
    }

    // ---------- пароль ----------

    /** @return текст ошибки или null, если пароль успешно изменён */
    @Transactional
    public String changePassword(String username, String current, String newPassword, String confirm) {
        User user = users.findByUsername(username).orElseThrow();
        if (!encoder.matches(current, user.getPassword())) {
            return "Текущий пароль указан неверно";
        }
        if (newPassword.length() < 6) {
            return "Новый пароль должен содержать не менее 6 символов";
        }
        if (!newPassword.equals(confirm)) {
            return "Новый пароль и подтверждение не совпадают";
        }
        if (encoder.matches(newPassword, user.getPassword())) {
            return "Новый пароль совпадает со старым";
        }
        user.setPassword(encoder.encode(newPassword));
        return null;
    }
}