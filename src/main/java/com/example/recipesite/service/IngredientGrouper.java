package com.example.recipesite.service;

import com.example.recipesite.model.Ingredient;
import org.springframework.stereotype.Component;

import java.util.*;

/** Раскладывает ингредиенты по группам для отображения в панели выбора. */
@Component
public class IngredientGrouper {

    private static final String OTHER = "📦 Прочее";
    private static final Map<String, List<String>> GROUPS = new LinkedHashMap<>();

    static {
        GROUPS.put("🥕 Овощи и грибы", List.of(
                "Картофель", "Лук", "Морковь", "Помидоры", "Огурцы", "Огурцы солёные", "Капуста",
                "Свёкла", "Чеснок", "Кабачки", "Баклажаны", "Перец болгарский", "Шампиньоны",
                "Горошек зелёный", "Оливки", "Авокадо"));
        GROUPS.put("🌿 Зелень и специи", List.of(
                "Укроп", "Базилик", "Мята", "Салат романо", "Имбирь", "Соль", "Перец чёрный",
                "Лавровый лист", "Корица", "Мускатный орех", "Ваниль", "Кунжут"));
        GROUPS.put("🥩 Мясо и птица", List.of(
                "Курица", "Куриный фарш", "Говядина", "Говяжий фарш", "Бекон", "Колбаса"));
        GROUPS.put("🐟 Рыба и морепродукты", List.of(
                "Рыба", "Филе рыбы", "Лосось", "Креветки"));
        GROUPS.put("🥛 Молочные продукты и яйца", List.of(
                "Яйца", "Молоко", "Сыр", "Сыр пармезан", "Сыр моцарелла", "Сыр фета", "Творог",
                "Сливки", "Сметана", "Кефир", "Йогурт", "Масло сливочное"));
        GROUPS.put("🌾 Крупы, бобовые и макароны", List.of(
                "Рис", "Гречка", "Овсяные хлопья", "Горох", "Чечевица", "Нут", "Манка",
                "Спагетти", "Макароны", "Листы лазаньи"));
        GROUPS.put("🍞 Мука, хлеб и выпечка", List.of(
                "Мука", "Хлеб", "Дрожжи", "Разрыхлитель", "Желатин"));
        GROUPS.put("🍎 Фрукты и ягоды", List.of(
                "Банан", "Яблоки", "Апельсины", "Лимон", "Клубника", "Клюква"));
        GROUPS.put("🍯 Сладости", List.of(
                "Сахар", "Мёд", "Шоколад", "Какао"));
        GROUPS.put("🫒 Масла и соусы", List.of(
                "Масло подсолнечное", "Масло оливковое", "Майонез", "Уксус"));
    }

    /** Названия всех групп в порядке показа (последняя — «Прочее»). */
    public static List<String> groupNames() {
        List<String> names = new ArrayList<>(GROUPS.keySet());
        names.add(OTHER);
        return names;
    }

    /** Группа ингредиента: выбранная админом вручную или определённая по названию. */
    public String groupOf(Ingredient ingredient) {
        String manual = ingredient.getGroupName();
        if (manual != null && (manual.equals(OTHER) || GROUPS.containsKey(manual))) {
            return manual;
        }
        String name = ingredient.getName().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : GROUPS.entrySet()) {
            for (String known : entry.getValue()) {
                if (known.toLowerCase(Locale.ROOT).equals(name)) {
                    return entry.getKey();
                }
            }
        }
        return OTHER;
    }

    /** Группы в фиксированном порядке; пустые группы пропускаются, «Прочее» — в конце. */
    public Map<String, List<Ingredient>> group(Collection<Ingredient> all) {
        Map<String, List<Ingredient>> result = new LinkedHashMap<>();
        GROUPS.keySet().forEach(g -> result.put(g, new ArrayList<>()));
        result.put(OTHER, new ArrayList<>());

        for (Ingredient ingredient : all) {
            result.get(groupOf(ingredient)).add(ingredient);
        }

        result.values().forEach(list -> list.sort(Comparator.comparing(Ingredient::getName)));
        result.values().removeIf(List::isEmpty);
        return result;
    }
}