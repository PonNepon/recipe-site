package com.example.recipesite.repository;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.RecipeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    boolean existsByCategoryId(Long categoryId);

    List<Recipe> findByStatusOrderByIdAsc(RecipeStatus status);

    long countByStatus(RecipeStatus status);

    List<Recipe> findByAuthorUsernameOrderByIdDesc(String username);

    /** Для управления ингредиентами: где используется ингредиент */
    List<Recipe> findDistinctByIngredientsId(Long ingredientId);

    List<Recipe> findDistinctByItemsIngredientId(Long ingredientId);

    boolean existsByIngredientsId(Long ingredientId);

    boolean existsByItemsIngredientId(Long ingredientId);

    /** Рецепты, в которых есть ВСЕ выбранные ингредиенты */
    @Query("""
            select r from Recipe r
            where r.id in (
                select r2.id from Recipe r2 join r2.ingredients i
                where i.id in :ids
                group by r2.id
                having count(distinct i.id) = :size
            )
            order by r.title
            """)
    List<Recipe> findContainingAll(@Param("ids") Collection<Long> ids, @Param("size") long size);

    /** Рецепты, в которых есть ХОТЯ БЫ ОДИН из выбранных ингредиентов */
    @Query("""
            select distinct r from Recipe r join r.ingredients i
            where i.id in :ids
            """)
    List<Recipe> findContainingAny(@Param("ids") Collection<Long> ids);
}