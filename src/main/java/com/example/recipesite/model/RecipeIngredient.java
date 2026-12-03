package com.example.recipesite.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Количество конкретного ингредиента в конкретном рецепте (на базовое число порций рецепта).
 * Например: «Яйца — 4 шт.» или «Соль — по вкусу» (тогда amount = null).
 * Для поиска по ингредиентам по-прежнему используется связь Recipe.ingredients.
 */
@Entity
@Table(name = "recipe_amounts")
public class RecipeIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipe_id")
    private Recipe recipe;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    /** Количество; null — «по вкусу» */
    @Column(name = "qty")
    private Double amount;

    /** Единица измерения: г, мл, шт., ст. л., ч. л. ... (или текст вроде «по вкусу») */
    @Column(name = "qty_unit", length = 40)
    private String unit;

    public RecipeIngredient() {
    }

    public RecipeIngredient(Recipe recipe, Ingredient ingredient, Double amount, String unit) {
        this.recipe = recipe;
        this.ingredient = ingredient;
        this.amount = amount;
        this.unit = unit;
    }

    /** Текст для показа на странице: «4 шт.», «1½ ст. л.», «по вкусу». */
    public String getDisplay() {
        if (amount == null) {
            return (unit == null || unit.isBlank()) ? "по вкусу" : unit.trim();
        }
        return formatAmount(amount, unit);
    }

    /** Строка для поля редактирования в админке: «Яйца | 4 | шт.» */
    public String toLine() {
        String number = amount == null ? "" : BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
        return ingredient.getName() + " | " + number + " | " + (unit == null ? "" : unit);
    }

    /**
     * Красивое округление количества. Граммы и миллилитры — до целых (от 100 — до 5),
     * остальное — до четвертинок (¼, ½, ¾). Тот же алгоритм повторён в JavaScript на странице рецепта.
     */
    public static String formatAmount(double value, String unit) {
        String u = unit == null ? "" : unit.trim();
        String number;
        if (u.equals("г") || u.equals("мл")) {
            long rounded = value >= 100 ? Math.round(value / 5.0) * 5 : Math.round(value);
            number = String.valueOf(Math.max(rounded, 1));
        } else {
            double q = Math.max(0.25, Math.round(value * 4) / 4.0);
            long whole = (long) Math.floor(q);
            double frac = q - whole;
            String f = frac == 0.25 ? "¼" : frac == 0.5 ? "½" : frac == 0.75 ? "¾" : "";
            number = whole == 0 ? f : whole + f;
        }
        return u.isEmpty() ? number : number + " " + u;
    }

    public Long getId() { return id; }
    public Recipe getRecipe() { return recipe; }
    public void setRecipe(Recipe recipe) { this.recipe = recipe; }
    public Ingredient getIngredient() { return ingredient; }
    public void setIngredient(Ingredient ingredient) { this.ingredient = ingredient; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
}