package com.example.recipesite.controller;

import com.example.recipesite.model.Role;
import com.example.recipesite.service.UserAdminService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Блокировка пользователей и смена роли. Список и карточка пользователя остаются в AdminController.
 * Доступ — только ADMIN (см. SecurityConfig).
 */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserAdminService userAdminService;

    public AdminUserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @PostMapping("/{id}/block")
    public String block(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        return done(userAdminService.setBlocked(principal.getName(), id, true), "Пользователь заблокирован", redirect);
    }

    @PostMapping("/{id}/unblock")
    public String unblock(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        return done(userAdminService.setBlocked(principal.getName(), id, false), "Пользователь разблокирован", redirect);
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             Principal principal, RedirectAttributes redirect) {
        return done(userAdminService.setRole(principal.getName(), id, role),
                "Роль изменена. Новые права вступят в силу, когда пользователь заново войдёт на сайт", redirect);
    }

    private String done(String error, String success, RedirectAttributes redirect) {
        if (error == null) {
            redirect.addFlashAttribute("message", success);
        } else {
            redirect.addFlashAttribute("error", error);
        }
        return "redirect:/admin/users";
    }
}