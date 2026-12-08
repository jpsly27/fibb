# API de la démo FIBB : image Docker pour Render (ou Koyeb…). Construite depuis la RACINE du dépôt, pour copier data/ :
#   docker build -f backend/Dockerfile -t fibb-api .
FROM maven:3.9-eclipse-temurin-17 AS construction
WORKDIR /src
COPY backend/pom.xml .
COPY backend/domain/pom.xml domain/
COPY backend/adapters/pom.xml adapters/
RUN mvn -q -B dependency:go-offline -pl adapters -am || true
COPY backend/domain/src domain/src
COPY backend/adapters/src adapters/src
RUN mvn -q -B -pl adapters -am package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 fibb
COPY --from=construction /src/adapters/target/adapters-*.jar app.jar
# Données importées au premier démarrage (base vide) et images servies sous /media
COPY data/competitions.json data/content.json data/
COPY data/web data/web
USER fibb
ENV DOSSIER_DONNEES=/app/data \
    DOSSIER_MEDIAS=/app/data/web \
    COOKIE_SECURE=true
# Offres gratuites : 512 Mo et peu de processeur. Compilation JIT simplifiée = démarrage plus rapide.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
