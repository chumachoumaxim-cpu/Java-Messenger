FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

# Копируем корневой pom и common-module для кеширования зависимостей
COPY pom.xml ./pom.xml
COPY common-module/pom.xml ./common-module/pom.xml
COPY messenger/pom.xml ./messenger/pom.xml
RUN mvn dependency:go-offline -pl common-module,messenger -B --no-transfer-progress

# Копируем исходники и собираем
COPY common-module/src ./common-module/src
COPY messenger/src ./messenger/src
RUN mvn install -pl common-module -B --no-transfer-progress -q
RUN mvn package -pl messenger -DskipTests -B --no-transfer-progress -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/messenger/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
