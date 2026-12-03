package com.example.recipesite.controller;

import com.example.recipesite.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Данные для графиков дашборда в формате JSON (страница сама рисует графики). Только ADMIN. */
@RestController
@RequestMapping("/admin/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/data")
    public StatsService.Stats data(@RequestParam(defaultValue = "14") int days) {
        return statsService.stats(days);
    }
}