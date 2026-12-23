FROM eclipse-temurin:25-jdk AS builder

WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN chmod +x mvnw

COPY src/ src/

RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN groupadd --system buddy && \
    useradd --system --gid buddy buddy

COPY --from=builder /app/target/buddy-backend-0.0.1-SNAPSHOT.jar app.jar

USER buddy

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
