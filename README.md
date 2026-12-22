# FERRO V2

FERRO est une application web de suivi sportif installable sur téléphone (PWA). Cette branche contient la nouvelle version de travail ; la V1 n'est pas modifiée.

## Fonctionnalités

- **Musculation** : séances, historique, records, supersets, programmes, courbes et estimation du 1RM.
- **Programmes personnalisés** : objectifs, niveau, fréquence et matériel disponible.
- **Coach kangourou** : mascotte unique, interventions discrètes pendant les séances.
- **Souplesse** : objectifs (grand écart facial ou antéro-postérieur, toucher les orteils, squat profond, épaules/dos/posture et kicks), programme sans aucun matériel (au sol ou debout uniquement, même dehors), adapté à l'âge, au niveau, aux zones sensibles et au choix entre routine et variété.
- **Autres activités** : course, vélo, natation et CrossFit.
- **Suivi** : poids, mensurations, records, historique, chrono de repos (avec bip 5 s avant la fin, même écran verrouillé) et Tabata.
- **Données** : sauvegarde/restauration JSON et export CSV.
- **PWA** : installation sur Android/iOS et cache hors ligne après le premier chargement.

## Données et confidentialité

Sur la version publiée comme site GitHub Pages/PWA, les données d'entraînement sont enregistrées localement dans le navigateur de l'appareil. Il n'y a pas de compte utilisateur ni de synchronisation distante dans ce mode. Une sauvegarde JSON régulière est recommandée, notamment avant une mise à jour ou un changement de téléphone.

La police Inter est chargée depuis Google Fonts ; le fournisseur peut donc recevoir les informations techniques habituelles d'une requête web, notamment l'adresse IP. La politique détaillée est disponible dans [confidentialite.html](./confidentialite.html).

## Installation sur GitHub Pages

1. Dans les paramètres du dépôt, ouvrir **Pages**.
2. Choisir **Deploy from a branch**.
3. Sélectionner la branche `main` et le dossier `/(root)`.
4. Enregistrer, puis ouvrir l'URL GitHub Pages sur le téléphone.
5. Dans Chrome Android, utiliser **Installer l'application** ou **Ajouter à l'écran d'accueil**.

Après une mise à jour, le service worker utilise une nouvelle valeur `CACHE` dans `sw.js` pour renouveler les fichiers mis en cache. Fermer puis rouvrir l'application si l'ancienne version reste affichée.

## Fichiers principaux

| Fichier / dossier | Rôle |
| --- | --- |
| `index.html` | Application et logique principale |
| `sw.js` | Service worker et cache hors ligne |
| `manifest.webmanifest` | Installation PWA |
| `icons/` | Icônes de l'application |
| `assets/` | Mascotte kangourou FERRO |
| `exos/` | Illustrations des exercices |
| `confidentialite.html` | Politique de confidentialité |

## Crédits des illustrations

- `exos/ek-*.jpg` : illustrations [Everkinetic](https://github.com/everkinetic/data), licence [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), modifiées (positions assemblées côte à côte, conversion en JPEG, chaise effacée sur le levé de jambe latéral). Ces fichiers restent sous CC BY-SA 4.0.
- `exos/rd-*.jpg` et `exos/rd1-*.jpg` : [Exercise data by RepDB (repdb.co)](https://repdb.co), licence RepDB Free Tier : usage dans l'application uniquement, redistribution comme base d'images interdite, pas de retouche par IA générative.
- Autres photos `exos/*.jpg` : issues de free-exercise-db. **Droits non confirmés pour un usage commercial ou public** (le dépôt source le signale) : à remplacer ou à vérifier avant toute publication sur le Play Store.
