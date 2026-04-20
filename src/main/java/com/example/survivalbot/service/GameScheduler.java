package com.example.survivalbot.service;

import com.example.survivalbot.entity.Player;
import com.example.survivalbot.enums.BotState;
import com.example.survivalbot.enums.Stage;
import com.example.survivalbot.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameScheduler {

    private final PlayerRepository playerRepository;
    private final TelegramClient telegramClient;

    @Scheduled(cron = "0 12 * * * *")
    public void passiveDrain() {
        log.info("⏳ Запуск фонового процесса: Голод и усталость...");

        List<Player> players = playerRepository.findAll();

        for (Player player : players) {
            if (player.getBotState() == BotState.IDLE) {

                // Отнимаем по 5 здоровья каждую минуту
                player.setHealth(player.getHealth() - 5);

                // Если здоровье упало до 0 (или ниже)
                if (player.getHealth() <= 0) {
                    player.setHealth(0);

                    sendAlert(player.getChatId(), "🚨 ВНИМАНИЕ! Твой питомец падает в обморок от истощения! Срочно зайди в игру и покорми его!");
                }
            }
        }

        playerRepository.saveAll(players);
    }

    private void sendAlert(long chatId, String text) {
        SendMessage message = SendMessage.builder().chatId(chatId).text(text).build();
        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            log.error("Не удалось отправить алерт: ", e);
        }
    }

    @Scheduled(cron = "0 0 23 * * *")
    public void dailyStipend() {
        log.info("💰 Выдача ежедневной стипендии/зарплаты...");

        List<Player> players = playerRepository.findAll();

        for (Player player : players) {
            if (player.getStage().ordinal() >= Stage.SPO.ordinal()) { // Даем стипендию только студентам и рабочим
                player.setMoney(player.getMoney() + 500);

                // Рассылаем уведомления
                sendAlert(player.getChatId(), "🏦 БАНК: Вам начислена ежедневная стипендия/пособие: +500 руб!");
            }
        }

        playerRepository.saveAll(players);
    }
}
