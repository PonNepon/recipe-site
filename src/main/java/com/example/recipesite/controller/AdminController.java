package com.example.recipesite.controller;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.repository.*;
import com.example.recipesite.service.RecipeService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.example.recipesite.service.IngredientGrouper;
import com.example.recipesite.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.Comparator;
import com.example.recipesite.model.Review;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Админ-панель. Доступ ограничен ролью ADMIN в SecurityConfig. */
@Controller
@RequestMapping("/admin")
public class AdminController {
    // Шаблоны ответов на отзывы: {подпись на кнопке, текст ответа}
    private static final List<String[]> TPL_POSITIVE = List.of(
            new String[]{"Спасибо за отзыв", "Спасибо за тёплый отзыв! Рады, что рецепт вам понравился. Приятного аппетита!"},
            new String[]{"Попробуйте другие", "Благодарим за высокую оценку! Будем рады, если вы попробуете и другие рецепты из нашей коллекции."},
            new String[]{"Помогли другим", "Спасибо, что поделились впечатлениями! Ваш отзыв поможет другим выбрать рецепт."},
            new String[]{"От Бабы Шуры", "Очень приятно слышать! Баба Шура одобряет ваш выбор и желает новых кулинарных побед 😊"});

    private static final List<String[]> TPL_NEUTRAL = List.of(
            new String[]{"Совет по специям", "Спасибо за отзыв! Попробуйте добавить специи по вкусу или немного изменить время приготовления — результат может стать ярче."},
            new String[]{"Уточнить детали", "Благодарим за честную оценку. Расскажите в новом отзыве, что именно не устроило, и мы улучшим описание рецепта."},
            new String[]{"Учтём пожелания", "Спасибо, что поделились мнением! Мы учтём ваши замечания при доработке рецепта."});

    private static final List<String[]> TPL_NEGATIVE = List.of(
            new String[]{"Извинения", "Нам очень жаль, что рецепт не получился. Проверьте, пожалуйста, пропорции и температуру — мы постараемся сделать описание понятнее."},
            new String[]{"Доработаем", "Благодарим за откровенный отзыв. Мы пересмотрим описание рецепта и обязательно его доработаем."},
            new String[]{"Предложить помощь", "Приносим извинения за неудачный опыт. Расскажите в новом отзыве, на каком шаге возникли сложности, — мы постараемся помочь."},
            new String[]{"Проверим рецепт", "Спасибо, что сообщили о проблеме. Мы проверим рецепт и внесём поправки."});
    private final RecipeService recipeService;
    private final RecipeRepository recipeRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientRepository ingredientRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final IngredientGrouper ingredientGrouper;

    public AdminController(RecipeService recipeService, RecipeRepository recipeRepository,
                           CategoryRepository categoryRepository, IngredientRepository ingredientRepository,
                           ReviewRepository reviewRepository, UserRepository userRepository,
                           IngredientGrouper ingredientGrouper) {
        this.recipeService = recipeService;
        this.recipeRepository = recipeRepository;
        this.categoryRepository = categoryRepository;
        this.ingredientRepository = ingredientRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.ingredientGrouper = ingredientGrouper;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("recipeCount", recipeRepository.count());
        model.addAttribute("categoryCount", categoryRepository.count());
        model.addAttribute("ingredientCount", ingredientRepository.count());
        model.addAttribute("reviewCount", reviewRepository.count());
        model.addAttribute("userCount", userRepository.count());
        return "admin/dashboard";
    }

    // ---------- рецепты ----------

    @GetMapping("/recipes")
    public String recipes(Model model) {
        model.addAttribute("recipes", recipeRepository.findAll(Sort.by("title")));
        return "admin/recipes";
    }

    @GetMapping("/recipes/new")
    public String newRecipe(Model model) {
        fillRecipeForm(model, new Recipe(), Set.of());
        return "admin/recipe-form";
    }

    @GetMapping("/recipes/{id}/edit")
    public String editRecipe(@PathVariable Long id, Model model) {
        Recipe recipe = recipeService.getOrThrow(id);
        Set<Long> selected = recipe.getIngredients().stream()
                .map(i -> i.getId()).collect(Collectors.toSet());
        fillRecipeForm(model, recipe, selected);
        return "admin/recipe-form";
    }

    private void fillRecipeForm(Model model, Recipe recipe, Set<Long> selectedIds) {
        model.addAttribute("recipe", recipe);
        model.addAttribute("selectedIds", selectedIds);
        model.addAttribute("categories", categoryRepository.findAll(Sort.by("name")));
        model.addAttribute("ingredientGroups", ingredientGrouper.group(ingredientRepository.findAll()));
    }

    /** Создание и редактирование рецепта (если id передан — редактирование). */
    @PostMapping("/recipes/save")
    public String saveRecipe(@RequestParam(required = false) Long id,
                             @RequestParam String title,
                             @RequestParam(defaultValue = "") String description,
                             @RequestParam(defaultValue = "") String instructions,
                             @RequestParam(defaultValue = "30") int cookingTime,
                             @RequestParam(required = false) Integer servings,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) List<Long> ingredientIds,
                             @RequestParam(defaultValue = "") String newIngredients,
                             @RequestParam(defaultValue = "") String amounts,
                             RedirectAttributes redirect) {
        if (title.isBlank()) {
            redirect.addFlashAttribute("error", "Название рецепта не может быть пустым");
            return id == null ? "redirect:/admin/recipes/new" : "redirect:/admin/recipes/" + id + "/edit";
        }
        recipeService.save(id, title, description, instructions, cookingTime,
                categoryId, ingredientIds, newIngredients, servings, amounts);
        redirect.addFlashAttribute("message", "Рецепт сохранён");
        return "redirect:/admin/recipes";
    }

    @PostMapping("/recipes/{id}/delete")
    public String deleteRecipe(@PathVariable Long id, RedirectAttributes redirect) {
        recipeService.deleteRecipe(id);
        redirect.addFlashAttribute("message", "Рецепт удалён");
        return "redirect:/admin/recipes";
    }

    // ---------- категории ----------

    @GetMapping("/categories")
    public String categories(Model model) {
        model.addAttribute("categories", categoryRepository.findAll(Sort.by("name")));
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String addCategory(@RequestParam String name, RedirectAttributes redirect) {
        if (recipeService.addCategory(name)) {
            redirect.addFlashAttribute("message", "Категория добавлена");
        } else {
            redirect.addFlashAttribute("error", "Название пустое или такая категория уже есть");
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirect) {
        if (recipeService.deleteCategory(id)) {
            redirect.addFlashAttribute("message", "Категория удалена");
        } else {
            redirect.addFlashAttribute("error", "Нельзя удалить категорию, в которой есть рецепты");
        }
        return "redirect:/admin/categories";
    }

    // ---------- модерация отзывов ----------

    @GetMapping("/reviews")
    public String reviews(@RequestParam(defaultValue = "new") String sort,
                          @RequestParam(defaultValue = "false") boolean unanswered,
                          Model model) {
        Sort order = switch (sort) {
            case "old" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "worst" -> Sort.by(Sort.Direction.ASC, "rating")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            case "best" -> Sort.by(Sort.Direction.DESC, "rating")
                    .and(Sort.by(Sort.Direction.DESC, "createdAt"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };

        List<Review> list = reviewRepository.findAll(order);
        if (unanswered) {
            list = list.stream().filter(r -> r.getAdminReply() == null).toList();
        }

        model.addAttribute("reviews", list);
        model.addAttribute("sort", sort);
        model.addAttribute("unanswered", unanswered);
        model.addAttribute("tplPositive", TPL_POSITIVE);
        model.addAttribute("tplNeutral", TPL_NEUTRAL);
        model.addAttribute("tplNegative", TPL_NEGATIVE);
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/delete")
    public String deleteReview(@PathVariable Long id,
                               @RequestParam(defaultValue = "new") String sort,
                               @RequestParam(defaultValue = "false") boolean unanswered,
                               RedirectAttributes redirect) {
        recipeService.deleteReview(id);
        redirect.addFlashAttribute("message", "Отзыв удалён");
        redirect.addAttribute("sort", sort);
        redirect.addAttribute("unanswered", unanswered);
        return "redirect:/admin/reviews";
    }
    // ---------- ответы на отзывы ----------

    @PostMapping("/reviews/{id}/reply")
    public String replyToReview(@PathVariable Long id,
                                @RequestParam(defaultValue = "") String reply,
                                @RequestParam(defaultValue = "new") String sort,
                                @RequestParam(defaultValue = "false") boolean unanswered,
                                RedirectAttributes redirect) {
        recipeService.replyToReview(id, reply);
        redirect.addFlashAttribute("message", reply.isBlank() ? "Ответ удалён" : "Ответ сохранён");
        redirect.addAttribute("sort", sort);
        redirect.addAttribute("unanswered", unanswered);
        return "redirect:/admin/reviews#review-" + id;
    }

    // ---------- пользователи и их избранное ----------

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAll(Sort.by("username")));
        return "admin/users";
    }

    @GetMapping("/users/{id}")
    public String userDetails(@PathVariable Long id, Model model) {
        User user = userRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        List<Recipe> favorites = new ArrayList<>(user.getFavorites());
        favorites.sort(Comparator.comparing(Recipe::getTitle));
        model.addAttribute("profile", user);
        model.addAttribute("favorites", favorites);
        return "admin/user";
    }
}
