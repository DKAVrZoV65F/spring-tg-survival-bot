package com.example.survivalbot.entity;

import com.example.survivalbot.enums.*;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "players")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private Long chatId;

    @Enumerated(EnumType.STRING)
    private BotState botState;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    private PetType petType;

    @Enumerated(EnumType.STRING)
    private Direction direction;

    @Enumerated(EnumType.STRING)
    private Stage stage;

    private Integer money;
    private Integer intellect;
    private Integer health;

    private Integer level;
    private Integer experience;
    private Long currentQuestionId;
    private String playerName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "player_items", joinColumns = @JoinColumn(name = "player_id"))
    @Enumerated(EnumType.STRING)
    private List<Item> inventory = new ArrayList<>();
}
