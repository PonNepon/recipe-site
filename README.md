# Сайт рецептов (Spring Boot)

Курсовая работа по дисциплине «Программирование на языке Java».
Web-приложение: поиск рецептов по ингредиентам, избранное, отзывы, админ-панель.

## Запуск в IntelliJ IDEA
1. `File → Open…` → выберите папку проекта (где лежит `pom.xml`) → дождитесь загрузки Maven-зависимостей.
2. Убедитесь, что в `File → Project Structure → SDK` выбран JDK 17 или новее.
3. Откройте `RecipeSiteApplication` и нажмите зелёную кнопку ▶ рядом с `main`.
4. Откройте http://localhost:8080

Из консоли: `mvn spring-boot:run`

## Тестовые аккаунты
| Роль          | Логин   | Пароль     | После входа      |
|---------------|---------|------------|------------------|
| Администратор | `admin` | `admin123` | `/admin`         |
| Пользователь  | `user`  | `user123`  | главная страница |

Новых пользователей можно создать на странице `/register`.

## База данных
H2 в файле `./data/recipesdb`. Тестовые данные создаются при первом запуске
(`DataInitializer`). Чтобы сбросить БД — остановите приложение и удалите папку `data/`.
Консоль БД: http://localhost:8080/h2-console
(JDBC URL: `jdbc:h2:file:./data/recipesdb`, user `sa`, пароль пустой).

## Структура
```
model/       сущности JPA: User, Recipe, Ingredient, Category, Review
repository/  Spring Data JPA (RecipeRepository — запросы поиска по ингредиентам)
service/     RecipeService (бизнес-логика), DbUserDetailsService (вход через БД)
config/      SecurityConfig (права доступа), DataInitializer (тестовые данные)
controller/  AuthController, HomeController (пользователь), AdminController (админ)
resources/templates/   Thymeleaf-страницы
```

## Соответствие требованиям методички
| Требование                          | Где реализовано |
|-------------------------------------|-----------------|
| Авторизация на сайте                | `SecurityConfig`, `DbUserDetailsService`, `login.html`, роли USER/ADMIN |
| Обращение к базе данных             | Spring Data JPA, `repository/*` |
| Обработка GET/POST-запросов         | GET: поиск `/`, рецепт `/recipes/{id}`; POST: `/register`, отзывы, избранное, формы админа |
| Редактирование данных в БД          | админ: создание/изменение/удаление рецептов, категорий, отзывов; пользователь: избранное, отзывы |
| «Фишка»: связь многие-ко-многим     | `Recipe.ingredients`, поиск «есть все выбранные» / «хотя бы один» (`RecipeRepository`, `RecipeService.search`) |

## Идеи для развития (раздел 3.2 пояснительной записки)
- количество ингредиента в рецепте (отдельная сущность `RecipeIngredient` вместо `@ManyToMany`);
- пагинация и сортировка; загрузка фотографий блюд;
- профиль пользователя, смена пароля; блокировка пользователей админом;
- переход с H2 на PostgreSQL; тесты (`spring-boot-starter-test`).
