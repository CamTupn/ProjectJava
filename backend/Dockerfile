FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src/main src/main
RUN ./mvnw -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system scentstation && useradd --system --gid scentstation scentstation && chown scentstation:scentstation /app
COPY --from=build --chown=scentstation:scentstation /src/target/scentstation-backend-0.0.1-SNAPSHOT.jar /app/app.jar
USER scentstation
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
