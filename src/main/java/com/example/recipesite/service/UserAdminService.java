package com.example.recipesite.service;

import com.example.recipesite.model.Role;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Управление пользователями для администратора: блокировка и смена роли. */
@Service
public class UserAdminService {

    private final UserRepository users;

    public UserAdminService(UserRepository users) {
        this.users = users;
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }

    /** @return текст ошибки или null, если всё получилось */
    @Transactional
    public String setBlocked(String adminName, Long userId, boolean blocked) {
        User user = find(userId);
        if (user.getUsername().equals(adminName)) {
            return "Нельзя заблокировать собственный аккаунт";
        }
        user.setBlocked(blocked);
        return null;
    }

    /** @return текст ошибки или null, если всё получилось */
    @Transactional
    public String setRole(String adminName, Long userId, Role role) {
        User user = find(userId);
        if (user.getUsername().equals(adminName)) {
            return "Нельзя изменить собственную роль";
        }
        user.setRole(role);
        return null;
    }
}