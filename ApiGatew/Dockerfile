# Atelier docker-compose : image de l'API Gateway
FROM eclipse-temurin:17
EXPOSE 9000
ADD target/ApiGatew-0.0.1-SNAPSHOT.jar gateway.jar
ENTRYPOINT ["java", "-jar", "gateway.jar"]