# syntax=docker/dockerfile:1
# ---- build ----
FROM maven:3.8-eclipse-temurin-8 AS build
WORKDIR /src
# Route the pom's aliyun repository through Maven Central (aliyun is very slow outside China)
RUN mkdir -p /root/.m2 && printf '%s\n' \
    '<settings><mirrors><mirror>' \
    '<id>central-mirror</id><mirrorOf>*</mirrorOf>' \
    '<url>https://repo.maven.apache.org/maven2</url>' \
    '</mirror></mirrors></settings>' > /root/.m2/settings.xml
COPY . .
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -ntp clean package -DskipTests

# ---- run ----
FROM eclipse-temurin:8-jre
# fontconfig + fonts are required by the captcha generator
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /src/eladmin-system/target/eladmin-system-*.jar app.jar
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
