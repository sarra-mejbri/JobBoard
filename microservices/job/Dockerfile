# Atelier docker-compose : image du microservice Job
FROM eclipse-temurin:17
EXPOSE 8082
ADD target/job-0.0.1-SNAPSHOT.jar job.jar
ENTRYPOINT ["java", "-jar", "job.jar"]