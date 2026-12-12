# Gestion des étudiants

![CI](https://github.com/hafidzineb/gestion-etudiants/actions/workflows/ci.yml/badge.svg)

API REST Spring Boot (Java 21) avec PostgreSQL, conteneurisée avec Docker et testée automatiquement.

## Lancer l'application (Docker Compose)

```bash
docker compose up --build -d
```

Puis ouvrir http://localhost:8080 (interface) ou http://localhost:8080/api/etudiants (API).

## Lancer les tests

```bash
./mvnw test                                        # tous les tests (JUnit + Cucumber)
./mvnw test -Dtest='!RunCucumberTest'              # JUnit seulement
./mvnw test -Dcucumber.filter.tags="@api"          # scénarios de l'API
./mvnw test -Dheadless=false -Dcucumber.filter.tags="@ui"   # interface, navigateur visible
```

Rapport Cucumber : `target/cucumber-report/cucumber.html`.

| Niveau | Outil | Fichiers |
|---|---|---|
| Intégration | JUnit 5 + `@DataJpaTest` (H2) | `src/test/java/.../repository/EtudiantRepositoryTest.java` |
| Acceptation API | Cucumber + client HTTP | `src/test/resources/features/etudiants_api.feature`, `ApiSteps.java` |
| Interface | Cucumber + Selenium (Chrome headless) | `src/test/resources/features/interface_web.feature`, `UiSteps.java`, `HomePage.java` |
