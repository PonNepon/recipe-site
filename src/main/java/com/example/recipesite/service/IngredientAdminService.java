package com.example.recipesite.service;

import com.example.recipesite.model.Ingredient;
import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.RecipeIngredient;
import com.example.recipesite.repository.IngredientRepository;
import com.example.recipesite.repository.RecipeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

/** Управление ингредиентами: переименование, группы, объединение дублей, удаление ненужных. */
@Service
public class IngredientAdminService {

    /** Строка таблицы: ингредиент, его группа, в скольких рецептах используется, возможный дубль. */
    public record Row(Ingredient ingredient, String group, long usage, boolean duplicate) {
    }

    private final IngredientRepository ingredients;
    private final RecipeRepository recipes;
    private final IngredientGrouper grouper;

    public IngredientAdminService(IngredientRepository ingredients, RecipeRepository recipes,
                                  IngredientGrouper grouper) {
        this.ingredients = ingredients;
        this.recipes = recipes;
        this.grouper = grouper;
    }

    private Ingredient find(Long id) {
        return ingredients.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ингредиент не найден"));
    }

    /** Название без регистра, пробелов и знаков — по нему ищем возможные дубли. */
    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("[^\\p{L}\\p{Nd}]", "");
    }

    @Transactional(readOnly = true)
    public List<Row> rows() {
        List<Ingredient> all = new ArrayList<>(ingredients.findAll());
        all.sort(Comparator.comparing(i -> i.getName().toLowerCase(Locale.ROOT)));

        Map<Long, Long> usage = new HashMap<>();
        for (Recipe recipe : recipes.findAll()) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                usage.merge(ingredient.getId(), 1L, Long::sum);
            }
        }
        Map<String, Long> sameKey = new HashMap<>();
        for (Ingredient ingredient : all) {
            sameKey.merge(key(ingredient.getName()), 1L, Long::sum);
        }

        List<Row> rows = new ArrayList<>();
        for (Ingredient ingredient : all) {
            rows.add(new Row(ingredient, grouper.groupOf(ingredient),
                    usage.getOrDefault(ingredient.getId(), 0L),
                    sameKey.get(key(ingredient.getName())) > 1));
        }
        return rows;
    }

    /** @return текст ошибки или null */
    @Transactional
    public String rename(Long id, String newName) {
        Ingredient ingredient = find(id);
        String name = newName == null ? "" : newName.trim();
        if (name.isEmpty() || name.length() > 100) {
            return "Название должно содержать от 1 до 100 символов";
        }
        for (Ingredient other : ingredients.findAll()) {
            if (!other.getId().equals(id) && other.getName().equalsIgnoreCase(name)) {
                return "Ингредиент «" + other.getName() + "» уже есть — используйте «Объединить»";
            }
        }
        ingredient.setName(name);
        return null;
    }

    /** Переносит ингредиент в группу панели; пустое значение — определять группу автоматически. */
    @Transactional
    public String setGroup(Long id, String group) {
        Ingredient ingredient = find(id);
        if (group == null || group.isBlank()) {
            ingredient.setGroupName(null);
            return null;
        }
        if (!IngredientGrouper.groupNames().contains(group)) {
            return "Неизвестная группа";
        }
        ingredient.setGroupName(group);
        return null;
    }

    /**
     * Объединяет дубли: во всех рецептах «source» заменяется на «target», после чего «source» удаляется.
     * Если в рецепте были оба, остаётся количество у «target».
     */
    @Transactional
    public String merge(Long sourceId, Long targetId) {
        if (sourceId.equals(targetId)) {
            return "Нельзя объединить ингредиент с самим собой";
        }
        Ingredient source = find(sourceId);
        Ingredient target = find(targetId);

        Set<Recipe> affected = new LinkedHashSet<>(recipes.findDistinctByIngredientsId(sourceId));
        affected.addAll(recipes.findDistinctByItemsIngredientId(sourceId));

        for (Recipe recipe : affected) {
            recipe.getIngredients().remove(source);
            recipe.getIngredients().add(target);

            boolean hasTarget = recipe.getItems().stream()
                    .anyMatch(item -> item.getIngredient().getId().equals(targetId));
            for (RecipeIngredient item : new ArrayList<>(recipe.getItems())) {
                if (item.getIngredient().getId().equals(sourceId)) {
                    if (hasTarget) {
                        recipe.getItems().remove(item);
                    } else {
                        item.setIngredient(target);
                        hasTarget = true;
                    }
                }
            }
        }
        ingredients.flush();
        ingredients.delete(source);
        return null;
    }

    /** Удаляет ингредиент, только если он не используется ни в одном рецепте. */
    @Transactional
    public String delete(Long id) {
        Ingredient ingredient = find(id);
        if (recipes.existsByIngredientsId(id) || recipes.existsByItemsIngredientId(id)) {
            return "Ингредиент используется в рецептах — сначала объедините его с другим";
        }
        ingredients.delete(ingredient);
        return null;
    }
}