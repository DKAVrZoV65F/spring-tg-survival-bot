package com.example.survivalbot.repository;

import com.example.survivalbot.entity.Question;
import com.example.survivalbot.enums.Direction;
import com.example.survivalbot.enums.Stage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    @Query("SELECT q FROM Question q WHERE q.stage = :stage AND (q.direction = :direction OR q.direction IS NULL)")
    List<Question> findQuestionsForPlayer(@Param("stage") Stage stage, @Param("direction") Direction direction);
}
