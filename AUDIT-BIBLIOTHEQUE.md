# FERRO V2 — audit de la bibliothèque d'exercices

Audit automatique du dépôt `main` — 21 décembre 2026.

## Résultats vérifiés
- 168 fiches d'exercices présentes dans `EXO_INFO`.
- 168 fiches disposent d'un nom de fichier d'illustration.
- 168/168 chemins d'illustration référencés existent dans le dépôt.
- 168/168 fiches possèdent les six champs attendus : nom, image, consignes FR, erreur fréquente FR, consignes EN, erreur fréquente EN.
- La bibliothèque complète est accessible depuis l'écran d'accueil et depuis « Parcourir tous les exercices » lors de l'ajout d'un exercice.
- Recherche textuelle et filtre par groupe musculaire disponibles ; le compteur indique le nombre de résultats affichés sur le total.
- Chaque fiche affiche l'illustration, les muscles principaux/secondaires, les étapes d'exécution et l'erreur fréquente.

## Anomalies de fichiers
Aucun chemin d'illustration manquant.

## Limites de cet audit
La vérification confirme la présence des fichiers et des champs dans le dépôt, pas la qualité visuelle de chaque image ni la correspondance biomécanique de chaque illustration. Ces deux points nécessitent une inspection visuelle et un contrôle humain exercice par exercice. Les essais de navigation et de rendu sur Android réel restent également à faire.

## Contrôle musculaire
Les groupes musculaires sont calculés depuis le catalogue de l'application : muscle principal pondéré à 1, muscles secondaires à 0,5. Les affectations doivent être validées exercice par exercice ; l'existence d'une fiche ne garantit pas à elle seule une affectation anatomique parfaite.

## Déploiement
Le workflow GitHub Pages observé pour la version auditée a terminé ses étapes build et deploy avec succès.
