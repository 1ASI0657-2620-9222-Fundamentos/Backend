FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
COPY demo/DemoToken.java ./demo/DemoToken.java
RUN mvn -B package && mkdir -p demo-classes && javac -d demo-classes demo/DemoToken.java

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S -G app app
COPY --from=build /build/target/eventos.jar /app/eventos.jar
COPY --from=build /build/demo-classes /app/demo
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/eventos.jar"]
