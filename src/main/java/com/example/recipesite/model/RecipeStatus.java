package com.example.recipesite.model;

/** Статус рецепта: у рецептов, предложенных пользователями, проходит модерацию. */
public enum RecipeStatus {
    PENDING("На модерации"),
    APPROVED("Опубликован"),
    REJECTED("Отклонён");

    private final String label;

    RecipeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}