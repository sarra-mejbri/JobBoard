# Atelier Docker : image du microservice Candidat
# Java 17, comme le projet (spring-boot 3.2.5, <java.version>17</java.version>)
FROM eclipse-temurin:17

# Port d'execution de l'application dans le conteneur (server.port=8081)
EXPOSE 8081

# Profil "docker" : sans Eureka, RabbitMQ ni Keycloak (voir application-docker.properties)
ENV SPRING_PROFILES_ACTIVE=docker

# Jar genere par "mvn clean install" dans target/
ADD target/candidat-0.0.1-SNAPSHOT.jar candidat.jar

ENTRYPOINT ["java", "-jar", "candidat.jar"]