package com.example.recipesite.service;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.repository.RecipeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Всё, что «говорит» Баба Шура: мудрость дня, советы к рецептам и случайный рецепт. */
@Service
public class BabaShuraService {

    private static final List<String> WISDOM = List.of(
            "Хорошая хозяйка и из топора кашу сварит, а умная — ещё и посуду мужу оставит",
            "Не спеши мешать — вкус любит терпение",
            "Сытый внук — спокойная бабушка",
            "Соль — как совесть: лучше добавлять понемногу и пробовать",
            "Если борщ не удался — это не борщ, это новый суп",
            "Кто рано встаёт, тот блины успевает",
            "Тесто любит тепло, а человек — доброе слово",
            "Хлеб — всему голова, а масло — шея, которая этой головой крутит",
            "Не красотой мил, а пирогами",
            "Готовь с любовью — даже макароны получатся с характером",
            "Лук режь без слёз: смотри на него с презрением",
            "Что посеешь, то и сваришь",
            "Худой суп — не беда, если за столом хорошая компания",
            "Первый блин комом — зато второй уже с кружевами",
            "Пробуй на ходу, а то потом уже поздно солить",
            "Семь раз отмерь, один раз посоли",
            "Борщ на второй день вкуснее — как и любая семейная история",
            "Не будь как сковорода — не пригорай из-за мелочей",
            "Всё вкуснее, когда готовишь не торопясь и без телефона в руках",
            "Хочешь счастья — пеки пироги, а остальное само подтянется",
            "Голодный человек строг, сытый — добр. Кормите ближних!",
            "Картошка всё стерпит, кроме невнимания",
            "Не клади всё в одну кастрюлю — оставь место для добавки",
            "Лучший рецепт — тот, который ты приготовил для кого-то",
            "Масло — это хорошо, сметана — это уже почти любовь",
            "Ложка дорога к обеду, а рецепт — к хорошему настроению",
            "Кто с чесноком к нам придёт, тот с аппетитом и уйдёт",
            "Сезонные овощи — настроение круглый год",
            "Кислое тесто — не повод для кислой мины",
            "Если рецепт слишком сложен — добавь сыра. Сыр исправляет многое");

    /** Общие советы для рецептов, к которым свой совет ещё не написан. */
    private static final List<String> GENERIC_TIPS = List.of(
            "Прочитай рецепт до конца ещё до того, как включишь плиту — и продукты не забудешь, и нервы сбережёшь.",
            "Достань все продукты заранее: готовить спокойно — вкуснее.",
            "Пробуй блюдо в процессе: солить лучше понемногу и ближе к концу.",
            "Разогревай сковороду заранее — тогда и корочка румяная, и ничего не прилипает.",
            "Дай готовому блюду «отдохнуть» 5–10 минут перед подачей — вкус станет ровнее.",
            "Нож должен быть острым: так и быстрее, и безопаснее.",
            "Мясо перед жаркой обсуши бумажным полотенцем — тогда оно жарится, а не тушится.",
            "Не бойся специй, но добавляй их по щепотке: лишнее потом не вынешь.",
            "Режь овощи одинаковыми кусочками — они приготовятся одновременно.",
            "Остатки убери в контейнер: на следующий день многие блюда становятся ещё вкуснее.",
            "Мой руки до готовки, а не после — так спокойнее и тебе, и продуктам.",
            "Готовь в хорошем настроении: говорят, оно переходит в блюдо.");

    private final RecipeRepository recipes;
    private final Random random = new Random();

    public BabaShuraService(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    /** Мудрость дня: меняется раз в сутки и одинакова для всех посетителей. */
    public String wisdomOfTheDay() {
        return WISDOM.get(Math.floorMod(LocalDate.now().toEpochDay(), WISDOM.size()));
    }

    /** Совет к рецепту: свой, если он записан, иначе один из общих. */
    public String tipFor(Recipe recipe) {
        String own = recipe.getTip();
        if (own != null && !own.isBlank()) {
            return own;
        }
        return GENERIC_TIPS.get(Math.floorMod(recipe.getId(), GENERIC_TIPS.size()));
    }

    /** Случайный опубликованный рецепт для кнопки «Что приготовить сегодня?». */
    @Transactional(readOnly = true)
    public Optional<Recipe> randomRecipe() {
        List<Recipe> all = recipes.findAll().stream().filter(Recipe::isApproved).toList();
        if (all.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(all.get(random.nextInt(all.size())));
    }

    /** Сохраняет совет к рецепту (пустой текст — вернуться к общему совету). */
    @Transactional
    public void setTip(Long recipeId, String tip) {
        Recipe recipe = recipes.findById(recipeId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Рецепт не найден"));
        String text = tip == null ? "" : tip.trim();
        recipe.setTip(text.isEmpty() ? null : text);
    }
}