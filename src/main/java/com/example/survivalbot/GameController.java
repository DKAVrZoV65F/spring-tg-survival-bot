package com.example.survivalbot;

import com.example.survivalbot.entity.Player;
import com.example.survivalbot.entity.Question;
import com.example.survivalbot.enums.*;
import com.example.survivalbot.service.PlayerService;
import com.example.survivalbot.service.QuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class GameController implements LongPollingSingleThreadUpdateConsumer {

    private final PlayerService playerService;
    private final QuestionService questionService;
    private final TelegramClient telegramClient;

    @Override
    public void consume(Update update) {
        // 1. Обработка обычных ТЕКСТОВЫХ сообщений
        if (update.hasMessage() && update.getMessage().hasText()) {
            handleTextMessage(update);
        }
        else if (update.getBusinessMessage() != null) {   // Обработка бизнес-сообщений
            if (update.getBusinessMessage().getText().equals("/invite")) {
                sendInviteBanner(update);
            }
        }
        // 2. Обработка нажатий на INLINE-КНОПКИ
        else if (update.hasCallbackQuery()) {
            handleCallbackQuery(update);
        }
    }

    private void handleTextMessage(Update update) {
        String messageText = update.getMessage().getText();
        long chatId = update.getMessage().getChatId();
        String userName = update.getMessage().getFrom().getFirstName();

        Player player = playerService.getOrCreatePlayer(chatId, userName);

        if (messageText.equals("/start")) {
            switch (player.getBotState()) {
                case WAITING_FOR_GENDER -> sendGenderSelection(chatId);
                case WAITING_FOR_PET -> sendPetSelection(chatId);
                case WAITING_FOR_DIRECTION -> sendDirectionSelection(chatId);
                case IDLE -> sendMainMenu(chatId, player, null);
                case IN_EXAM -> sendMessage(chatId, "Ты сейчас на экзамене! Сначала закончи его.");
            }
        }
        // --- СИСТЕМА ПРОМОКОДОВ И ПАСХАЛОК ---
        else if (player.getBotState() == BotState.IDLE) {
            String command = messageText.trim().toUpperCase();

            switch (command) {
                case "HESOYAM" -> {
                    player.setMoney(player.getMoney() + 500000);
                    player.setHealth(playerService.getActualMaxHealth(player)); // Лечим до максимума

                    playerService.savePlayer(player);

                    sendMessage(chatId, "💰 ЧИТ-КОД АКТИВИРОВАН!\nТы получил 500.000 рублей и полностью вылечился!");
                    sendMainMenu(chatId, player, null); // Отправляем обновленное меню
                }
                case "AEZAKMI" -> {
                    player.setIntellect(player.getIntellect() + 500);
                    player.setExperience(player.getExperience() + 500);
                    playerService.savePlayer(player);

                    sendMessage(chatId, "🧠 ЧИТ-КОД АКТИВИРОВАН!\nТы внезапно поумнел и теперь готов к любым экзаменам.");
                    sendMainMenu(chatId, player, null);
                }
                case "MOM_HELP" -> {
                    player.setMoney(player.getMoney() + 5000);
                    playerService.savePlayer(player);

                    sendMessage(chatId, "☎️ Ты позвонил маме...\nМама перевела тебе 5000 рублей на пирожки!");
                    sendMainMenu(chatId, player, null);
                }
                default ->
                        sendMessage(chatId, "Я не знаю такую команду 🤷‍♂️\nИспользуй кнопки в меню или нажми /start");
            }
        } else {
            sendMessage(chatId, "Я понимаю только команду /start");
        }
    }

    private void handleCallbackQuery(Update update) {
        String callbackData = update.getCallbackQuery().getData();
        long chatId = update.getCallbackQuery().getMessage().getChatId();
        int messageId = update.getCallbackQuery().getMessage().getMessageId();
        String userName = update.getCallbackQuery().getFrom().getFirstName();

        Player player = playerService.getOrCreatePlayer(chatId, userName); // Передаем имя!

        // 1. Обработка выбора ПОЛА
        if (player.getBotState() == BotState.WAITING_FOR_GENDER) {
            deleteMessage(chatId, messageId);

            if (callbackData.equals("GENDER_MALE")) player.setGender(Gender.MALE);
            else if (callbackData.equals("GENDER_FEMALE")) player.setGender(Gender.FEMALE);

            player.setBotState(BotState.WAITING_FOR_PET);
            playerService.savePlayer(player);
            sendPetSelection(chatId);
        }

        // 2. Обработка выбора ПИТОМЦА
        else if (player.getBotState() == BotState.WAITING_FOR_PET) {
            deleteMessage(chatId, messageId);

            switch (callbackData) {
                case "PET_MACAW" -> player.setPetType(PetType.MACAW);
                case "PET_RAT" -> player.setPetType(PetType.RAT);
                case "PET_MOUSE" -> player.setPetType(PetType.MOUSE);
            }

            player.setBotState(BotState.WAITING_FOR_DIRECTION);
            playerService.savePlayer(player);
            sendDirectionSelection(chatId);
        }

        // 3. Обработка выбора НАПРАВЛЕНИЯ
        else if (player.getBotState() == BotState.WAITING_FOR_DIRECTION) {
            deleteMessage(chatId, messageId);

            switch (callbackData) {
                case "DIR_IT" -> player.setDirection(Direction.IT);
                case "DIR_MED" -> player.setDirection(Direction.MEDICINE);
                case "DIR_HUM" -> player.setDirection(Direction.HUMANITIES);
            }

            player.setBotState(BotState.IDLE);
            playerService.savePlayer(player);
            sendMainMenu(chatId, player, null);
        }

        // 4. ГЛАВНЫЙ ИГРОВОЙ ЦИКЛ
        else if (player.getBotState() == BotState.IDLE) {
            boolean isUpdated = false;
            Stage currentStage = player.getStage();

            // НАВИГАЦИЯ ПО МЕНЮ
            if (callbackData.equals("MENU_MAIN")) {
                sendMainMenu(chatId, player, messageId);
                return;
            } else if (callbackData.equals("MENU_SHOP")) {
                sendShopCategories(chatId, messageId, player);
                return;
            } else if (callbackData.equals("MENU_TOP")) {
                sendLeaderboard(chatId, messageId);
                return;
            } else if (callbackData.startsWith("SHOP_CAT_")) {
                String catName = callbackData.replace("SHOP_CAT_", "");
                ItemCategory category = ItemCategory.valueOf(catName);
                sendShopItems(chatId, player, category, messageId);
                return;
            }
            // ПОКУПКА ТОВАРА
            else if (callbackData.startsWith("SHOP_BUY_")) {
                String itemName = callbackData.replace("SHOP_BUY_", "");
                Item itemToBuy = Item.valueOf(itemName);

                if (player.getMoney() >= itemToBuy.getPrice()) {
                    player.setMoney(player.getMoney() - itemToBuy.getPrice());
                    player.getInventory().add(itemToBuy);
                    playerService.savePlayer(player);

                    sendMessage(chatId, "🛍 Поздравляю с покупкой: " + itemToBuy.getTitle());

                    sendShopItems(chatId, player, itemToBuy.getCategory(), messageId);
                } else {
                    sendMessage(chatId, "❌ Не хватает денег! Нужно: " + itemToBuy.getPrice());
                }
                return;
            }

            if (callbackData.equals("ACTION_STUDY")) {
                if (player.getHealth() >= 10 && player.getExperience() < currentStage.getRequiredExp()) {
                    player.setIntellect(player.getIntellect() + 10);
                    player.setHealth(player.getHealth() - 10);
                    int newExp = Math.min(player.getExperience() + 50, currentStage.getRequiredExp());
                    player.setExperience(newExp);
                    isUpdated = true;
                }
            } else if (callbackData.equals("ACTION_EAT")) {
                int cost = playerService.getActualFoodCost(player);
                int maxHp = playerService.getActualMaxHealth(player);

                if (player.getMoney() >= cost && player.getHealth() < maxHp) {
                    player.setMoney(player.getMoney() - cost);
                    player.setHealth(Math.min(maxHp, player.getHealth() + 20));
                    isUpdated = true;
                }
            } else if (callbackData.equals("ACTION_WORK")) {
                if (player.getHealth() >= 20) {
                    int chance = new java.util.Random().nextInt(100);

                    if (chance < 15) {
                        boolean isGoodEvent = new java.util.Random().nextBoolean();

                        if (isGoodEvent) {
                            player.setMoney(player.getMoney() + 5000);
                            sendMessage(chatId, "🎲 СЛУЧАЙНОЕ СОБЫТИЕ!\nТы шел на работу и нашел на дороге 5000 рублей! Фортуна на твоей стороне.");
                        } else {
                            player.setMoney(Math.max(0, player.getMoney() - 2000)); // Защита от ухода в минус
                            sendMessage(chatId, "🎲 СЛУЧАЙНОЕ СОБЫТИЕ!\nНачальник был не в духе и оштрафовал тебя на 2000 рублей за опоздание!");
                        }
                    } else {
                        int income = playerService.getActualWorkIncome(player);
                        player.setMoney(player.getMoney() + income);
                    }

                    player.setHealth(player.getHealth() - 20);
                    int newExp = Math.min(player.getExperience() + 10, currentStage.getRequiredExp());
                    player.setExperience(newExp);
                    isUpdated = true;
                }
            }
            // ----- ДОБАВЛЯЕМ ОБРАБОТКУ МАГАЗИНА -----
            else if (callbackData.startsWith("SHOP_BUY_")) {
                // Получаем название предмета (например, "SHOP_BUY_CAR" -> "CAR")
                String itemName = callbackData.replace("SHOP_BUY_", "");
                Item itemToBuy = Item.valueOf(itemName);

                if (player.getInventory().contains(itemToBuy)) {
                    sendMessage(chatId, "❌ У тебя уже есть " + itemToBuy.getTitle());
                } else if (player.getMoney() >= itemToBuy.getPrice()) {
                    player.setMoney(player.getMoney() - itemToBuy.getPrice());
                    player.getInventory().add(itemToBuy);
                    isUpdated = true;
                    sendMessage(chatId, "🛍 Ты успешно приобрел: " + itemToBuy.getTitle());
                } else {
                    sendMessage(chatId, "❌ Не хватает денег! Нужно: " + itemToBuy.getPrice());
                }
            }
            // ОБРАБОТКА НАЖАТИЯ "СДАТЬ ЭКЗАМЕН"
            else if (callbackData.equals("ACTION_EXAM")) {
                if (player.getMoney() >= currentStage.getExamCost()) {
                    Question q = questionService.getRandomQuestion(currentStage, player.getDirection());
                    if (q == null) {
                        sendMessage(chatId, "Вопросы для этой стадии еще в разработке!");
                        return;
                    }

                    // Списываем деньги, меняем статус, запоминаем ID вопроса
                    player.setMoney(player.getMoney() - currentStage.getExamCost());
                    player.setBotState(BotState.IN_EXAM);
                    player.setCurrentQuestionId(q.getId());
                    playerService.savePlayer(player);

                    // Отправляем вопрос (метод напишем ниже)
                    sendQuestionForm(chatId, q, messageId);
                    return;
                } else {
                    sendMessage(chatId, "❌ Не хватает денег на взят... кхм, на репетиторов! Нужно " + currentStage.getExamCost() + " руб.");
                }
            }

            if (isUpdated) {
                playerService.savePlayer(player);
                sendMainMenu(chatId, player, messageId);
            }
        }

        // 5. ОБРАБОТКА ВЫБОРА: СПО ИЛИ 10 КЛАСС
        else if (player.getBotState() == BotState.WAITING_FOR_PATH) {
            deleteMessage(chatId, messageId);

            switch (callbackData) {
                case "PATH_SPO" -> {
                    player.setStage(Stage.SPO);
                    player.setHealth(Stage.SPO.getMaxHealth());
                }
                case "PATH_EGE" -> {
                    player.setStage(Stage.EGE);
                    player.setHealth(Stage.EGE.getMaxHealth());
                }
                case "PATH_MASTER" -> {
                    player.setStage(Stage.MASTER);
                    player.setHealth(Stage.MASTER.getMaxHealth());
                }
                default -> {
                    player.setStage(Stage.WORK);
                    player.setHealth(Stage.WORK.getMaxHealth());
                }
            }

            player.setBotState(BotState.IDLE);
            playerService.savePlayer(player);

            sendMessage(chatId, "Отличный выбор! Добро пожаловать на этап: " + player.getStage().getTitle());
            sendMainMenu(chatId, player, null);
        }

        // 6. ИГРОК НА ЭКЗАМЕНЕ (Проверка ответа)
        else if (player.getBotState() == BotState.IN_EXAM) {
            Question q = questionService.getById(player.getCurrentQuestionId());
            String userAnswer = callbackData.replace("ANS_", "");

            if (userAnswer.equals(q.getCorrectOption())) {
                deleteMessage(chatId, messageId);
                player.setExperience(0);

                // --- ОТПРАВЛЯЕМ ПОБЕДНЫЙ МЕМ ---
                sendMeme(chatId, "https://http.cat/200", "🔥 ЭКЗАМЕН СДАН! Твой интеллект просто зашкаливает!");

                // МАРШРУТИЗАЦИЯ ПО СТАДИЯМ
                if (player.getStage() == Stage.KINDERGARTEN) {
                    player.setStage(Stage.OGE);
                    player.setHealth(Stage.OGE.getMaxHealth());
                    player.setBotState(BotState.IDLE);
                    sendMessage(chatId, "🎉 ПОЗДРАВЛЯЮ! Ты закончил Садик и переходишь на этап: " + Stage.OGE.getTitle());
                    sendMainMenu(chatId, player, null);
                } else if (player.getStage() == Stage.OGE) {
                    // ЕСЛИ СДАЛ ОГЭ -> ПРЕДЛАГАЕМ ВЫБОР ПУТИ
                    player.setBotState(BotState.WAITING_FOR_PATH);
                    sendMessage(chatId, "🎉 ОГЭ СДАНО! Перед тобой открыты все двери. Куда пойдешь дальше?");
                    sendPathSelection(chatId, Stage.OGE); // Метод создадим ниже
                } else if (player.getStage() == Stage.SPO || player.getStage() == Stage.EGE) {
                    // СПО и ЕГЭ ведут в Бакалавриат
                    player.setStage(Stage.BACHELOR);
                    player.setHealth(Stage.BACHELOR.getMaxHealth());
                    player.setBotState(BotState.IDLE);
                    sendMessage(chatId, "🎉 ПОЗДРАВЛЯЮ! Ты поступил на: " + Stage.BACHELOR.getTitle());
                    sendMainMenu(chatId, player, null);
                } else if (player.getStage() == Stage.BACHELOR) {
                    // ЕСЛИ СДАЛ Бакалавриат -> ПРЕДЛАГАЕМ ВЫБОР ПУТИ
                    player.setBotState(BotState.WAITING_FOR_PATH);
                    sendMessage(chatId, "🎉 Бакалавриат СДАН! Перед тобой открыты все двери. Куда пойдешь дальше?");
                    sendPathSelection(chatId, Stage.BACHELOR); // Метод создадим ниже
                } else {
                    // РАБОТА
                    player.setStage(Stage.WORK);
                    player.setHealth(Stage.WORK.getMaxHealth());
                    player.setBotState(BotState.IDLE);
                    sendMessage(chatId, "🎉 ПОЗДРАВЛЯЮ! Ты поступил на: " + Stage.WORK.getTitle());
                    sendMainMenu(chatId, player, null);
                }

                playerService.savePlayer(player);
            } else {
                player.setExperience(player.getExperience() / 2); // Режем опыт пополам
                player.setBotState(BotState.IDLE); // Возвращаем в меню
                playerService.savePlayer(player);

                deleteMessage(chatId, messageId);
                sendMessage(chatId, "❌ ОШИБКА! Правильный ответ: " + q.getCorrectOption() + ". Ты завалил экзамен, потерял деньги и половину опыта. Иди учись заново!");
                sendMeme(chatId, "https://http.cat/404", "😭 ФАТАЛЬНАЯ ОШИБКА!\nПравильный ответ был: " + q.getCorrectOption());
                sendMainMenu(chatId, player, null);
            }
        }
    }

    private void sendGenderSelection(long chatId) {
        InlineKeyboardButton btnMale = InlineKeyboardButton.builder().text("👦 Мальчик").callbackData("GENDER_MALE").build();
        InlineKeyboardButton btnFemale = InlineKeyboardButton.builder().text("👧 Девочка").callbackData("GENDER_FEMALE").build();
        InlineKeyboardRow row = new InlineKeyboardRow(btnMale, btnFemale);
        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder().keyboardRow(row).build();

        SendMessage message = SendMessage.builder().chatId(chatId).text("Привет! Давай создадим персонажа. Выбери пол:")
                .replyMarkup(markup).build();
        executeMessage(message);
    }

    private void sendPetSelection(long chatId) {
        InlineKeyboardButton btnMacaw = InlineKeyboardButton.builder().text("🦜 Голубая Ара").callbackData("PET_MACAW").build();
        InlineKeyboardButton btnRat = InlineKeyboardButton.builder().text("🐀 Крыса").callbackData("PET_RAT").build();
        InlineKeyboardButton btnMouse = InlineKeyboardButton.builder().text("🐁 Мышь").callbackData("PET_MOUSE").build();

        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btnMacaw))
                .keyboardRow(new InlineKeyboardRow(btnRat))
                .keyboardRow(new InlineKeyboardRow(btnMouse))
                .build();

        SendMessage message = SendMessage.builder().chatId(chatId).text("Отличный выбор! Теперь выбери своего героя:")
                .replyMarkup(markup).build();
        executeMessage(message);
    }

    private void sendDirectionSelection(long chatId) {
        InlineKeyboardButton btnIt = InlineKeyboardButton.builder().text("💻 IT-специалист").callbackData("DIR_IT").build();
        InlineKeyboardButton btnMed = InlineKeyboardButton.builder().text("🩺 Медик").callbackData("DIR_MED").build();
        InlineKeyboardButton btnHum = InlineKeyboardButton.builder().text("⚖️ Гуманитарий").callbackData("DIR_HUM").build();

        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btnIt))
                .keyboardRow(new InlineKeyboardRow(btnMed))
                .keyboardRow(new InlineKeyboardRow(btnHum))
                .build();

        SendMessage message = SendMessage.builder().chatId(chatId).text("Кем ты хочешь стать в будущем?")
                .replyMarkup(markup).build();
        executeMessage(message);
    }

    private void sendMainMenu(long chatId, Player player, Integer messageId) {
        boolean hasPartner = player.getInventory().contains(Item.GIRLFRIEND) || player.getInventory().contains(Item.BOYFRIEND);

        String petIcon = switch (player.getPetType()) {
            case MACAW -> "🦜";
            case RAT -> "🐀";
            case MOUSE -> "🐁";
        };

        if (hasPartner) petIcon = petIcon + "❤️" + petIcon;

        String dirIcon = switch (player.getDirection()) {
            case IT -> "💻 IT (+20% ЗП)";
            case MEDICINE -> "🩺 Медик (+30 HP)";
            case HUMANITIES -> "⚖️ Гум. (-20% Траты)";
        };

        Stage stage = player.getStage();
        int currentExp = player.getExperience() == null ? 0 : player.getExperience();
        String xpBar = generateProgressBar(currentExp, stage.getRequiredExp());

        int maxHp = playerService.getActualMaxHealth(player);
        int income = playerService.getActualWorkIncome(player);
        int cost = playerService.getActualFoodCost(player);

        long propertyCount = player.getInventory().stream().filter(item -> item.getCategory() != ItemCategory.PARTNER).count();

        String text = String.format("""
                        %s Твой профиль:
                        🎓 Направление: %s
                        📚 Этап: %s
                        
                        📈 Опыт: %s %d/%d
                        
                        💰 Деньги: %d руб.
                        ❤️ Здоровье: %d/%d
                        🧠 Интеллект: %d
                        
                        🏢 Твое имущество: %d шт.
                        
                        Выбери действие ниже:
                        """, petIcon, dirIcon, stage.getTitle(),
                xpBar, currentExp, stage.getRequiredExp(),
                player.getMoney(), player.getHealth(), maxHp, player.getIntellect(),
                propertyCount);

        String eatText = String.format("🍔 Кушать (-%d💰, +20❤️)", cost);
        String workText = String.format("🧹 Работать (+%d💰, -20❤️)", income);

        InlineKeyboardButton btnStudy = InlineKeyboardButton.builder().text("📚 Учиться (+50 Опыт)").callbackData("ACTION_STUDY").build();
        InlineKeyboardButton btnEat = InlineKeyboardButton.builder().text(eatText).callbackData("ACTION_EAT").build();
        InlineKeyboardButton btnWork = InlineKeyboardButton.builder().text(workText).callbackData("ACTION_WORK").build();

        InlineKeyboardButton btnShop = InlineKeyboardButton.builder().text("🛒 МАГАЗИН").callbackData("MENU_SHOP").build();
        InlineKeyboardButton btnTop = InlineKeyboardButton.builder().text("🏆 ТОП ИГРОКОВ").callbackData("MENU_TOP").build();

        InlineKeyboardMarkup.InlineKeyboardMarkupBuilder markupBuilder = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btnStudy))
                .keyboardRow(new InlineKeyboardRow(btnEat))
                .keyboardRow(new InlineKeyboardRow(btnWork))
                .keyboardRow(new InlineKeyboardRow(btnShop, btnTop));

        if (currentExp >= stage.getRequiredExp()) {
            String examText = String.format("🎓 СДАТЬ ЭКЗАМЕН (Цена: %d💰)", stage.getExamCost());
            InlineKeyboardButton btnExam = InlineKeyboardButton.builder().text(examText).callbackData("ACTION_EXAM").build();
            markupBuilder.keyboardRow(new InlineKeyboardRow(btnExam));
        }

        editOrCreateMessage(chatId, messageId, text, markupBuilder.build());
    }

    private void executeMessage(SendMessage message) {
        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            log.error("Ошибка отправки: ", e);
        }
    }

    private void sendMessage(long chatId, String text) {
        SendMessage message = SendMessage.builder().chatId(chatId).text(text).build();
        try {
            telegramClient.execute(message);
        } catch (TelegramApiException e) {
            log.error("Ошибка: ", e);
        }
    }

    private void deleteMessage(long chatId, int messageId) {
        org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage deleteMessage =
                org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage.builder()
                        .chatId(chatId)
                        .messageId(messageId)
                        .build();
        try {
            telegramClient.execute(deleteMessage);
        } catch (TelegramApiException e) {
            log.error("Ошибка при удалении сообщения: ", e);
        }
    }

    // Генератор полоски опыта (10 квадратиков)
    private String generateProgressBar(int current, int max) {
        int totalBars = 10;
        int filledBars = (int) ((double) current / max * totalBars);

        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < totalBars; i++) {
            if (i < filledBars) bar.append("🟩");
            else bar.append("⬜");
        }
        bar.append("]");
        return bar.toString();
    }

    private void sendQuestionForm(long chatId, Question q, Integer messageId) {
        String text = "📝 ЭКЗАМЕН!\n\n" + q.getText();

        InlineKeyboardButton btnA = InlineKeyboardButton.builder().text("A) " + q.getOptionA()).callbackData("ANS_A").build();
        InlineKeyboardButton btnB = InlineKeyboardButton.builder().text("B) " + q.getOptionB()).callbackData("ANS_B").build();
        InlineKeyboardButton btnC = InlineKeyboardButton.builder().text("C) " + q.getOptionC()).callbackData("ANS_C").build();
        InlineKeyboardButton btnD = InlineKeyboardButton.builder().text("D) " + q.getOptionD()).callbackData("ANS_D").build();

        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btnA))
                .keyboardRow(new InlineKeyboardRow(btnB))
                .keyboardRow(new InlineKeyboardRow(btnC))
                .keyboardRow(new InlineKeyboardRow(btnD))
                .build();

        org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText editMessage =
                org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText.builder()
                        .chatId(chatId)
                        .messageId(messageId)
                        .text(text)
                        .replyMarkup(markup)
                        .build();
        try {
            telegramClient.execute(editMessage);
        } catch (TelegramApiException e) {
            log.error("Ошибка при отправке вопроса: ", e);
        }
    }

    private void sendPathSelection(long chatId, Stage stage) {
        InlineKeyboardButton btn1;
        InlineKeyboardButton btn2;
        if (stage == Stage.OGE) {
            btn1 = InlineKeyboardButton.builder().text("🛠 Пойти в Колледж (СПО)").callbackData("PATH_SPO").build();
            btn2 = InlineKeyboardButton.builder().text("📚 Остаться в 10-11 классе").callbackData("PATH_EGE").build();
        } else {
            btn1 = InlineKeyboardButton.builder().text("🛠 Пойти на Работу").callbackData("PATH_WORK").build();
            btn2 = InlineKeyboardButton.builder().text("📚 Пойти в Магистратуру").callbackData("PATH_MASTER").build();
        }

        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btn1))
                .keyboardRow(new InlineKeyboardRow(btn2))
                .build();

        SendMessage message;
        if (stage == Stage.OGE) {
            message = SendMessage.builder()
                    .chatId(chatId)
                    .text("""
                            Твой выбор определит твое будущее:
                            
                            🛠 Колледж: Можно раньше пойти работать, но сложнее учиться.
                            📚 10-11 класс: Работать нельзя, только хардкорная учеба к ЕГЭ.""")
                    .replyMarkup(markup)
                    .build();
        } else {
            message = SendMessage.builder()
                    .chatId(chatId)
                    .text("""
                            Твой выбор определит твое будущее:
                            
                            🛠 Работа: Работаешь.
                            📚 Магистратура:Зарплата.""")
                    .replyMarkup(markup)
                    .build();
        }

        executeMessage(message);
    }

    // МЕНЮ 1: Категории магазина
    private void sendShopCategories(long chatId, Integer messageId, Player player) {
        String text = "🛒 Магазин\n\nКуда потратим твои кровно заработанные?";

        InlineKeyboardMarkup.InlineKeyboardMarkupBuilder markupBuilder = InlineKeyboardMarkup.builder();

        for (ItemCategory cat : ItemCategory.values()) {
            if (cat == ItemCategory.PARTNER && player.getStage().ordinal() <= Stage.OGE.ordinal()) {
                continue;
            }

            InlineKeyboardButton btn = InlineKeyboardButton.builder()
                    .text(cat.getTitle())
                    .callbackData("SHOP_CAT_" + cat.name())
                    .build();
            markupBuilder.keyboardRow(new InlineKeyboardRow(btn));
        }

        InlineKeyboardButton btnBack = InlineKeyboardButton.builder().text("🔙 Назад").callbackData("MENU_MAIN").build();
        markupBuilder.keyboardRow(new InlineKeyboardRow(btnBack));

        editOrCreateMessage(chatId, messageId, text, markupBuilder.build());
    }

    // МЕНЮ 2: Товары внутри категории
    private void sendShopItems(long chatId, Player player, ItemCategory category, Integer messageId) {
        String text = "Раздел: " + category.getTitle() + "\nВыберите товар для покупки:";
        InlineKeyboardMarkup.InlineKeyboardMarkupBuilder markupBuilder = InlineKeyboardMarkup.builder();

        boolean hasItems = false;

        for (Item item : Item.values()) {
            if (item.getCategory() == category) {

                if (item == Item.GIRLFRIEND && player.getGender() == Gender.FEMALE) continue;
                if (item == Item.BOYFRIEND && player.getGender() == Gender.MALE) continue;

                if (!player.getInventory().contains(item)) {
                    hasItems = true;
                    String btnText = String.format("%s (%d💰)", item.getTitle(), item.getPrice());
                    InlineKeyboardButton btn = InlineKeyboardButton.builder()
                            .text(btnText)
                            .callbackData("SHOP_BUY_" + item.name())
                            .build();
                    markupBuilder.keyboardRow(new InlineKeyboardRow(btn));
                }
            }
        }

        if (!hasItems) {
            text = "Раздел: " + category.getTitle() + "\n\n😎 Ты уже скупил всё в этом разделе!";
        }

        InlineKeyboardButton btnBack = InlineKeyboardButton.builder().text("🔙 Назад в отделы").callbackData("MENU_SHOP").build();
        markupBuilder.keyboardRow(new InlineKeyboardRow(btnBack));

        editOrCreateMessage(chatId, messageId, text, markupBuilder.build());
    }

    private void editOrCreateMessage(long chatId, Integer messageId, String text, InlineKeyboardMarkup markup) {
        if (messageId != null) {
            org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText editMessage =
                    org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText.builder()
                            .chatId(chatId).messageId(messageId).text(text).replyMarkup(markup).build();
            try {
                telegramClient.execute(editMessage);
            } catch (TelegramApiException e) {
                log.error("Ошибка: ", e);
            }
        } else {
            SendMessage message = SendMessage.builder().chatId(chatId).text(text).replyMarkup(markup).build();
            executeMessage(message);
        }
    }

    private void sendMeme(long chatId, String imageUrl, String caption) {
        SendPhoto sendPhoto = SendPhoto.builder()
                .chatId(chatId)
                .photo(new InputFile(imageUrl))
                .caption(caption)
                .build();
        try {
            telegramClient.execute(sendPhoto);
        } catch (TelegramApiException e) {
            log.error("Ошибка при отправке мема: ", e);
        }
    }

    private void sendLeaderboard(long chatId, Integer messageId) {
        List<Player> topPlayers = playerService.getTopPlayers();
        StringBuilder text = new StringBuilder("🏆 ТОП-10 БОГАЧЕЙ СЕРВЕРА 🏆\n\n");

        for (int i = 0; i < topPlayers.size(); i++) {
            Player p = topPlayers.get(i);
            String name = p.getPlayerName() != null ? p.getPlayerName() : "Аноним";

            String medal = switch (i) {
                case 0 -> "🥇";
                case 1 -> "🥈";
                case 2 -> "🥉";
                default -> (i + 1) + ".";
            };

            text.append(medal).append(" ").append(name).append(" — ").append(p.getMoney()).append(" 💰\n");
        }

        InlineKeyboardButton btnBack = InlineKeyboardButton.builder().text("🔙 Назад").callbackData("MENU_MAIN").build();
        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder().keyboardRow(new InlineKeyboardRow(btnBack)).build();

        editOrCreateMessage(chatId, messageId, text.toString(), markup);
    }

    private void sendInviteBanner(Update update) {
        Message messageBusiness = update.getBusinessMessage();
        Long chatId = messageBusiness.getChat().getId();
        String businessConnectionId = messageBusiness.getBusinessConnectionId();

        String botUsername = "RatRaceSim_bot";
        InputStream imageStream = getClass().getResourceAsStream("/banner.png");

        if (imageStream == null) {
            log.error("Картинка banner.jpg не найдена в папке resources!");
            sendMessage(chatId, "Картинка потерялась, но ты всё равно заходи: https://t.me/" + botUsername);
            return;
        }

        InlineKeyboardButton btnPlay = InlineKeyboardButton.builder()
                .text("🎮 Начать игру!")
                .url("https://t.me/" + botUsername)
                .build();

        InlineKeyboardMarkup markup = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(btnPlay))
                .build();

        String caption = """
                🔥 **Крысиные Бега: Симулятор** 🔥
                
                Пройди путь от детского сада до списка Forbes!
                Заведи питомца, сдавай экзамены, покупай тачки и стань самым богатым на сервере 💰
                """;

        SendPhoto sendPhoto = SendPhoto.builder()
                .chatId(chatId)
                .businessConnectionId(businessConnectionId)
                .photo(new InputFile(imageStream, "banner.png"))
                .caption(caption)
                .parseMode("Markdown")
                .replyMarkup(markup)
                .build();

        try {
            telegramClient.execute(sendPhoto);
        } catch (TelegramApiException e) {
            log.error("Ошибка при отправке баннера: ", e);
        }
    }
}
