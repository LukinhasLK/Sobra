# Imagem do back end do Sobra para hospedagem (Render, Railway, Fly.io...).
# Construir:  docker build -t sobra-backend .      (dentro da pasta backend/)
# Rodar:      docker run -p 8084:8084 -e SOBRA_DB_URL=... -e SOBRA_DB_USUARIO=... -e SOBRA_DB_SENHA=... sobra-backend

# ---- Etapa 1: compila o .jar com Maven e Java 21 ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# Baixa as dependências antes de copiar o código: se só o código mudar, o Docker reaproveita esta camada.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Os testes precisam de um PostgreSQL; rode-os antes (mvn test), não aqui.
RUN mvn -B -q -DskipTests package && cp target/*.jar /src/app.jar

# ---- Etapa 2: só o Java (JRE) e o .jar, bem menor ----
FROM eclipse-temurin:21-jre
WORKDIR /app
# Usuário sem privilégios: se alguém explorar uma falha, não vira root no contêiner.
RUN groupadd --system sobra && useradd --system --gid sobra --no-create-home sobra
COPY --from=build /src/app.jar /app/app.jar
USER sobra

# Perfil de produção: exige HTTPS (via proxy da hospedagem) e não carrega os dados de exemplo (V003).
ENV SPRING_PROFILES_ACTIVE=prod
# A hospedagem informa a porta em PORT; o application.yml já lê ${PORT:8084}.
ENV PORT=8084
EXPOSE 8084
# MaxRAMPercentage: usa até 75% da memória do contêiner (planos pequenos têm 512 MB).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
