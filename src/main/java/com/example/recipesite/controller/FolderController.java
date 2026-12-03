package com.example.recipesite.controller;

import com.example.recipesite.service.FolderService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/** Папки в избранном. */
@Controller
public class FolderController {

    private final FolderService folderService;

    public FolderController(FolderService folderService) {
        this.folderService = folderService;
    }

    @PostMapping("/favorites/folders")
    public String create(@RequestParam String name, Principal principal, RedirectAttributes redirect) {
        if (folderService.create(principal.getName(), name)) {
            redirect.addFlashAttribute("message", "Папка создана");
        } else {
            redirect.addFlashAttribute("error", "Название пустое, слишком длинное или такая папка уже есть");
        }
        return "redirect:/favorites";
    }

    @PostMapping("/favorites/folders/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        folderService.delete(principal.getName(), id);
        redirect.addFlashAttribute("message", "Папка удалена, рецепты остались в избранном");
        return "redirect:/favorites";
    }

    /** Раскладывает рецепт по папкам (со страницы рецепта). */
    @PostMapping("/recipes/{id}/folders")
    public String setFolders(@PathVariable Long id,
                             @RequestParam(required = false) List<Long> folderIds,
                             @RequestParam(defaultValue = "") String newFolder,
                             Principal principal,
                             RedirectAttributes redirect) {
        folderService.setRecipeFolders(principal.getName(), id, folderIds, newFolder);
        redirect.addFlashAttribute("message", "Папки сохранены");
        return "redirect:/recipes/" + id;
    }
}