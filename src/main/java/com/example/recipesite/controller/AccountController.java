package com.example.recipesite.controller;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.repository.CategoryRepository;
import com.example.recipesite.service.AccountService;
import com.example.recipesite.service.FolderService;
import com.example.recipesite.service.UserRecipeService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Set;

/** Личный кабинет: мои отзывы, мои рецепты, смена пароля. */
@Controller
public class AccountController {

    private final AccountService accountService;
    private final UserRecipeService userRecipeService;
    private final FolderService folderService;
    private final CategoryRepository categoryRepository;

    public AccountController(AccountService accountService, UserRecipeService userRecipeService,
                             FolderService folderService, CategoryRepository categoryRepository) {
        this.accountService = accountService;
        this.userRecipeService = userRecipeService;
        this.folderService = folderService;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/account")
    public String account(Principal principal, Model model) {
        String username = principal.getName();

        // запоминаем, какие ответы новые, и только потом помечаем их просмотренными
        Set<Long> newReplyIds = accountService.unseenReplyIds(username);

        model.addAttribute("username", username);
        model.addAttribute("reviews", accountService.myReviews(username));
        model.addAttribute("newReplyIds", newReplyIds);
        model.addAttribute("myRecipes", userRecipeService.myRecipes(username));
        model.addAttribute("folderCount", folderService.list(username).size());

        accountService.markRepliesSeen(username);
        model.addAttribute("unreadReplies", 0L); // в шапке этой страницы уведомление уже не нужно
        return "account/index";
    }

    // ---------- пароль ----------

    @PostMapping("/account/password")
    public String changePassword(@RequestParam String current,
                                 @RequestParam String password,
                                 @RequestParam String confirm,
                                 Principal principal,
                                 RedirectAttributes redirect) {
        String error = accountService.changePassword(principal.getName(), current, password, confirm);
        if (error == null) {
            redirect.addFlashAttribute("message", "Пароль изменён");
        } else {
            redirect.addFlashAttribute("error", error);
        }
        return "redirect:/account#password";
    }

    // ---------- свои отзывы ----------

    @PostMapping("/reviews/{id}/edit")
    public String editReview(@PathVariable Long id,
                             @RequestParam int rating,
                             @RequestParam String text,
                             @RequestParam(required = false) String back,
                             Principal principal,
                             RedirectAttributes redirect) {
        Long recipeId = accountService.editReview(principal.getName(), id, rating, text);
        redirect.addFlashAttribute("message", "Отзыв обновлён");
        return backTo(back, recipeId);
    }

    @PostMapping("/reviews/{id}/delete")
    public String deleteReview(@PathVariable Long id,
                               @RequestParam(required = false) String back,
                               Principal principal,
                               RedirectAttributes redirect) {
        Long recipeId = accountService.deleteReview(principal.getName(), id);
        redirect.addFlashAttribute("message", "Отзыв удалён");
        return backTo(back, recipeId);
    }

    private String backTo(String back, Long recipeId) {
        return "account".equals(back) ? "redirect:/account#my-reviews" : "redirect:/recipes/" + recipeId;
    }

    // ---------- свои рецепты ----------

    @GetMapping("/account/recipes/new")
    public String newRecipe(Model model) {
        model.addAttribute("recipe", new Recipe());
        model.addAttribute("categories", categoryRepository.findAll(Sort.by("name")));
        return "account/recipe-form";
    }

    @GetMapping("/account/recipes/{id}/edit")
    public String editRecipe(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("recipe", userRecipeService.getEditable(principal.getName(), id));
        model.addAttribute("categories", categoryRepository.findAll(Sort.by("name")));
        return "account/recipe-form";
    }

    @PostMapping("/account/recipes/save")
    public String saveRecipe(@RequestParam(required = false) Long id,
                             @RequestParam String title,
                             @RequestParam(defaultValue = "") String description,
                             @RequestParam(defaultValue = "") String instructions,
                             @RequestParam(defaultValue = "30") int cookingTime,
                             @RequestParam(required = false) Integer servings,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(defaultValue = "") String amounts,
                             Principal principal,
                             RedirectAttributes redirect) {
        if (title.isBlank() || amounts.isBlank() || instructions.isBlank()) {
            redirect.addFlashAttribute("error", "Заполните название, ингредиенты и способ приготовления");
            return id == null ? "redirect:/account/recipes/new" : "redirect:/account/recipes/" + id + "/edit";
        }
        userRecipeService.saveOwn(principal.getName(), id, title, description, instructions,
                cookingTime, categoryId, servings, amounts);
        redirect.addFlashAttribute("message", "Рецепт отправлен на модерацию — после проверки он появится на сайте");
        return "redirect:/account#my-recipes";
    }

    @PostMapping("/account/recipes/{id}/delete")
    public String deleteRecipe(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        userRecipeService.deleteOwn(principal.getName(), id);
        redirect.addFlashAttribute("message", "Рецепт удалён");
        return "redirect:/account#my-recipes";
    }
}