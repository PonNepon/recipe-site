package com.example.recipesite.config;

import com.example.recipesite.model.Recipe;
import com.example.recipesite.model.Review;
import com.example.recipesite.model.Role;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.RecipeRepository;
import com.example.recipesite.repository.ReviewRepository;
import com.example.recipesite.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Создаёт 50 тестовых пользователей: у каждого своё избранное и несколько отзывов.
 * Запускается один раз (если первого пользователя из списка ещё нет в БД).
 * Логины и пароли — в отдельном файле users_credentials.txt.
 * После первого запуска этот класс можно удалить: пользователи останутся в базе.
 */
@Component
@Order(2)
public class DemoDataInitializer implements CommandLineRunner {

    /** «логин:пароль» — пароли шифруются (BCrypt) при записи в БД */
    private static final String[] ACCOUNTS = {
            "anna_kuznetsova:3xJ64SATL6",
            "dmitry_sokolov:iFQmk5tWm5",
            "elena_volkova:BEx23dhWTL",
            "sergey_morozov:sGuyWKGuvj",
            "olga_petrova:B6e7VNHLCa",
            "ivan_grigoriev:sjPeGH45uk",
            "maria_tarasova:3Kmf5k3eub",
            "alexey_nikolaev:yLY5uKV5rj",
            "natalia_belova:btnKBQuYHg",
            "pavel_romanov:2Ny83p9hGW",
            "tatiana_zaitseva:vi2npN2AZi",
            "andrey_lebedev:U4zevzcwpG",
            "irina_fomina:pP5zWAYg5e",
            "maxim_denisov:n5rGEDtL8Z",
            "svetlana_andreeva:nqpfQgNFTs",
            "nikita_orlov:bcvXZquKzU",
            "yulia_egorova:5vRfzthkDC",
            "artem_kozlov:sptMFwfaWp",
            "ekaterina_smirnova:n2SJ3kP2Ns",
            "vladimir_popov:4rtYEU3HEG",
            "darya_novikova:4dh6pzuFk9",
            "mikhail_fedorov:DuXQY5XJ2S",
            "ksenia_borisova:LtvEKhQ4UN",
            "evgeny_vasiliev:aUkX6xVmCA",
            "victoria_makarova:Kk9BaEzjag",
            "konstantin_sidorov:uz5sJQjbtm",
            "polina_efimova:zbWPjpPnwt",
            "roman_krylov:WTRWEg7s98",
            "alina_melnikova:WqWJJXiW8W",
            "oleg_zakharov:FGMkTvJmTd",
            "anastasia_gromova:UNeDDp9QmY",
            "igor_belyaev:DrTVyXF3gU",
            "valeria_komarova:ni4jQeNBvn",
            "denis_shcherbakov:ywyNGdBJmU",
            "vera_ilyina:CpDwMXVeZf",
            "stanislav_tikhonov:nF7u2sP2dT",
            "lubov_dorofeeva:SRQ5TF6A3G",
            "gleb_artemiev:GBVTXLVB6C",
            "alena_rybakova:YcaurxHhwh",
            "timur_gusev:beAfBLjbuQ",
            "galina_panova:zufWUpjfxS",
            "ruslan_kalinin:qMpw589Wm3",
            "margarita_osipova:W6HixrVkKy",
            "fedor_kovalev:VzG3S6qADp",
            "diana_lazareva:6hKWUpRB4i",
            "kirill_martynov:zrbhLasj65",
            "sofia_blinova:52SH3yAxi5",
            "egor_gavrilov:QAKEBiwQVV",
            "larisa_subbotina:5awwPDEtEw",
            "vasily_zhukov:SUs4L7GCPk"
    };

    private static final String[] REVIEWS_5 = {
            "Получилось очень вкусно, «%s» теперь в нашем семейном меню!",
            "Готовила по этому рецепту — все в восторге, просили добавки.",
            "Всё просто и быстро, а результат как в ресторане.",
            "Лучший рецепт из тех, что пробовал. Пропорции подобраны идеально.",
            "Сделала на праздник — гости спрашивали рецепт. Спасибо!",
            "Идеально! Шаги расписаны понятно, справился даже я.",
            "«%s» получилось нежным и ароматным, буду готовить ещё.",
            "Очень вкусно и недорого, рекомендую всем."
    };
    private static final String[] REVIEWS_4 = {
            "Вкусно, но я бы немного уменьшил время готовки.",
            "Хороший рецепт, добавил специи по вкусу — получилось отлично.",
            "Получилось вкусно, только пришлось добавить соли.",
            "Достойный рецепт, семья осталась довольна.",
            "Почти идеально. В следующий раз попробую добавить чеснок.",
            "Приготовила за вечер, всё понятно расписано. Балл снимаю за долгую подготовку."
    };
    private static final String[] REVIEWS_3 = {
            "Нормально, но ожидала большего. Вкус пресноватый.",
            "Съедобно, но без дополнительных специй блюдо простовато.",
            "Рецепт неплохой, но у меня получилось суховато.",
            "На один раз сойдёт, повторять вряд ли буду."
    };
    private static final String[] REVIEWS_LOW = {
            "Не получилось: что-то пошло не так, блюдо вышло невкусным.",
            "Слишком много возни ради такого результата."
    };

    private static final String[] REPLIES_LOW = {
            "Спасибо за отзыв! Попробуйте увеличить время приготовления и добавить специи по вкусу.",
            "Благодарим за честную оценку, мы доработаем описание рецепта.",
            "Жаль, что не получилось. Проверьте, пожалуйста, пропорции и температуру."
    };
    private static final String[] REPLIES_HIGH = {
            "Спасибо за тёплый отзыв! Приятного аппетита!",
            "Рады, что рецепт вам понравился!",
            "Спасибо, что делитесь впечатлениями!"
    };

    private final UserRepository users;
    private final RecipeRepository recipeRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder encoder;

    public DemoDataInitializer(UserRepository users, RecipeRepository recipeRepository,
                               ReviewRepository reviewRepository, PasswordEncoder encoder) {
        this.users = users;
        this.recipeRepository = recipeRepository;
        this.reviewRepository = reviewRepository;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<Recipe> ranked = new ArrayList<>(recipeRepository.findAll());
        String firstLogin = ACCOUNTS[0].split(":")[0];
        if (ranked.isEmpty() || users.existsByUsernameIgnoreCase(firstLogin)) {
            return;
        }

        Random rnd = new Random(2026);
        Collections.shuffle(ranked, rnd);
        int n = ranked.size();

        // Чем раньше рецепт в перемешанном списке, тем он популярнее и тем выше его оценки.
        // Благодаря этому в избранном и в рейтинге появятся явные лидеры (удобно для топ-10).
        double[] cumulative = new double[n];
        double[] quality = new double[n];
        double sum = 0;
        for (int i = 0; i < n; i++) {
            sum += 1.0 / (i + 3);
            cumulative[i] = sum;
            quality[i] = 4.7 - 1.1 * i / n + rnd.nextGaussian() * 0.25;
        }

        LocalDateTime now = LocalDateTime.now();

        for (String account : ACCOUNTS) {
            String[] parts = account.split(":");
            User user = users.save(new User(parts[0], encoder.encode(parts[1]), Role.USER));
            user.setCreatedAt(null); // дату регистрации проставит UserDatesInitializer — правдоподобно, по первому отзыву

            // избранное: от 4 до 12 рецептов
            int favCount = Math.min(n, 4 + rnd.nextInt(9));
            Set<Integer> favorites = new LinkedHashSet<>();
            while (favorites.size() < favCount) {
                favorites.add(pickWeighted(cumulative, rnd, favorites));
            }
            for (int idx : favorites) {
                user.getFavorites().add(ranked.get(idx));
            }

            // отзывы: от 3 до 6, чаще всего на рецепты из избранного
            int reviewCount = Math.min(n, 3 + rnd.nextInt(4));
            List<Integer> favoriteList = new ArrayList<>(favorites);
            Set<Integer> reviewed = new LinkedHashSet<>();
            while (reviewed.size() < reviewCount) {
                int idx = (rnd.nextDouble() < 0.7)
                        ? favoriteList.get(rnd.nextInt(favoriteList.size()))
                        : pickWeighted(cumulative, rnd, reviewed);
                reviewed.add(idx);
            }

            for (int idx : reviewed) {
                Recipe recipe = ranked.get(idx);
                int rating = (int) Math.max(1, Math.min(5, Math.round(quality[idx] + rnd.nextGaussian() * 0.9)));

                Review review = new Review();
                review.setAuthor(user);
                review.setRecipe(recipe);
                review.setRating(rating);
                review.setText(String.format(pick(reviewPool(rating), rnd), recipe.getTitle()));
                LocalDateTime created = now.minusDays(rnd.nextInt(60))
                        .minusHours(rnd.nextInt(24)).minusMinutes(rnd.nextInt(60));
                review.setCreatedAt(created);

                // админ отвечает на часть отзывов (чаще на низкие оценки)
                if (rnd.nextDouble() < (rating <= 3 ? 0.6 : 0.15)) {
                    review.setAdminReply(pick(rating <= 3 ? REPLIES_LOW : REPLIES_HIGH, rnd));
                    LocalDateTime replied = created.plusHours(1 + rnd.nextInt(30));
                    review.setRepliedAt(replied.isAfter(now) ? now : replied);
                }
                reviewRepository.save(review);
            }
        }
    }

    private static String[] reviewPool(int rating) {
        return switch (rating) {
            case 5 -> REVIEWS_5;
            case 4 -> REVIEWS_4;
            case 3 -> REVIEWS_3;
            default -> REVIEWS_LOW;
        };
    }

    private static String pick(String[] pool, Random rnd) {
        return pool[rnd.nextInt(pool.length)];
    }

    /** Случайный индекс с учётом весов (cumulative — накопленные веса), пропуская уже выбранные. */
    private static int pickWeighted(double[] cumulative, Random rnd, Set<Integer> exclude) {
        int idx;
        do {
            double r = rnd.nextDouble() * cumulative[cumulative.length - 1];
            idx = 0;
            while (cumulative[idx] < r) {
                idx++;
            }
        } while (exclude.contains(idx));
        return idx;
    }
}