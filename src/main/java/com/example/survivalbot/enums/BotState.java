package com.example.survivalbot.enums;

public enum BotState {
    WAITING_FOR_GENDER,    // Ждем, когда выберет пол
    WAITING_FOR_PET,       // Ждем выбор животного
    WAITING_FOR_DIRECTION, // Ждем выбор направления
    IDLE,                  // Просто сидит в главном меню (готов к игре)
    IN_EXAM,                // Сдает экзамен (нельзя кушать и работать)
    WAITING_FOR_PATH // Ждем выбор
}
