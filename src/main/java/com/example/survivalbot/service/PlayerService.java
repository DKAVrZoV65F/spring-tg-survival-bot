package com.example.survivalbot.service;

import com.example.survivalbot.entity.Player;
import com.example.survivalbot.enums.BotState;
import com.example.survivalbot.enums.Direction;
import com.example.survivalbot.enums.Item;
import com.example.survivalbot.enums.Stage;
import com.example.survivalbot.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;

    public void savePlayer(Player player) {
        playerRepository.save(player);
    }

    public Player getOrCreatePlayer(long chatId, String playerName) {
        Optional<Player> playerOpt = playerRepository.findByChatId(chatId);

        Player player;
        if (playerOpt.isPresent()) {
            player = playerOpt.get();
        } else {
            player = new Player();
            player.setChatId(chatId);
            player.setBotState(BotState.WAITING_FOR_GENDER);
            player.setStage(Stage.KINDERGARTEN);
            player.setMoney(100);
            player.setHealth(100);
            player.setIntellect(0);
            player.setExperience(0);
            player.setInventory(new java.util.ArrayList<>());
        }

        player.setPlayerName(playerName);
        return playerRepository.save(player);
    }

    public List<Player> getTopPlayers() {
        return playerRepository.findTop10ByOrderByMoneyDesc();
    }

    public int getActualWorkIncome(Player player) {
        int base = player.getStage().getWorkIncome();
        int bonus = player.getInventory().stream().mapToInt(Item::getBonusIncome).sum();
        int total = base + bonus;

        // IT-шники лутают больше денег
        if (player.getDirection() == Direction.IT) {
            total = (int) (total * 1.2);
        }
        return total;
    }

    public int getActualFoodCost(Player player) {
        int base = player.getStage().getFoodCost();
        int extra = player.getInventory().stream().mapToInt(Item::getExtraExpense).sum();
        int total = base + extra;

        // Гуманитарии умеют экономить
        if (player.getDirection() == Direction.HUMANITIES) {
            total = (int) (total * 0.8);
        }
        return total;
    }

    public int getActualMaxHealth(Player player) {
        int base = player.getStage().getMaxHealth();
        int bonus = player.getInventory().stream().mapToInt(Item::getBonusMaxHealth).sum();
        int total = base + bonus;

        // Медики знают, как следить за здоровьем
        if (player.getDirection() == Direction.MEDICINE) {
            total += 30;
        }
        return total;
    }
}
