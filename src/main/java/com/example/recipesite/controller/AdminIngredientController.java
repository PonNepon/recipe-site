package com.example.recipesite.controller;

import com.example.recipesite.service.IngredientAdminService;
import com.example.recipesite.service.IngredientGrouper;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Управление ингредиентами. Только ADMIN (см. SecurityConfig). */
@Controller
@RequestMapping("/admin/ingredients")
public class AdminIngredientController {

    private final IngredientAdminService service;

    public AdminIngredientController(IngredientAdminService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("rows", service.rows());
        model.addAttribute("groups", IngredientGrouper.groupNames());
        return "admin/ingredients";
    }

    @PostMapping("/{id}/rename")
    public String rename(@PathVariable Long id, @RequestParam String name, RedirectAttributes redirect) {
        return done(service.rename(id, name), "Ингредиент переименован", redirect);
    }

    @PostMapping("/{id}/group")
    public String group(@PathVariable Long id, @RequestParam(defaultValue = "") String group,
                        RedirectAttributes redirect) {
        return done(service.setGroup(id, group), "Ингредиент перенесён в группу", redirect);
    }

    @PostMapping("/{id}/merge")
    public String merge(@PathVariable Long id, @RequestParam Long targetId, RedirectAttributes redirect) {
        return done(service.merge(id, targetId), "Ингредиенты объединены", redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        return done(service.delete(id), "Ингредиент удалён", redirect);
    }

    private String done(String error, String success, RedirectAttributes redirect) {
        if (error == null) {
            redirect.addFlashAttribute("message", success);
        } else {
            redirect.addFlashAttribute("error", error);
        }
        return "redirect:/admin/ingredients";
    }
}