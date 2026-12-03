package com.example.recipesite.config;

import com.example.recipesite.model.Review;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.ReviewRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * Заполняет дату регистрации у пользователей, созданных до появления этого поля (нужна для графика
 * «Новые пользователи»). Для тестовых пользователей дата ставится чуть раньше их первого отзыва;
 * если отзывов нет — случайная дата за последние 45 дней. Новые пользователи получают настоящую дату сами.
 */
@Component
@Order(4)
public class UserDatesInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final ReviewRepository reviews;

    public UserDatesInitializer(UserRepository users, ReviewRepository reviews) {
        this.users = users;
        this.reviews = reviews;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Random rnd = new Random(2026);
        LocalDateTime now = LocalDateTime.now();

        for (User user : users.findAll()) {
            if (user.getCreatedAt() != null) {
                continue;
            }
            List<Review> own = reviews.findByAuthorUsernameOrderByCreatedAtDesc(user.getUsername());
            LocalDateTime date;
            if (!own.isEmpty()) {
                // последний элемент — самый ранний отзыв
                date = own.get(own.size() - 1).getCreatedAt().minusDays(1 + rnd.nextInt(7)).minusHours(rnd.nextInt(24));
            } else {
                date = now.minusDays(rnd.nextInt(45)).minusHours(rnd.nextInt(24));
            }
            user.setCreatedAt(date.isAfter(now) ? now : date);
        }
    }
}