package com.example.recipesite.config;

import com.example.recipesite.repository.UserRepository;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, UserRepository users) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(antMatcher("/css/**"), antMatcher("/js/**"), antMatcher("/error")).permitAll()
                        .requestMatchers(antMatcher("/login"), antMatcher("/register")).permitAll()
                        .requestMatchers(antMatcher("/"), antMatcher("/top"), antMatcher("/random")).permitAll()
                        // просмотр рецептов доступен всем, а POST (отзыв, избранное) — только вошедшим
                        .requestMatchers(antMatcher(HttpMethod.GET, "/recipes/**")).permitAll()
                        // консоль H2 для отладки БД (http://localhost:8080/h2-console)
                        .requestMatchers(PathRequest.toH2Console()).permitAll()
                        // отзывы, избранное, папки и свои рецепты — только для обычных пользователей
                        .requestMatchers(antMatcher(HttpMethod.POST, "/recipes/*/reviews"),
                                antMatcher(HttpMethod.POST, "/recipes/*/favorite"),
                                antMatcher(HttpMethod.POST, "/recipes/*/folders"),
                                antMatcher("/favorites/**"),
                                antMatcher("/reviews/**"),
                                antMatcher("/account/recipes/**")).hasRole("USER")
                        // админ-панель — только роль ADMIN
                        .requestMatchers(antMatcher("/admin/**")).hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        // админ попадает в админ-панель, обычный пользователь — на главную
                        .successHandler((request, response, authentication) -> {
                            boolean isAdmin = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                            response.sendRedirect(request.getContextPath() + (isAdmin ? "/admin" : "/"));
                        })
                        // заблокированному пользователю показываем отдельное сообщение
                        .failureHandler((request, response, exception) -> {
                            String target = exception instanceof DisabledException ? "/login?blocked" : "/login?error";
                            response.sendRedirect(request.getContextPath() + target);
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                // если пользователя заблокировали, пока он был на сайте, — выходим из аккаунта
                .addFilterBefore(new BlockedUserFilter(users), AuthorizationFilter.class)
                // для работы консоли H2
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathRequest.toH2Console()))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }
}