package com.example.recipesite.service;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.RecipeStatus;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.CategoryRepository;
import com.example.recipesite.repository.RecipeRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Рецепты, которые предлагают пользователи, и их модерация администратором. */
@Service
public class UserRecipeService {

    private final RecipeRepository recipes;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final RecipeService recipeService;

    public UserRecipeService(RecipeRepository recipes, UserRepository users,
                             CategoryRepository categories, RecipeService recipeService) {
        this.recipes = recipes;
        this.users = users;
        this.categories = categories;
        this.recipeService = recipeService;
    }

    // ---------- пользователь ----------

    @Transactional(readOnly = true)
    public List<Recipe> myRecipes(String username) {
        return recipes.findByAuthorUsernameOrderByIdDesc(username);
    }

    /** Свой неопубликованный рецепт (для редактирования). */
    @Transactional(readOnly = true)
    public Recipe getEditable(String username, Long id) {
        Recipe recipe = recipes.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        checkEditable(recipe, username);
        return recipe;
    }

    private void checkEditable(Recipe recipe, String username) {
        if (recipe.getAuthor() == null || !recipe.getAuthor().getUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Это не ваш рецепт");
        }
        if (recipe.isApproved()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Опубликованный рецепт изменить нельзя");
        }
    }

    /** Создаёт или обновляет рецепт пользователя; в любом случае отправляет его на модерацию. */
    @Transactional
    public Recipe saveOwn(String username, Long id, String title, String description, String instructions,
                          int cookingTimeMinutes, Long categoryId, Integer servings, String amountsText) {
        User author = users.findByUsername(username).orElseThrow();
        Recipe recipe;
        if (id == null) {
            recipe = new Recipe();
            recipe.setAuthor(author);
        } else {
            recipe = recipes.findById(id).orElseThrow(
                    () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
            checkEditable(recipe, username);
        }
        recipe.setTitle(title.trim());
        recipe.setDescription(description.trim());
        recipe.setInstructions(instructions.trim());
        recipe.setCookingTimeMinutes(Math.max(1, cookingTimeMinutes));
        recipe.setServings(servings == null ? 4 : servings);
        recipe.setCategory(categoryId == null ? null : categories.findById(categoryId).orElse(null));
        recipe.setDraftAmounts(amountsText.trim());
        recipe.setStatus(RecipeStatus.PENDING);
        recipe.setRejectReason(null);
        return recipes.save(recipe);
    }

    @Transactional
    public void deleteOwn(String username, Long id) {
        Recipe recipe = recipes.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        checkEditable(recipe, username);
        recipes.delete(recipe);
    }

    // ---------- администратор ----------

    @Transactional(readOnly = true)
    public List<Recipe> pending() {
        return recipes.findByStatusOrderByIdAsc(RecipeStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long pendingCount() {
        return recipes.countByStatus(RecipeStatus.PENDING);
    }

    /** Публикует рецепт: ингредиенты из черновика превращаются в настоящие. */
    @Transactional
    public void approve(Long id) {
        Recipe recipe = recipes.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        String draft = recipe.getDraftAmounts();
        if (recipe.getItems().isEmpty() && draft != null && !draft.isBlank()) {
            recipeService.applyAmounts(recipe, recipe.getServings(), draft);
        }
        recipe.setStatus(RecipeStatus.APPROVED);
        recipe.setRejectReason(null);
        recipe.setDraftAmounts(null);
    }

    @Transactional
    public void reject(Long id, String reason) {
        Recipe recipe = recipes.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        String text = reason == null ? "" : reason.trim();
        recipe.setStatus(RecipeStatus.REJECTED);
        recipe.setRejectReason(text.isEmpty() ? "Причина не указана" : text);
    }
}