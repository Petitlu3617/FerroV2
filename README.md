# FERRO V2

FERRO est une application web de suivi sportif installable sur téléphone (PWA). Cette branche contient la nouvelle version de travail ; la V1 n'est pas modifiée.

## Fonctionnalités

- **Musculation** : séances, historique, records, supersets, programmes, courbes et estimation du 1RM.
- **Programmes personnalisés** : objectifs, niveau, fréquence et matériel disponible.
- **Coach kangourou** : mascotte originale dont la silhouette évolue selon les données corporelles disponibles ; interventions pendant les séances et repères de progression.
- **Souplesse** : objectifs (grand écart facial ou antéro-postérieur, toucher les orteils, squat profond, épaules/dos/posture et kicks), programme adapté à l'âge, au niveau, aux zones sensibles, à l'espace disponible et au choix entre routine et variété.
- **Autres activités** : course, vélo, natation et CrossFit.
- **Suivi** : poids, mensurations, records, historique, chrono de repos et Tabata.
- **Données** : sauvegarde/restauration JSON et export CSV.
- **PWA** : installation sur Android/iOS et cache hors ligne après le premier chargement.

## Données et confidentialité

Sur la version publiée comme site GitHub Pages/PWA, les données d'entraînement sont enregistrées localement dans le navigateur de l'appareil. Il n'y a pas de compte utilisateur ni de synchronisation distante dans ce mode. Une sauvegarde JSON régulière est recommandée, notamment avant une mise à jour ou un changement de téléphone.

La police Inter est chargée depuis Google Fonts ; le fournisseur peut donc recevoir les informations techniques habituelles d'une requête web, notamment l'adresse IP. La politique détaillée est disponible dans [confidentialite.html](./confidentialite.html).

## Installation sur GitHub Pages

1. Dans les paramètres du dépôt, ouvrir **Pages**.
2. Choisir **Deploy from a branch**.
3. Sélectionner la branche `ferro-v2` et le dossier `/(root)`.
4. Enregistrer, puis ouvrir l'URL GitHub Pages sur le téléphone.
5. Dans Chrome Android, utiliser **Installer l'application** ou **Ajouter à l'écran d'accueil**.

Après une mise à jour, le service worker utilise une nouvelle valeur `CACHE` dans `sw.js` pour renouveler les fichiers mis en cache. Fermer puis rouvrir l'application si l'ancienne version reste affichée.

## Vérifications automatiques

Avec Node.js 22 ou plus récent :

```sh
node check-ferro.mjs
```

Le contrôle vérifie la syntaxe des scripts, les ressources locales, ainsi que plusieurs garde-fous importants liés aux sauvegardes, au coach, à la souplesse et au mode hors ligne. Ces contrôles statiques ne remplacent pas les essais manuels sur Android.

## Fichiers principaux

| Fichier / dossier | Rôle |
| --- | --- |
| `index.html` | Application et logique principale |
| `sw.js` | Service worker et cache hors ligne |
| `manifest.webmanifest` | Installation PWA |
| `icons/` | Icônes de l'application |
| `assets/` | Silhouettes du kangourou FERRO |
| `exos/` | Illustrations des exercices |
| `confidentialite.html` | Politique de confidentialité |
| `check-ferro.mjs` | Contrôles automatiques |

