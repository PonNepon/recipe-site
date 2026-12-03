package com.example.recipesite.service;

import com.example.recipesite.model.Recipe;

/** Строка рейтинга: место, рецепт и сколько пользователей добавили его в избранное. */
public class TopRecipe {

    private final int place;
    private final Recipe recipe;
    private final int favorites;

    public TopRecipe(int place, Recipe recipe, int favorites) {
        this.place = place;
        this.recipe = recipe;
        this.favorites = favorites;
    }

    public int getPlace() { return place; }
    public Recipe getRecipe() { return recipe; }
    public int getFavorites() { return favorites; }
}