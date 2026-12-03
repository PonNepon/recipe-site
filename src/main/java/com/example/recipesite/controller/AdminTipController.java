package com.example.recipesite.controller;

import com.example.recipesite.service.BabaShuraService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Редактирование «Совета Бабы Шуры» у рецепта. Только ADMIN (см. SecurityConfig). */
@Controller
@RequestMapping("/admin/recipes")
public class AdminTipController {

    private final BabaShuraService babaShura;

    public AdminTipController(BabaShuraService babaShura) {
        this.babaShura = babaShura;
    }

    @PostMapping("/{id}/tip")
    public String saveTip(@PathVariable Long id,
                          @RequestParam(defaultValue = "") String tip,
                          RedirectAttributes redirect) {
        babaShura.setTip(id, tip);
        redirect.addFlashAttribute("message", "Совет сохранён");
        return "redirect:/admin/recipes/" + id + "/edit";
    }
}