package com.example.survivalbot.repository;

import com.example.survivalbot.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {

    Optional<Player> findByChatId(Long chatId);

    List<Player> findTop10ByOrderByMoneyDesc();
}
