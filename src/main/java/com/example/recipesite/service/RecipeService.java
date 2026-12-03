package com.example.recipesite.service;

import com.example.recipesite.model.*;
import com.example.recipesite.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecipeService {

    /** Продукты, которые считаем «всегда есть дома» — их не показываем в блоке «Чего не хватает». */
    private static final Set<String> STAPLES = Set.of("соль", "вода", "перец чёрный");

    private final RecipeRepository recipes;
    private final CategoryRepository categories;
    private final IngredientRepository ingredients;
    private final UserRepository users;
    private final ReviewRepository reviews;

    public RecipeService(RecipeRepository recipes, CategoryRepository categories,
                         IngredientRepository ingredients, UserRepository users,
                         ReviewRepository reviews) {
        this.recipes = recipes;
        this.categories = categories;
        this.ingredients = ingredients;
        this.users = users;
        this.reviews = reviews;
    }

    // ---------- поиск ----------

    /**
     * Поиск рецептов.
     *
     * @param ingredientIds выбранные ингредиенты («что есть в холодильнике»)
     * @param matchAll      true — в рецепте должны быть ВСЕ выбранные ингредиенты, false — хотя бы один
     * @param sort          match (по числу совпадений), title, time или rating
     * @param query         часть названия рецепта (пусто — не учитывать)
     * @param excludedIds   ингредиенты, которых в рецепте быть не должно
     * @param maxTime       максимальное время приготовления в минутах (null — любое)
     */
    @Transactional(readOnly = true)
    public List<Recipe> search(Collection<Long> ingredientIds, Long categoryId, boolean matchAll,
                               String sort, String query, Collection<Long> excludedIds, Integer maxTime) {
        Set<Long> ids = ingredientIds == null ? Set.of() : new HashSet<>(ingredientIds);
        Set<Long> excluded = excludedIds == null ? Set.of() : new HashSet<>(excludedIds);
        List<Recipe> result;

        if (ids.isEmpty()) {
            result = new ArrayList<>(recipes.findAll());
        } else if (matchAll) {
            result = new ArrayList<>(recipes.findContainingAll(ids, ids.size()));
        } else {
            result = new ArrayList<>(recipes.findContainingAny(ids));
        }

        String text = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        result = new ArrayList<>(result.stream()
                .filter(Recipe::isApproved)
                .filter(r -> categoryId == null
                        || (r.getCategory() != null && categoryId.equals(r.getCategory().getId())))
                .filter(r -> text.isEmpty() || r.getTitle().toLowerCase(Locale.ROOT).contains(text))
                .filter(r -> maxTime == null || r.getCookingTimeMinutes() <= maxTime)
                .filter(r -> excluded.isEmpty()
                        || r.getIngredients().stream().noneMatch(i -> excluded.contains(i.getId())))
                .toList());

        Comparator<Recipe> byTitle = Comparator.comparing(Recipe::getTitle, String.CASE_INSENSITIVE_ORDER);
        String mode = (sort == null || sort.isBlank()) ? "match" : sort;
        // без выбранных ингредиентов сортировать по совпадениям нечего — сортируем по названию
        if (mode.equals("match") && ids.isEmpty()) {
            mode = "title";
        }

        Comparator<Recipe> comparator = switch (mode) {
            case "title" -> byTitle;
            case "time" -> Comparator.comparingInt(Recipe::getCookingTimeMinutes).thenComparing(byTitle);
            case "rating" -> Comparator.comparingDouble((Recipe r) -> r.getAverageRating())
                    .reversed().thenComparing(byTitle);
            default -> Comparator.comparingLong((Recipe r) -> countMatches(r, ids))
                    .reversed()
                    .thenComparingInt(r -> r.getIngredients().size())
                    .thenComparing(byTitle);
        };
        result.sort(comparator);
        return result;
    }

    private long countMatches(Recipe recipe, Set<Long> ids) {
        return recipe.getIngredients().stream().filter(i -> ids.contains(i.getId())).count();
    }

    /** Для каждого рецепта — сколько выбранных ингредиентов в нём есть (id рецепта -> число). */
    @Transactional(readOnly = true)
    public Map<Long, Long> matchCounts(Collection<Recipe> found, Set<Long> ids) {
        Map<Long, Long> counts = new HashMap<>();
        if (ids.isEmpty()) {
            return counts;
        }
        for (Recipe r : found) {
            counts.put(r.getId(), countMatches(r, ids));
        }
        return counts;
    }

    /**
     * «Чего не хватает»: для каждого рецепта — названия ингредиентов, которых нет среди выбранных
     * (id рецепта -> список названий). Соль, воду и чёрный перец не считаем.
     */
    @Transactional(readOnly = true)
    public Map<Long, List<String>> missingIngredients(Collection<Recipe> found, Set<Long> ids) {
        Map<Long, List<String>> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Recipe r : found) {
            List<String> missing = r.getIngredients().stream()
                    .filter(i -> !ids.contains(i.getId()))
                    .map(Ingredient::getName)
                    .filter(name -> !STAPLES.contains(name.toLowerCase(Locale.ROOT)))
                    .sorted()
                    .toList();
            result.put(r.getId(), missing);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Recipe getOrThrow(Long id) {
        return recipes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
    }

    /**
     * Топ рецептов по числу добавлений в избранное (по всем пользователям).
     * При равенстве выше рецепт с лучшей средней оценкой. Рецепты без избранного не попадают в рейтинг.
     */
    @Transactional(readOnly = true)
    public List<TopRecipe> topByFavorites(int limit) {
        List<Recipe> all = new ArrayList<>(recipes.findAll().stream().filter(Recipe::isApproved).toList());
        all.sort(Comparator
                .comparingInt((Recipe r) -> r.getFavoritedBy().size()).reversed()
                .thenComparing(Comparator.comparingDouble((Recipe r) -> r.getAverageRating()).reversed())
                .thenComparing(Recipe::getTitle));

        List<TopRecipe> result = new ArrayList<>();
        for (Recipe r : all) {
            int favorites = r.getFavoritedBy().size();
            if (favorites == 0 || result.size() >= limit) {
                break;
            }
            result.add(new TopRecipe(result.size() + 1, r, favorites));
        }
        return result;
    }

    // ---------- админ: рецепты ----------

    /** Короткая версия (без количества ингредиентов) — используется при заполнении тестовых данных. */
    @Transactional
    public Recipe save(Long id, String title, String description, String instructions,
                       int cookingTimeMinutes, Long categoryId,
                       Collection<Long> ingredientIds, String newIngredients) {
        return save(id, title, description, instructions, cookingTimeMinutes, categoryId,
                ingredientIds, newIngredients, null, null);
    }

    /**
     * Создание и изменение рецепта.
     *
     * @param servings    на сколько порций рассчитаны количества (null — не менять)
     * @param amountsText строки «Название | количество | единица»; null — количества не трогать
     */
    @Transactional
    public Recipe save(Long id, String title, String description, String instructions,
                       int cookingTimeMinutes, Long categoryId,
                       Collection<Long> ingredientIds, String newIngredients,
                       Integer servings, String amountsText) {
        Recipe recipe = (id == null)
                ? new Recipe()
                : recipes.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));

        recipe.setTitle(title.trim());
        recipe.setDescription(description);
        recipe.setInstructions(instructions);
        recipe.setCookingTimeMinutes(cookingTimeMinutes);
        if (servings != null) {
            recipe.setServings(servings);
        }
        recipe.setCategory(categoryId == null ? null : categories.findById(categoryId).orElse(null));

        Set<Ingredient> selected = new HashSet<>();
        if (ingredientIds != null) {
            selected.addAll(ingredients.findAllById(ingredientIds));
        }
        if (newIngredients != null) {
            for (String raw : newIngredients.split(",")) {
                String name = raw.trim();
                if (name.isEmpty()) {
                    continue;
                }
                selected.add(ingredients.findByNameIgnoreCase(name)
                        .orElseGet(() -> ingredients.save(new Ingredient(name))));
            }
        }
        recipe.getIngredients().clear();
        recipe.getIngredients().addAll(selected);

        Recipe saved = recipes.save(recipe);
        if (amountsText != null) {
            syncItems(saved, amountsText);
        }
        return saved;
    }

    /** Задаёт количества ингредиентов и число порций для уже существующего рецепта. */
    @Transactional
    public void applyAmounts(Recipe recipe, int servings, String amountsText) {
        Recipe managed = recipes.findById(recipe.getId()).orElseThrow();
        managed.setServings(servings);
        syncItems(managed, amountsText);
    }

    /**
     * Пересобирает список количеств рецепта из текста «Название | количество | единица».
     * Ингредиенты из текста добавляются к рецепту (если их там не было), а ингредиенты рецепта,
     * для которых строки нет, получают «по вкусу».
     */
    private void syncItems(Recipe recipe, String text) {
        List<RecipeIngredient> fresh = new ArrayList<>();
        Set<Long> used = new HashSet<>();

        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\\|", -1);
            String name = parts[0].trim();
            if (name.isEmpty()) {
                continue;
            }
            Double amount = null;
            if (parts.length > 1 && !parts[1].isBlank()) {
                try {
                    amount = Double.parseDouble(parts[1].trim().replace(',', '.'));
                } catch (NumberFormatException ignored) {
                    // непонятное число — оставляем «по вкусу»
                }
            }
            String unit = parts.length > 2 ? parts[2].trim() : "";

            Ingredient ingredient = ingredients.findByNameIgnoreCase(name)
                    .orElseGet(() -> ingredients.save(new Ingredient(name)));
            if (!used.add(ingredient.getId())) {
                continue; // повтор одного и того же ингредиента
            }
            recipe.getIngredients().add(ingredient);
            fresh.add(new RecipeIngredient(recipe, ingredient, amount, unit));
        }

        recipe.getIngredients().stream()
                .filter(i -> !used.contains(i.getId()))
                .sorted(Comparator.comparing(Ingredient::getName))
                .forEach(i -> fresh.add(new RecipeIngredient(recipe, i, null, "по вкусу")));

        recipe.getItems().clear();
        recipe.getItems().addAll(fresh);
    }

    @Transactional
    public void deleteRecipe(Long id) {
        Recipe recipe = getOrThrow(id);
        // убираем рецепт из избранного у всех пользователей (иначе нарушится внешний ключ)
        for (User u : new ArrayList<>(recipe.getFavoritedBy())) {
            u.getFavorites().remove(recipe);
        }
        // ...и из папок избранного
        for (FavoriteFolder f : new ArrayList<>(recipe.getFolders())) {
            f.getRecipes().remove(recipe);
        }
        recipes.delete(recipe); // отзывы и количества удалятся каскадом
    }

    // ---------- админ: категории ----------

    /** @return false, если категория с таким именем уже есть или имя пустое */
    @Transactional
    public boolean addCategory(String name) {
        if (name == null || name.isBlank() || categories.findByNameIgnoreCase(name.trim()).isPresent()) {
            return false;
        }
        categories.save(new Category(name.trim()));
        return true;
    }

    /** @return false, если в категории ещё есть рецепты */
    @Transactional
    public boolean deleteCategory(Long id) {
        if (recipes.existsByCategoryId(id)) {
            return false;
        }
        categories.deleteById(id);
        return true;
    }

    // ---------- пользователь: избранное и отзывы ----------

    @Transactional
    public boolean toggleFavorite(String username, Long recipeId) {
        User user = users.findByUsername(username).orElseThrow();
        Recipe recipe = getOrThrow(recipeId);
        if (!recipe.isApproved()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден");
        }
        if (user.getFavorites().contains(recipe)) {
            user.getFavorites().remove(recipe);
            // убранный из избранного рецепт пропадает и из папок этого пользователя
            for (FavoriteFolder f : new ArrayList<>(recipe.getFolders())) {
                if (f.getOwner().getId().equals(user.getId())) {
                    f.getRecipes().remove(recipe);
                }
            }
            return false;
        }
        user.getFavorites().add(recipe);
        return true;
    }

    @Transactional(readOnly = true)
    public boolean isFavorite(String username, Long recipeId) {
        return users.findByUsername(username)
                .map(u -> u.getFavorites().stream().anyMatch(r -> r.getId().equals(recipeId)))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<Recipe> getFavorites(String username) {
        User user = users.findByUsername(username).orElseThrow();
        List<Recipe> list = new ArrayList<>(user.getFavorites());
        list.sort(Comparator.comparing(Recipe::getTitle));
        return list;
    }

    /** @return false, если пользователь уже оставлял отзыв на этот рецепт (один отзыв на рецепт) */
    @Transactional
    public boolean addReview(String username, Long recipeId, int rating, String text) {
        Recipe recipe = getOrThrow(recipeId);
        if (!recipe.isApproved()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден");
        }
        if (reviews.findByAuthorUsernameAndRecipeId(username, recipeId).isPresent()) {
            return false;
        }
        Review review = new Review();
        review.setAuthor(users.findByUsername(username).orElseThrow());
        review.setRecipe(recipe);
        review.setRating(Math.max(1, Math.min(5, rating)));
        review.setText(text == null ? "" : text.trim());
        reviews.save(review);
        return true;
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        reviews.deleteById(reviewId);
    }

    /** Ответ админа на отзыв. Пустой текст удаляет ответ. */
    @Transactional
    public void replyToReview(Long reviewId, String reply) {
        Review review = reviews.findById(reviewId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Отзыв не найден"));
        if (reply == null || reply.isBlank()) {
            review.setAdminReply(null);
            review.setRepliedAt(null);
            review.setReplySeen(null);
        } else {
            review.setAdminReply(reply.trim());
            review.setRepliedAt(LocalDateTime.now());
            review.setReplySeen(false); // автору покажем уведомление «Баба Шура ответила»
        }
    }
}