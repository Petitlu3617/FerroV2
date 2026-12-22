# FERRO V2 — audit de la bibliothèque d'exercices

Audit du dépôt `main` — 22 décembre 2026.

## Résultats vérifiés automatiquement

- 168 fiches d'exercices présentes dans `EXO_INFO`.
- 168 entrées musculaires présentes dans `CATALOG`.
- Les 168 noms sont uniques et correspondent exactement entre les deux catalogues.
- Les 168 fiches possèdent les six champs attendus : nom, image, consignes FR, erreur fréquente FR, consignes EN, erreur fréquente EN.
- Les 168 chemins d'illustration référencés existent réellement dans le dossier `exos/`.
- 14 groupes musculaires principaux sont représentés.
- La bibliothèque propose recherche textuelle, filtre par groupe musculaire, compteur de résultats et accès aux fiches détaillées.
- Les fiches affichent l'illustration, les muscles principaux/secondaires, les étapes d'exécution et l'erreur fréquente.

## Contrôle PWA et déploiement

- Le service worker utilise le cache `ferro-v2-cache-v104`.
- Le service worker prévoit de mettre en cache les illustrations référencées afin de les rendre disponibles hors connexion après l'installation.
- Le manifeste PWA est un JSON valide.
- Le workflow GitHub Pages du commit `f81263cb0a42dc14326106145797017c0812dda4` a terminé avec succès : build et déploiement réussis.
- Un contrôle automatisé est ajouté au workflow : un déploiement échouera si une fiche n'a pas six champs, si un nom est dupliqué, si les deux catalogues divergent, si une image référencée manque ou si le manifeste PWA est invalide.

## Limites à ne pas confondre avec une validation visuelle

La vérification des fichiers confirme leur présence et leur chemin, pas la qualité visuelle de chaque illustration ni la correspondance biomécanique parfaite de chaque dessin. Les affectations musculaires sont structurées en muscle principal et muscles secondaires, mais elles nécessitent encore une validation humaine exercice par exercice pour garantir toute la précision anatomique.

Les essais de navigation, de rendu, de son du minuteur écran verrouillé et de fonctionnement hors connexion sur Android réel ne sont pas déclarés comme effectués. Ils restent listés dans `TESTS-ANDROID.md`.

## Conclusion

La bibliothèque est complète au niveau du catalogue, des champs de fiche et de l'existence des fichiers d'illustration. Les contrôles automatisés protègent désormais ces éléments contre les régressions lors des prochains déploiements. Le workflow a été relancé après l'enregistrement de ce rapport afin de publier également cette mise à jour documentaire. Les contrôles visuels et biomécaniques approfondis restent distincts et ne sont pas présentés comme déjà validés.
