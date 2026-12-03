package com.example.recipesite.repository;

import com.example.recipesite.model.FavoriteFolder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteFolderRepository extends JpaRepository<FavoriteFolder, Long> {

    List<FavoriteFolder> findByOwnerUsernameOrderByNameAsc(String username);

    Optional<FavoriteFolder> findByIdAndOwnerUsername(Long id, String username);

    Optional<FavoriteFolder> findByOwnerUsernameAndNameIgnoreCase(String username, String name);
}