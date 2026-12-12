# Atelier 7 : Chaîne CI/CD complète avec Kubernetes

Dépôt : https://github.com/hafidzineb/gestion-etudiants
Image : `ghcr.io/hafidzineb/gestion-etudiants`

## Fichiers livrés

- `k8s/00-namespace.yaml`, `k8s/10-db.yaml` (Service + StatefulSet PostgreSQL), `k8s/20-web.yaml` (ConfigMap + Deployment + Service)
- `.github/workflows/ci.yml` : jobs `unit` → `acceptance` → `image` → `deploy-k8s`
- `src/test/resources/features/smoke.feature` et les deux étapes ajoutées dans `UiSteps.java`

Adaptations :
- `application.properties` : `management.endpoint.health.group.readiness.include=readinessState,db`, pour que la readinessProbe vérifie aussi la base (comportement décrit en partie 4, étape 6).
- Job `deploy-k8s` : un secret `ghcr` (créé avec `GITHUB_TOKEN`, permission `packages: read`) permet au cluster éphémère de télécharger l'image même si le paquet GHCR est encore privé lors du premier run.

## Partie 1 : découverte de Kubernetes

**Qu'est-il arrivé au Pod supprimé ? Qui l'a recréé ?**
Le Pod a été supprimé, puis un nouveau Pod (nouveau nom) a été créé aussitôt. C'est le contrôleur du Deployment, via son ReplicaSet, qui l'a recréé : il constate qu'il n'y a plus que 1 Pod sur les 2 demandés et rétablit l'état souhaité.

**« Je lance un conteneur » (Docker) ou « je déclare l'état souhaité » (Kubernetes) ?**
Avec Docker, on exécute une action ponctuelle (impératif) : si le conteneur s'arrête, personne ne le relance (à part une politique `restart` locale). Avec Kubernetes, on décrit l'état voulu (déclaratif : 2 réplicas de telle image, telles ressources) ; des contrôleurs comparent en permanence l'état réel à l'état souhaité et corrigent les écarts (Pod supprimé, nœud perdu, mise à l'échelle, mise à jour).

## Partie 2 : registre GHCR

**Pourquoi déployer l'étiquette `sha-<commit>` plutôt que `latest` ?**
`latest` est une étiquette mobile : elle change à chaque publication, on ne sait pas quel code tourne, deux Pods peuvent exécuter des versions différentes, et un retour arrière vers « latest » ne veut rien dire. `sha-<commit>` est immuable et relie exactement l'image au commit testé : déploiement reproductible, traçable et réversible.

**Pourquoi l'image n'est-elle pas publiée lors d'une pull request ?**
Une PR contient du code pas encore relu ni fusionné ; publier une image dans le registre officiel exposerait du code non validé (et, pour une PR venant d'un fork, donnerait des droits d'écriture à du code externe). Seul le code fusionné sur `main` ou marqué d'un tag de version est livré.

## Partie 3 : manifestes

**1. Pourquoi PostgreSQL est-il un StatefulSet et l'application un Deployment ?**
PostgreSQL a un état : il a besoin d'une identité stable (`db-0`) et de son propre volume, qui le suit même s'il est recréé (`volumeClaimTemplates`). L'API est sans état : ses Pods sont interchangeables, on peut en ajouter, en supprimer ou les remplacer librement, ce que fait un Deployment.

**2. readinessProbe ou livenessProbe ? Et si la livenessProbe interrogeait la base ?**
La readinessProbe dit si le Pod peut recevoir du trafic : en cas d'échec, il est retiré du Service, sans redémarrage. La livenessProbe dit si le conteneur est bloqué : en cas d'échec, Kubernetes le redémarre. Si la livenessProbe dépendait de la base, une panne de PostgreSQL ferait redémarrer en boucle tous les Pods web (CrashLoopBackOff) alors qu'ils fonctionnent : cela n'arrange rien et aggrave la panne.

**3. Pourquoi le mot de passe n'est-il pas dans `20-web.yaml` ?**
Ce fichier est versionné dans Git : le mot de passe serait visible par toute personne ayant accès au dépôt et resterait dans l'historique. Il est stocké dans un Secret créé directement dans le cluster (`kubectl create secret`) et référencé par `secretKeyRef`. On peut ainsi changer le mot de passe sans toucher au code, avec un mot de passe différent par environnement.

## Partie 4 : exploitation

**1. Pourquoi une mise à jour avec une image inexistante n'a-t-elle pas interrompu le service ?**
Avec `maxUnavailable: 0` et `maxSurge: 1`, Kubernetes crée d'abord un nouveau Pod et ne retire un ancien que lorsque le nouveau est prêt. Le nouveau Pod reste en `ImagePullBackOff` et n'est jamais prêt : les anciens Pods continuent de servir les requêtes et le déploiement reste bloqué au lieu de casser le service.

**2. Quelle commande permet de revenir à la version précédente ? Où est l'historique ?**
`kubectl -n etudiants rollout undo deployment/web`. L'historique (`rollout history`) est conservé dans le cluster : chaque révision correspond à un ReplicaSet (gardé selon `revisionHistoryLimit`, 10 par défaut), avec son numéro de révision en annotation.

**3. `kubectl delete statefulset db` ? Et `kubectl delete pvc donnees-db-0` ?**
Supprimer le StatefulSet supprime le Pod mais pas le PersistentVolumeClaim : les données sont conservées et retrouvées si on réapplique `10-db.yaml`. Supprimer le PVC `donnees-db-0` supprime le stockage (avec la politique `Delete` de Minikube) : les données sont définitivement perdues.

## Partie 5 : pipeline

**Pourquoi le pipeline utilise-t-il `sha-<commit>` et pas `latest` ?**
Pour déployer exactement l'image construite et testée par ce run. `latest` pourrait désigner une autre image (publication concurrente, cache), n'existe pas pour un tag de version, et ne permet pas de savoir ce qui a été vérifié.

**Ce pipeline réalise-t-il du « déploiement continu » ?**
Pas au sens strict. Il fait de l'intégration continue (tests à chaque push) et de la livraison continue (chaque version validée est publiée dans GHCR, prête à être déployée). Le déploiement se fait dans un cluster Minikube éphémère, détruit à la fin du job, pour vérifier que l'image se déploie et fonctionne. Aucun environnement de production n'est mis à jour automatiquement ; le déploiement continu exigerait que chaque commit validé sur `main` soit déployé automatiquement sur l'environnement réel.

**Test d'acceptation ou smoke test ?**
Le test d'acceptation (Atelier 6) vérifie en détail les règles métier (doublon, nom vide, email invalide…) contre une application de test lancée avec H2, sur un état de base contrôlé. Le smoke test est court et superficiel : il vérifie que l'application réellement déployée (Kubernetes, PostgreSQL, réseau) répond et que le parcours principal fonctionne, sans dépendre de l'état des données.
