# Inquiry service

Inquiry service - service for handling inquiries in the Iprody platform, built with Spring Boot (java 21) , Keycloak, and PostgreSQL. 

## How to get Repository

```bash
git clone https://github.com/iPrody/iPrody-Devs-Gr0000000029-inquiry-service.git inquiry-service
cd inquiry-service
```

## How to Build a Docker Image
Make sure Docker is installed on your machine.

Run the following command to build the image:
```
docker build -t inquiry-service:<version> .
```
Example:

```
docker build -t inquiry-service:1.0.0 .
```
After building, the image will be available locally for Docker Compose or deployment.

## Running with Docker Compose
Copy the environment file if needed:

```
cp .env.ci .env
```
Start the services:
```
docker-compose --env-file .env up 
```
### The Inquiry Service will be available at:

Inquiry API: http://localhost:8081/

Keycloak Admin Console: http://localhost:8080

### Testing
Run Maven tests:
```
mvn verify
```
Run Checkstyle:
```
mvn checkstyle:check
```
