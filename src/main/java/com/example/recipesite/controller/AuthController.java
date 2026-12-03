package com.example.recipesite.controller;

import com.example.recipesite.model.Role;
import com.example.recipesite.model.User;
import com.example.recipesite.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    /** Страница входа (общая для админа и пользователя). POST /login обрабатывает Spring Security. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           Model model) {
        String name = username.trim();
        if (name.length() < 3 || name.length() > 50) {
            model.addAttribute("error", "Логин должен содержать от 3 до 50 символов");
        } else if (password.length() < 6) {
            model.addAttribute("error", "Пароль должен содержать не менее 6 символов");
        } else if (users.existsByUsernameIgnoreCase(name)) {
            model.addAttribute("error", "Такой логин уже занят");
        } else {
            users.save(new User(name, encoder.encode(password), Role.USER));
            return "redirect:/login?registered";
        }
        model.addAttribute("username", name);
        return "register";
    }
}
