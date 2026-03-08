# ==============================================================================
# MULTI-STAGE BUILD - Java + Maven + Spring Boot
# Démontre comment créer une image de production légère et sécurisée
# en séparant l'environnement de build de l'environnement d'exécution
# ==============================================================================

# ------------------------------------------------------------------------------
# STAGE 1: BUILD - Compilation Maven et dépendances
# ------------------------------------------------------------------------------
FROM eclipse-temurin:17-jdk AS builder

LABEL stage=builder

WORKDIR /build

# Copier les fichiers de dépendances en premier (cache Docker/Podman)
COPY pom.xml ./



# Copier le code source
COPY src/ ./src/

# Compiler et packager l'application (skip tests pour build rapide)
RUN mvn clean package -DskipTests -B

# Vérifier le JAR créé
RUN ls -la /build/target/

# ------------------------------------------------------------------------------
# STAGE 2: RUNTIME - Image finale légère
# ------------------------------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine

# Labels OCI complets
LABEL org.opencontainers.image.title="Submarine Monitoring Dashboard" \
      org.opencontainers.image.description="Dashboard Spring Boot de monitoring sous-marin — multi-stage build" \
      org.opencontainers.image.vendor="Seanergy" \
      org.opencontainers.image.authors="Formation Padman <formation@seanergy.fr>" \
      maintainer="Seanergy DevSec Team"

# Configurer le miroir APK interne et installer wget pour le healthcheck
RUN apk upgrade && \
    apk add --no-cache wget && \
    rm -rf /var/cache/apk/*

# Créer un utilisateur non-root dédié
RUN addgroup -S javaapp && \
    adduser -S -G javaapp -h /app javaapp && \
    mkdir -p /app && \
    chown -R javaapp:javaapp /app

WORKDIR /app

# Copier UNIQUEMENT le JAR depuis le stage builder
# ✅ Pas de Maven
# ✅ Pas de code source
# ✅ Pas de fichiers de build
# ✅ Seulement le JAR exécutable
COPY --from=builder --chown=javaapp:javaapp /build/target/app.jar ./app.jar

USER javaapp

ENV JAVA_OPTS="-Xms128m -Xmx256m -XX:+UseContainerSupport" \
    PORT=8080

EXPOSE 8080

# Healthcheck via /actuator/health (Spring Boot Actuator)
HEALTHCHECK --interval=30s --timeout=3s --start-period=15s --retries=3 \
    CMD wget --quiet --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Exec form pour signal handling propre (SIGTERM → graceful shutdown)
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
