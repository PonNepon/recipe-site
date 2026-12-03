package com.example.recipesite.controller;

import com.example.recipesite.service.AccountService;
import com.example.recipesite.service.UserRecipeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Данные, которые нужны шапке сайта на любой странице: уведомления и счётчик модерации. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final AccountService accountService;
    private final UserRecipeService userRecipeService;

    public GlobalModelAdvice(AccountService accountService, UserRecipeService userRecipeService) {
        this.accountService = accountService;
        this.userRecipeService = userRecipeService;
    }

    /** Сколько новых ответов «Бабы Шуры» на отзывы текущего пользователя */
    @ModelAttribute("unreadReplies")
    public long unreadReplies(Principal principal) {
        return principal == null ? 0 : accountService.unreadReplies(principal.getName());
    }

    /** Сколько рецептов ждёт проверки (только для администратора) */
    @ModelAttribute("pendingRecipes")
    public long pendingRecipes(HttpServletRequest request) {
        return request.isUserInRole("ADMIN") ? userRecipeService.pendingCount() : 0;
    }
}