package com.example.survivalbot.enums;

import lombok.Getter;

@Getter
public enum Item {
    // Формат: (ID_Название, Категория, Цена покупки, +Зарплата, +Траты на еду, +Макс. Здоровье)

    // Недвижимость
    ROOM_RENT("Комната в общаге", ItemCategory.REAL_ESTATE, 500, 0, 100, 10),
    APARTMENT("Съемная квартира", ItemCategory.REAL_ESTATE, 5000, 0, 300, 30),
    ROOM("Своя квартира", ItemCategory.REAL_ESTATE, 500000, 200, 5000, 400),

    // Транспорт
    BICYCLE("Велосипед", ItemCategory.TRANSPORT, 1500, 50, 0, 10), // Быстрее добираешься - больше работаешь
    JIGULI("Б/У Жигули", ItemCategory.TRANSPORT, 25000, 300, 150, -10), // Жрет бензин (траты на еду), но дает доход
    LADA("LADA", ItemCategory.TRANSPORT, 100000, 3000, 300, -10),
    BMW("BMW M5 G90", ItemCategory.TRANSPORT, 250000, 5000, 500, 100),
    AUDI("AUDI RS7", ItemCategory.TRANSPORT, 250000, 5000, 500, 100),

    // Отношения (Девушка/Парень, но требует огромных трат на содержание)
    GIRLFRIEND("Девушка", ItemCategory.PARTNER, 1000, 100, 500, 100),
    BOYFRIEND("Парень", ItemCategory.PARTNER, 1000, 400, 200, 100),

    // Одежда (Статус)
    ABIBAS("Костюм АБИБАС", ItemCategory.CLOTHES, 500, 50, 0, 10),
    GUCCI("Костюм ГУССИ", ItemCategory.CLOTHES, 50000, 500, 0, 1000); // Встречают по одежке - ЗП растет


    private final String title;
    private final ItemCategory category;
    private final int price;
    private final int bonusIncome;    // Плюс к доходу при нажатии "Работать"
    private final int extraExpense;   // Плюс к тратам при нажатии "Кушать"
    private final int bonusMaxHealth; // Увеличение максимального запаса здоровья

    Item(String title, ItemCategory category, int price, int bonusIncome, int extraExpense, int bonusMaxHealth) {
        this.title = title;
        this.category = category;
        this.price = price;
        this.bonusIncome = bonusIncome;
        this.extraExpense = extraExpense;
        this.bonusMaxHealth = bonusMaxHealth;
    }
}
