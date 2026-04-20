package com.example.survivalbot.enums;

import lombok.Getter;

@Getter
public enum Stage {
    // Формат: (Название, Опыт для экзамена, Цена экзамена, Зарплата, Цена еды, Макс. Здоровье)
    KINDERGARTEN("Детский сад", 100, 50, 10, 20, 100),
    OGE("Подготовка к ОГЭ", 300, 300, 50, 40, 120),

    // Ветвление 1
    SPO("Колледж (СПО)", 600, 500, 100, 60, 150),
    EGE("10-11 Класс (ЕГЭ)", 800, 1000, 50, 80, 130),

    // Ветвление 2
    BACHELOR("Бакалавриат", 1500, 2000, 300, 100, 180),

    // Финал (пока что)
    MASTER("Магистратура", 3000, 5000, 800, 150, 200),
    WORK("Работа", 99999, 0, 1500, 200, 250);

    private final String title;
    private final int requiredExp;
    private final int examCost;
    private final int workIncome;
    private final int foodCost;
    private final int maxHealth;

    Stage(String title, int requiredExp, int examCost, int workIncome, int foodCost, int maxHealth) {
        this.title = title;
        this.requiredExp = requiredExp;
        this.examCost = examCost;
        this.workIncome = workIncome;
        this.foodCost = foodCost;
        this.maxHealth = maxHealth;
    }
}
