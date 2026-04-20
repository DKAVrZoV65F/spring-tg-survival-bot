package com.example.survivalbot.entity;

import com.example.survivalbot.enums.Direction;
import com.example.survivalbot.enums.Stage;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "questions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Stage stage;

    @Enumerated(EnumType.STRING)
    private Direction direction;

    private String text;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;

    private String correctOption;
}
