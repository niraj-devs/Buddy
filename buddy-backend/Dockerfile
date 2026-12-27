FROM maven:3.9.16-eclipse-temurin-25 AS builder

WORKDIR /app

COPY pom.xml ./
COPY .mvn/settings.xml .mvn/settings.xml
COPY src/ src/

RUN mvn -s .mvn/settings.xml -B -DskipTests package

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN groupadd --system buddy && \
    useradd --system --gid buddy buddy

COPY --from=builder /app/target/buddy-backend-0.0.1-SNAPSHOT.jar app.jar

USER buddy

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
