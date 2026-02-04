FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

# Copy maven wrapper and config
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

RUN chmod +x mvnw
RUN ./mvnw dependency:go-offline

# Copy source code
COPY src src

# Build and rename jar to app.jar
RUN ./mvnw clean package -DskipTests && \
    cp target/*.jar app.jar

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
