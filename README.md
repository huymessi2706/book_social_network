# bookteria
The bookteria project, a book social network

# Install Kafka
`docker-compose up -d`
## Testing

Each service has JUnit 5 + Mockito unit tests (service layer) and MockMvc tests (controllers, exception handling).
No database, Kafka or network is needed to run them.

```bash
cd identity-service && ./mvnw test jacoco:report   # same for post-service, profile-service, notification-service
# report: target/site/jacoco/index.html
```

| Service | Line coverage (JaCoCo) |
|---|---|
| identity-service | 92% |
| post-service | 80% |
| profile-service | 77% |
| notification-service | 74% |

DTOs, entities, mappers and Spring configuration are excluded from the report.

## Configuration

Secrets are not committed. `notification-service` reads the Brevo key from the `BREVO_API_KEY` environment variable.
