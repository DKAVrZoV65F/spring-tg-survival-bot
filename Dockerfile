# Этап 1: Сборка (Builder)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Кэшируем зависимости (ускоряет повторную сборку)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Собираем без тестов
COPY src ./src
RUN mvn clean package -DskipTests


# Этап 2: Запуск (Runner)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Переключаемся на этого пользователя
USER root

# Устанавливаем часовой пояс (важно для @Scheduled!)
ENV TZ=Europe/Moscow
RUN apk add --no-cache tzdata curl && \
    ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && \
    echo $TZ > /etc/timezone

# Создаем системного пользователя и копируем собранный jar
RUN adduser -D -s /bin/sh springuser
COPY --from=builder --chown=springuser:springuser /app/target/*.jar app.jar
USER springuser

HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
