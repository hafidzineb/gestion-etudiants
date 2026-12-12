# language: fr
@ui
Fonctionnalité: Gestion des étudiants depuis l'interface web

  Contexte:
    Soit aucun étudiant n'est enregistré

  Scénario: Ajouter un étudiant depuis l'interface
    Soit je suis sur la page d'accueil
    Quand j'ajoute depuis l'interface l'étudiant "Sara Alaoui" avec l'email "sara@univ.ma"
    Alors l'étudiant "Sara Alaoui" apparaît dans la liste affichée

  Scénario: Afficher une erreur pour un email déjà utilisé
    Soit l'étudiant "Sara Alaoui" avec l'email "sara@univ.ma" existe
    Et je suis sur la page d'accueil
    Quand j'ajoute depuis l'interface l'étudiant "Autre Nom" avec l'email "sara@univ.ma"
    Alors le message affiché est "Cet email est déjà utilisé"

  Scénario: Afficher une erreur pour un nom vide
    Soit je suis sur la page d'accueil
    Quand j'ajoute depuis l'interface l'étudiant "" avec l'email "anonyme@univ.ma"
    Alors le message affiché est "Le nom est obligatoire"

  # Exercice 4.5.3 : un étudiant ajouté reste affiché après rechargement de la page
  Scénario: Un étudiant ajouté reste affiché après rechargement
    Soit je suis sur la page d'accueil
    Quand j'ajoute depuis l'interface l'étudiant "Sara Alaoui" avec l'email "sara@univ.ma"
    Et je recharge la page
    Alors l'étudiant "Sara Alaoui" apparaît dans la liste affichée
