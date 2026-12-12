# Atelier 6 : Tests automatisés avec Cucumber, Selenium et GitHub Actions

Dépôt : https://github.com/hafidzineb/gestion-etudiants

## Adaptations par rapport à l'énoncé

- Le projet a été généré en Spring Boot 4.2 ; il a été ramené en **Spring Boot 3.5.7**, version pour laquelle l'énoncé est écrit (JUnit 5.14.1, Cucumber 7.33, `@DataJpaTest`).
- Les scénarios supposent des règles de validation et des messages d'erreur. Ils ont été ajoutés :
  `@NotBlank` / `@Email` dans `Etudiant`, `@Valid` dans le contrôleur, et `ApiExceptionHandler`
  (400 avec le message de validation, 409 « Cet email est déjà utilisé »).

## Partie 2 : tests d'intégration JUnit 5

**À faire.** Test `unEtudiantSupprimeNApparaitPlusDansFindAll()` dans `EtudiantRepositoryTest`.

**Pourquoi H2 alors que l'application utilise PostgreSQL ? Quel risque ?**
H2 est une base en mémoire : elle démarre instantanément, sans installation ni conteneur, donc les tests sont rapides et s'exécutent partout, y compris dans GitHub Actions sans service externe. Le risque : H2 n'est pas PostgreSQL (types, fonctions SQL, comportement des contraintes et des séquences). Un test peut passer sur H2 et échouer en production. Testcontainers ou un service `postgres:` dans le pipeline réduisent ce risque.

**Que ne teste pas `EtudiantRepositoryTest` ?**
Il ne teste que la couche d'accès aux données : ni le contrôleur REST, ni les codes HTTP, ni la validation `@Valid`, ni l'interface. Exemples de défauts qu'il laisse passer :
1. l'API accepte un étudiant sans nom (si `@Valid` ou `@NotBlank` est retiré) ;
2. un email en double renvoie 500 au lieu de 409 (gestionnaire d'erreurs absent), ou une mauvaise URL dans `@RequestMapping`.

## Partie 3 : Cucumber

**Exercice 1 (casser pour voir).** En changeant le message de `ApiExceptionHandler`, le scénario « Refuser un email déjà utilisé » échoue à l'étape `le message d'erreur est "Cet email est déjà utilisé"` ; le rapport affiche la réponse reçue. On remet le bon message et le scénario repasse.

**Exercice 2.** Scénario « Supprimer un étudiant » et étape `je supprime l'étudiant d'email {string}` (voir `etudiants_api.feature` et `ApiSteps`).

**Exercice 3 (style déclaratif).** Les scénarios qui vérifient « la réponse a le code 409 / 400 » sont incompréhensibles pour un responsable pédagogique : un code HTTP est un détail technique. Réécriture métier :

```gherkin
Scénario: Un même email ne peut pas servir à deux étudiants
  Soit l'étudiante "Sara Alaoui" est inscrite avec l'email "sara@univ.ma"
  Quand on inscrit "Autre Nom" avec l'email "sara@univ.ma"
  Alors l'inscription est refusée car "Cet email est déjà utilisé"
```

## Partie 4 : Selenium

**Exercice 1.** En renommant `id="ajouter"`, tous les scénarios d'interface échouent (`NoSuchElementException`) ; la capture jointe au rapport montre la page affichée au moment de l'échec, formulaire rempli mais non soumis. Coût de maintenance : ces tests dépendent de la structure HTML ; chaque changement d'identifiant ou de mise en page oblige à les corriger. On les réserve aux parcours essentiels.

**Exercice 2 (Page Object).** Classe `HomePage` (`ouvrir()`, `ajouter(nom, email)`, `noms()`, `message()`), utilisée par `UiSteps`. Les étapes ne contiennent plus de `By.id(...)` : elles se lisent comme le scénario, et un changement de page ne se corrige qu'à un seul endroit.

**Exercice 3.** Scénario « Un étudiant ajouté reste affiché après rechargement » et étape `je recharge la page`.

**Exercice 4.** `UiSteps` utilise un `RemoteWebDriver` si la propriété `selenium.remote` est fournie :

```bash
docker run -d -p 4444:4444 --shm-size=2g selenium/standalone-chrome
./mvnw test -Dtest=RunCucumberTest -Dcucumber.filter.tags="@ui" \
  -Dselenium.remote=http://localhost:4444 -Dapp.baseUrl=http://host.docker.internal:8080
```

(l'application doit alors tourner sur le port 8080, par exemple avec Docker Compose).

## Partie 5 : pipeline

**Pourquoi les tests d'interface sont-ils dans un job distinct, après les tests unitaires ?**
Ils sont lents et plus fragiles. Avec `needs: unit`, ils ne démarrent que si les tests rapides réussissent : un échec simple est signalé en quelques secondes, sans attendre le navigateur. L'ordre de la pyramide des tests est inscrit dans le pipeline, et on voit tout de suite quel niveau a échoué.

**Effet d'une pull request non fusionnable tant que le pipeline est rouge ?**
La branche principale reste toujours dans un état qui fonctionne : personne ne récupère du code cassé. La correction devient la priorité de l'auteur, la qualité ne dépend plus de la vigilance de chacun, et l'équipe a confiance dans `develop` et `main`. En contrepartie, des tests lents ou instables bloquent tout le monde : il faut les garder rapides et fiables.

**Un test d'interface échoue une fois sur dix sans raison apparente : pistes ?**
- Lire la capture et le rapport du run en échec ; comparer avec un run réussi.
- Chercher une attente insuffisante : élément lu avant la fin d'un `fetch`, `Thread.sleep` au lieu d'un `WebDriverWait`, délai de 5 s trop court sur l'exécuteur CI.
- Vérifier l'isolation des données : un scénario qui dépend de ce qu'un autre a laissé en base, emails réutilisés.
- `StaleElementReferenceException` après un re-rendu de la liste.
- Différences d'environnement : version de Chrome et du pilote, taille de fenêtre, ressources de l'exécuteur.
- Rejouer le scénario en boucle pour reproduire, et mettre le test en quarantaine plutôt que de l'ignorer.

**Travail demandé dans le pipeline.**
1. Pull request `feature/tests-automatises` → `develop` : deux vérifications.
2. Casser/réparer : en retirant `@NotBlank` sur `nom`, le job `unit` passe (aucun test JUnit ne vérifie la validation) et le job `acceptance` échoue sur « Refuser un étudiant sans nom » (201 au lieu de 400) et « Afficher une erreur pour un nom vide ». Si c'était `unit` qui échouait, `acceptance` serait ignoré (skipped).
3. Artefact `rapport-cucumber` téléchargé depuis la page du run.
4. Badge d'état ajouté dans `README.md`.
5. Règle de protection sur `develop` et `main` exigeant les vérifications « Tests unitaires et d'intégration » et « Tests d'acceptation (API et interface) ».
