FROM mcr.microsoft.com/playwright/java:v1.50.0-jammy

WORKDIR /app

COPY pom.xml ./
COPY src ./src

RUN apt-get update && apt-get install -y maven \
    && mvn -B -q -DskipTests test-compile

CMD ["mvn", "-B", "test", "-Dtest=TodoApiDockerTest"]
