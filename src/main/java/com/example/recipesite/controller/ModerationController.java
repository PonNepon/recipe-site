package com.example.recipesite.controller;

import com.example.recipesite.service.UserRecipeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Модерация рецептов, предложенных пользователями. Доступ — только ADMIN (см. SecurityConfig). */
@Controller
@RequestMapping("/admin/moderation")
public class ModerationController {

    private final UserRecipeService userRecipeService;

    public ModerationController(UserRecipeService userRecipeService) {
        this.userRecipeService = userRecipeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("pending", userRecipeService.pending());
        return "admin/moderation";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes redirect) {
        userRecipeService.approve(id);
        redirect.addFlashAttribute("message", "Рецепт опубликован");
        return "redirect:/admin/moderation";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @RequestParam(defaultValue = "") String reason,
                         RedirectAttributes redirect) {
        userRecipeService.reject(id, reason);
        redirect.addFlashAttribute("message", "Рецепт отклонён");
        return "redirect:/admin/moderation";
    }
}