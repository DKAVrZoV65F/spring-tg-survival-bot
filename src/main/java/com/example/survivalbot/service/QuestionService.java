package com.example.survivalbot.service;

import com.example.survivalbot.entity.Question;
import com.example.survivalbot.enums.Direction;
import com.example.survivalbot.enums.Stage;
import com.example.survivalbot.repository.QuestionRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final Random random = new Random();

    // Заполняем базу базовыми вопросами при старте приложения
    @PostConstruct
    public void initQuestions() {
        if (questionRepository.count() == 0) {
            questionRepository.saveAll(List.of(
                    new Question(null, Stage.KINDERGARTEN, null, "Сколько будет 2 + 2?", "3", "4", "5", "Семь", "B"),
                    new Question(null, Stage.KINDERGARTEN, null, "Какого цвета трава?", "Синяя", "Красная", "Зеленая", "Серо-буро-малиновая", "C"),
                    new Question(null, Stage.KINDERGARTEN, null, "Что пьет корова?", "Молоко", "Воду", "Бензин", "Колу", "B"),
                    new Question(null, Stage.OGE, null, "Расшифруй аббревиатуру ПК:", "Персональный компьютер", "Просто кот", "Папин калькулятор", "Пирожок с картошкой", "A"),
                    new Question(null, Stage.OGE, null, "Реши уравнение: x - 5 = 10", "5", "15", "10", "0", "B"),

                    // === IT - ВЕТКА ===
                    new Question(null, Stage.SPO, Direction.IT, "Что означает HTML?", "Hyper Text Markup Language", "Home Tool Markup Language", "Hyperlinks Text Mark Language", "Hello To My Laptop", "A"),
                    new Question(null, Stage.EGE, Direction.IT, "Сколько бит в одном байте?", "4", "8", "16", "32", "B"),
                    new Question(null, Stage.BACHELOR, Direction.IT, "Что такое Полиморфизм в ООП?", "Много форм одного метода", "Скрытие данных", "Наследование от двух классов", "Много багов", "A"),
                    new Question(null, Stage.MASTER, Direction.IT, "Какая структура данных работает по принципу LIFO?", "Очередь (Queue)", "Стек (Stack)", "Дерево (Tree)", "Граф", "B"),

                    // === МЕДИЦИНА - ВЕТКА ===
                    new Question(null, Stage.SPO, Direction.MEDICINE, "Сколько камер в сердце человека?", "2", "3", "4", "5", "C"),
                    new Question(null, Stage.EGE, Direction.MEDICINE, "Какая группа крови универсальный донор?", "I (0)", "II (A)", "III (B)", "IV (AB)", "A"),
                    new Question(null, Stage.BACHELOR, Direction.MEDICINE, "Как называется гормон стресса?", "Инсулин", "Дофамин", "Кортизол", "Мелатонин", "C"),
                    new Question(null, Stage.MASTER, Direction.MEDICINE, "Какой орган вырабатывает желчь?", "Желудок", "Печень", "Почки", "Поджелудочная", "B"),

                    // === ГУМАНИТАРИИ - ВЕТКА ===
                    new Question(null, Stage.SPO, Direction.HUMANITIES, "В каком году отменили крепостное право?", "1861", "1917", "1812", "1991", "A"),
                    new Question(null, Stage.EGE, Direction.HUMANITIES, "Кто написал 'Войну и мир'?", "Пушкин", "Достоевский", "Толстой", "Лермонтов", "C"),
                    new Question(null, Stage.BACHELOR, Direction.HUMANITIES, "Что изучает онтология?", "Происхождение слов", "Бытие и сущее", "Мораль", "Политику", "B"),
                    new Question(null, Stage.MASTER, Direction.HUMANITIES, "Как называется форма правления, где власть у немногих?", "Монархия", "Демократия", "Олигархия", "Тирания", "C")
            ));
        }
    }

    // Найти вопрос по ID (когда игрок отвечает)
    public Question getById(Long id) {
        return questionRepository.findById(id).orElse(null);
    }

    public Question getRandomQuestion(Stage stage, Direction direction) {
        List<Question> questions = questionRepository.findQuestionsForPlayer(stage, direction);
        if (questions.isEmpty()) return null;
        return questions.get(random.nextInt(questions.size()));
    }
}
