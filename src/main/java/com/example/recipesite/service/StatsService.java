package com.example.recipesite.service;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.Review;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.RecipeRepository;
import com.example.recipesite.repository.ReviewRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/** Данные для графиков на дашборде администратора. */
@Service
public class StatsService {

    public record DayPoint(String date, long count) {
    }

    public record DiscussedRecipe(Long id, String title, int reviews, double rating) {
    }

    public record Stats(int days, List<DayPoint> newUsers, List<DayPoint> newReviews,
                        List<DiscussedRecipe> discussed) {
    }

    private final UserRepository users;
    private final ReviewRepository reviews;
    private final RecipeRepository recipes;

    public StatsService(UserRepository users, ReviewRepository reviews, RecipeRepository recipes) {
        this.users = users;
        this.reviews = reviews;
        this.recipes = recipes;
    }

    @Transactional(readOnly = true)
    public Stats stats(int days) {
        int n = Math.max(1, Math.min(90, days));
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(n - 1L);

        Map<LocalDate, Long> userCounts = new HashMap<>();
        for (User u : users.findAll()) {
            if (u.getCreatedAt() != null) {
                userCounts.merge(u.getCreatedAt().toLocalDate(), 1L, Long::sum);
            }
        }
        Map<LocalDate, Long> reviewCounts = new HashMap<>();
        for (Review r : reviews.findAll()) {
            reviewCounts.merge(r.getCreatedAt().toLocalDate(), 1L, Long::sum);
        }

        List<DayPoint> newUsers = new ArrayList<>();
        List<DayPoint> newReviews = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(today); day = day.plusDays(1)) {
            newUsers.add(new DayPoint(day.toString(), userCounts.getOrDefault(day, 0L)));
            newReviews.add(new DayPoint(day.toString(), reviewCounts.getOrDefault(day, 0L)));
        }

        List<DiscussedRecipe> discussed = recipes.findAll().stream()
                .filter(Recipe::isApproved)
                .filter(r -> !r.getReviews().isEmpty())
                .sorted(Comparator.comparingInt((Recipe r) -> r.getReviews().size()).reversed()
                        .thenComparing(Comparator.comparingDouble((Recipe r) -> r.getAverageRating()).reversed())
                        .thenComparing(Recipe::getTitle))
                .limit(10)
                .map(r -> new DiscussedRecipe(r.getId(), r.getTitle(), r.getReviews().size(),
                        Math.round(r.getAverageRating() * 10) / 10.0))
                .toList();

        return new Stats(n, newUsers, newReviews, discussed);
    }
}