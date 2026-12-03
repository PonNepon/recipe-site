package com.example.recipesite.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "recipes")
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(length = 8000)
    private String instructions;

    private int cookingTimeMinutes = 30;

    /** На сколько порций рассчитаны количества ингредиентов (null у старых записей = 2) */
    private Integer servings;

    /** Автор рецепта-предложения; null — рецепт добавил администратор */
    @ManyToOne
    @JoinColumn(name = "author_id")
    private User author;

    /** Статус модерации; null у старых записей = опубликован */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RecipeStatus status;

    @Column(length = 500)
    private String rejectReason;

    /** Ингредиенты, как их ввёл автор («Название | число | единица»), пока рецепт на модерации */
    @Column(length = 4000)
    private String draftAmounts;

    /** «Совет Бабы Шуры» к рецепту (null — показываем общий совет) */
    @Column(length = 600)
    private String tip;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    /** Ключевая связь «многие-ко-многим»: рецепт <-> ингредиенты (по ней работает поиск) */
    @ManyToMany
    @JoinTable(name = "recipe_ingredients",
            joinColumns = @JoinColumn(name = "recipe_id"),
            inverseJoinColumns = @JoinColumn(name = "ingredient_id"))
    private Set<Ingredient> ingredients = new HashSet<>();

    /** Количества ингредиентов («4 шт.», «200 мл») — для показа и пересчёта порций */
    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RecipeIngredient> items = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    private List<Review> reviews = new ArrayList<>();

    @ManyToMany(mappedBy = "favorites")
    private Set<User> favoritedBy = new HashSet<>();

    /** Папки избранного, в которые рецепт добавили пользователи */
    @ManyToMany(mappedBy = "recipes")
    private Set<FavoriteFolder> folders = new HashSet<>();

    public Recipe() {
    }

    /** Средняя оценка по отзывам (0, если отзывов нет) */
    public double getAverageRating() {
        return reviews.stream().mapToInt(Review::getRating).average().orElse(0);
    }

    /** Текст для поля «Количество»: по строке на ингредиент (для рецептов на модерации — как ввёл автор) */
    public String getAmountsText() {
        if (!items.isEmpty()) {
            return items.stream().map(RecipeIngredient::toLine).collect(Collectors.joining("\n"));
        }
        return draftAmounts == null ? "" : draftAmounts;
    }

    public boolean isApproved() {
        return getStatus() == RecipeStatus.APPROVED;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public int getCookingTimeMinutes() { return cookingTimeMinutes; }
    public void setCookingTimeMinutes(int cookingTimeMinutes) { this.cookingTimeMinutes = cookingTimeMinutes; }
    public int getServings() { return (servings == null || servings < 1) ? 2 : servings; }
    public void setServings(int servings) { this.servings = Math.max(1, servings); }
    public User getAuthor() { return author; }
    public void setAuthor(User author) { this.author = author; }
    public RecipeStatus getStatus() { return status == null ? RecipeStatus.APPROVED : status; }
    public void setStatus(RecipeStatus status) { this.status = status; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public String getTip() { return tip; }
    public void setTip(String tip) { this.tip = tip; }
    public String getDraftAmounts() { return draftAmounts; }
    public void setDraftAmounts(String draftAmounts) { this.draftAmounts = draftAmounts; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public Set<Ingredient> getIngredients() { return ingredients; }
    public void setIngredients(Set<Ingredient> ingredients) { this.ingredients = ingredients; }
    public List<RecipeIngredient> getItems() { return items; }
    public List<Review> getReviews() { return reviews; }
    public void setReviews(List<Review> reviews) { this.reviews = reviews; }
    public Set<User> getFavoritedBy() { return favoritedBy; }
    public Set<FavoriteFolder> getFolders() { return folders; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Recipe other)) return false;
        return getId() != null && getId().equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Recipe.class.hashCode();
    }
}