# Imagem do back end do Sobra para hospedagem (Render, Railway...).
# Etapa 1: compila o .jar com Maven (os testes ficam de fora porque precisam de um PostgreSQL).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# Etapa 2: só o Java para rodar, imagem menor.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# A porta vem da variável PORT (o Render define); localmente cai na 8084.
EXPOSE 8084
# Limita a memória para caber no plano grátis (512 MB).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
