# Stage 1 : compilation avec Maven et Java 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copier d'abord le fichier Maven pour favoriser le cache
COPY pom.xml .

# Télécharger les dépendances
RUN mvn -B dependency:go-offline

# Copier les sources
COPY src ./src

# Compiler et produire le JAR exécutable
RUN mvn -B clean package -DskipTests

# Stage 2 : image d'exécution plus légère
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

# Créer un utilisateur non privilégié
RUN useradd --system --uid 10001 appuser

# Copier uniquement le JAR produit par le stage précédent
COPY --from=build --chown=10001:10001 /build/target/*.jar /app/app.jar

USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]