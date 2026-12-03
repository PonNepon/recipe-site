package com.example.recipesite.controller;

import com.example.recipesite.model.FavoriteFolder;
import com.example.recipesite.model.Recipe;
import com.example.recipesite.repository.CategoryRepository;
import com.example.recipesite.repository.IngredientRepository;
import com.example.recipesite.service.AccountService;
import com.example.recipesite.service.FolderService;
import com.example.recipesite.service.IngredientGrouper;
import com.example.recipesite.service.RecipeService;
import com.example.recipesite.service.TopRecipe;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.example.recipesite.service.BabaShuraService;

import java.security.Principal;
import java.util.*;

@Controller
public class HomeController {

    /** «Отзывы» для мест в топе: {текст, подпись}. Индекс 0 — первое место. */
    private static final List<String[]> TOP_QUOTES = List.of(
            new String[]{"Мой муж пошёл на всё ради добавки, а соседка с тех пор со мной не разговаривает!!!",
                    "Валентина Петровна, 63 года, г. Тверь"},
            new String[]{"Голливудская звезда умоляла меня рассказать ей этот рецепт, а я не сказала!!!",
                    "Нина Фёдоровна, пенсионерка, дача №7"},
            new String[]{"Меня разыскивает полиция, чтобы узнать этот рецепт!!!",
                    "Зинаида Аркадьевна, г. Мышкин"},
            new String[]{"После этого блюда мой кот научился открывать холодильник и теперь просит добавки!!!",
                    "Людмила, хозяйка кота Барсика"},
            new String[]{"Тёща впервые за 20 лет сказала мне «спасибо»!!! Я до сих пор в шоке!!!",
                    "Ирина, зять которой не верит своему счастью"},
            new String[]{"Из-за этого рецепта соседи ходят ко мне в гости без приглашения и без капли стыда!!!",
                    "Тамара Ивановна, 5-й подъезд"},
            new String[]{"Я приготовила это — и мой бывший вернулся. Но я его не пустила, рецепт-то мой!!!",
                    "Галина, свободная и счастливая"},
            new String[]{"Врачи в шоке: аппетит вернулся даже у дедушки, который 15 лет «не хотел кушать»!!!",
                    "Анна Сергеевна, внучка и повар"},
            new String[]{"Муж теперь сам моет посуду, только бы я готовила это снова!!!",
                    "Светлана, г. Тула"},
            new String[]{"Весь подъезд знает, чем пахнет у меня на кухне, и теперь дежурит у двери!!!",
                    "Роза Михайловна, 3-й этаж"});

    private final RecipeService recipeService;
    private final IngredientRepository ingredientRepository;
    private final CategoryRepository categoryRepository;
    private final IngredientGrouper ingredientGrouper;
    private final AccountService accountService;
    private final FolderService folderService;
    private final BabaShuraService babaShura;

    public HomeController(RecipeService recipeService,
                          IngredientRepository ingredientRepository,
                          CategoryRepository categoryRepository,
                          IngredientGrouper ingredientGrouper,
                          AccountService accountService,
                          FolderService folderService,
                          BabaShuraService babaShura) {
        this.recipeService = recipeService;
        this.ingredientRepository = ingredientRepository;
        this.categoryRepository = categoryRepository;
        this.ingredientGrouper = ingredientGrouper;
        this.accountService = accountService;
        this.folderService = folderService;
        this.babaShura = babaShura;
    }

    /** Главная: поиск по названию, ингредиентам (есть / исключить), категории и времени. */
    @GetMapping("/")
    public String index(@RequestParam(required = false) List<Long> ingredients,
                        @RequestParam(required = false) List<Long> exclude,
                        @RequestParam(required = false) Long category,
                        @RequestParam(required = false) Integer maxTime,
                        @RequestParam(defaultValue = "") String q,
                        @RequestParam(defaultValue = "any") String mode,
                        @RequestParam(defaultValue = "match") String sort,
                        Model model) {
        Set<Long> selectedIds = ingredients == null ? Set.of() : new HashSet<>(ingredients);
        Set<Long> excludedIds = exclude == null ? Set.of() : new HashSet<>(exclude);

        List<Recipe> found = recipeService.search(selectedIds, category, mode.equals("all"),
                sort, q, excludedIds, maxTime);

        model.addAttribute("recipes", found);
        model.addAttribute("matchCounts", recipeService.matchCounts(found, selectedIds));
        model.addAttribute("missingMap", recipeService.missingIngredients(found, selectedIds));
        model.addAttribute("ingredientGroups", ingredientGrouper.group(ingredientRepository.findAll()));
        model.addAttribute("categories", categoryRepository.findAll(Sort.by("name")));
        model.addAttribute("selectedIds", selectedIds);
        model.addAttribute("excludedIds", excludedIds);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("maxTime", maxTime);
        model.addAttribute("query", q);
        model.addAttribute("mode", mode);
        model.addAttribute("sort", sort);
        model.addAttribute("wisdom", babaShura.wisdomOfTheDay());
        return "index";
    }

    /** Кнопка «Что приготовить сегодня?»: открывает случайный рецепт. */
    @GetMapping("/random")
    public String random(RedirectAttributes redirect) {
        return babaShura.randomRecipe()
                .map(r -> "redirect:/recipes/" + r.getId())
                .orElseGet(() -> {
                    redirect.addFlashAttribute("error", "Пока нет ни одного рецепта");
                    return "redirect:/";
                });
    }

    @GetMapping("/recipes/{id}")
    public String recipe(@PathVariable Long id, Principal principal, HttpServletRequest request, Model model) {
        Recipe recipe = recipeService.getOrThrow(id);
        String username = principal == null ? null : principal.getName();
        boolean admin = request.isUserInRole("ADMIN");
        boolean owner = username != null && recipe.getAuthor() != null
                && recipe.getAuthor().getUsername().equals(username);

        // рецепт на модерации видят только автор и администратор
        if (!recipe.isApproved() && !admin && !owner) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден");
        }

        boolean regularUser = username != null && !admin;
        model.addAttribute("recipe", recipe);
        model.addAttribute("favorite", regularUser && recipeService.isFavorite(username, id));
        model.addAttribute("myReview", regularUser ? accountService.findMyReview(username, id) : null);
        model.addAttribute("folders", regularUser ? folderService.list(username) : List.<FavoriteFolder>of());
        model.addAttribute("folderIds", regularUser ? folderService.folderIdsOf(username, id) : Set.<Long>of());
        model.addAttribute("tip", babaShura.tipFor(recipe));
        return "recipe";
    }

    @PostMapping("/recipes/{id}/reviews")
    public String addReview(@PathVariable Long id,
                            @RequestParam int rating,
                            @RequestParam String text,
                            Principal principal,
                            RedirectAttributes redirect) {
        if (recipeService.addReview(principal.getName(), id, rating, text)) {
            redirect.addFlashAttribute("message", "Спасибо за отзыв!");
        } else {
            redirect.addFlashAttribute("error",
                    "Вы уже оставляли отзыв на этот рецепт — его можно изменить ниже.");
        }
        return "redirect:/recipes/" + id;
    }

    @PostMapping("/recipes/{id}/favorite")
    public String toggleFavorite(@PathVariable Long id, Principal principal) {
        recipeService.toggleFavorite(principal.getName(), id);
        return "redirect:/recipes/" + id;
    }

    /** Избранное: все рецепты или рецепты одной папки (?folder=ID). */
    @GetMapping("/favorites")
    public String favorites(@RequestParam(required = false) Long folder, Principal principal, Model model) {
        String username = principal.getName();
        List<FavoriteFolder> folders = folderService.list(username);
        FavoriteFolder active = folder == null ? null : folders.stream()
                .filter(f -> f.getId().equals(folder)).findFirst().orElse(null);

        List<Recipe> all = recipeService.getFavorites(username);
        List<Recipe> shown = all;
        if (active != null) {
            shown = new ArrayList<>(active.getRecipes());
            shown.sort(Comparator.comparing(Recipe::getTitle));
        }

        model.addAttribute("recipes", shown);
        model.addAttribute("folders", folders);
        model.addAttribute("activeFolder", active);
        model.addAttribute("totalCount", all.size());
        return "favorites";
    }

    /** Топ-10 рецептов по числу добавлений в избранное. */
    @GetMapping("/top")
    public String top(Model model) {
        List<TopRecipe> top = recipeService.topByFavorites(10);
        model.addAttribute("top", top);
        model.addAttribute("maxFavorites", top.isEmpty() ? 0 : top.get(0).getFavorites());
        model.addAttribute("quotes", TOP_QUOTES);
        return "top";
    }
}