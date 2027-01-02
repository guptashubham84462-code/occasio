FROM eclipse-temurin:21-jdk AS build
# Without unzip, mvnw downloads a tarball that cannot match the pinned ZIP hash.
RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates unzip \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system occasio && useradd --system --gid occasio --no-create-home occasio
COPY --from=build --chown=occasio:occasio /app/target/occasio-backend-0.1.0-SNAPSHOT.jar app.jar
USER occasio
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT ["java","-XX:+UseSerialGC","-XX:MaxRAMPercentage=45","-XX:TieredStopAtLevel=1","-jar","app.jar"]
CMD ["--spring.profiles.active=prod"]
