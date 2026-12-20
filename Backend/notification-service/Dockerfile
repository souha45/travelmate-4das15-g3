

# ---------- Étape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# On copie d'abord le pom : les dépendances sont mises en cache
# tant que le pom ne change pas (build beaucoup plus rapide ensuite)
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# ---------- Étape 2 : exécution ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

# Utilisateur non-root (bonne pratique de sécurité)
RUN groupadd --system spring && useradd --system --gid spring spring
USER spring

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8087
ENTRYPOINT ["java", "-jar", "/app/app.jar"]