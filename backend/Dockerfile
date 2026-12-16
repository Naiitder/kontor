FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -q package -DskipTests


FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --system kontor && useradd --system --gid kontor kontor

COPY --from=build /workspace/target/kontor-core-*.jar app.jar

USER kontor
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]