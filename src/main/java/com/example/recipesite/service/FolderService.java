package com.example.recipesite.service;

import com.example.recipesite.model.FavoriteFolder;
import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.FavoriteFolderRepository;
import com.example.recipesite.repository.RecipeRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

/** Папки в избранном: «На праздник», «Быстрые ужины» и т. д. */
@Service
public class FolderService {

    private final FavoriteFolderRepository folders;
    private final UserRepository users;
    private final RecipeRepository recipes;

    public FolderService(FavoriteFolderRepository folders, UserRepository users, RecipeRepository recipes) {
        this.folders = folders;
        this.users = users;
        this.recipes = recipes;
    }

    @Transactional(readOnly = true)
    public List<FavoriteFolder> list(String username) {
        return folders.findByOwnerUsernameOrderByNameAsc(username);
    }

    /** id папок пользователя, в которых лежит рецепт */
    @Transactional(readOnly = true)
    public Set<Long> folderIdsOf(String username, Long recipeId) {
        return folders.findByOwnerUsernameOrderByNameAsc(username).stream()
                .filter(f -> f.getRecipes().stream().anyMatch(r -> r.getId().equals(recipeId)))
                .map(FavoriteFolder::getId)
                .collect(Collectors.toSet());
    }

    /** @return false, если название пустое/слишком длинное или такая папка уже есть */
    @Transactional
    public boolean create(String username, String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty() || n.length() > 60
                || folders.findByOwnerUsernameAndNameIgnoreCase(username, n).isPresent()) {
            return false;
        }
        folders.save(new FavoriteFolder(n, users.findByUsername(username).orElseThrow()));
        return true;
    }

    /** Удаляет папку; сами рецепты остаются в избранном. */
    @Transactional
    public void delete(String username, Long folderId) {
        folders.findByIdAndOwnerUsername(folderId, username).ifPresent(folders::delete);
    }

    /**
     * Раскладывает рецепт по папкам пользователя: он будет лежать ровно в отмеченных папках
     * (и в новой, если указано название). Рецепт автоматически попадает в избранное.
     */
    @Transactional
    public void setRecipeFolders(String username, Long recipeId, Collection<Long> folderIds, String newFolder) {
        User user = users.findByUsername(username).orElseThrow();
        Recipe recipe = recipes.findById(recipeId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        if (!recipe.isApproved()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден");
        }
        user.getFavorites().add(recipe);

        Set<Long> wanted = folderIds == null ? Set.of() : new HashSet<>(folderIds);
        for (FavoriteFolder folder : folders.findByOwnerUsernameOrderByNameAsc(username)) {
            if (wanted.contains(folder.getId())) {
                folder.getRecipes().add(recipe);
            } else {
                folder.getRecipes().remove(recipe);
            }
        }

        String name = newFolder == null ? "" : newFolder.trim();
        if (!name.isEmpty() && name.length() <= 60) {
            FavoriteFolder target = folders.findByOwnerUsernameAndNameIgnoreCase(username, name)
                    .orElseGet(() -> folders.save(new FavoriteFolder(name, user)));
            target.getRecipes().add(recipe);
        }
    }
}