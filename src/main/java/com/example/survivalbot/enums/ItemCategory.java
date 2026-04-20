package com.example.survivalbot.enums;

import lombok.Getter;

@Getter
public enum ItemCategory {
    REAL_ESTATE("🏠 Недвижимость"),
    TRANSPORT("🚗 Транспорт"),
    PARTNER("❤️ Отношения"),
    CLOTHES("👔 Одежда");

    private final String title;

    ItemCategory(String title) {
        this.title = title;
    }
}