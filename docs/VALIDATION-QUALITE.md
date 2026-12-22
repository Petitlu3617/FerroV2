# FERRO V2 — plan de validation qualité

Date de contrôle : 22 décembre 2026

Ce document distingue les contrôles vérifiés dans le dépôt des tests qui nécessitent un appareil Android.

## Éléments vérifiés dans le dépôt

- La branche de publication est `main`.
- Le workflow GitHub Actions « Deploy FERRO V2 to GitHub Pages » a exécuté les étapes de validation de la bibliothèque et des ressources PWA, puis le déploiement Pages, avec succès le 22 décembre 2026. Le dernier run après l'ajout du présent audit (run `51088740086`) a également terminé avec succès pour les jobs `build` et `deploy`.
- Le code de l'application contient une bibliothèque d'exercices, des filtres, un suivi musculaire, un onboarding et un service worker.
- Contrôle statique effectué le 22 décembre : les 168 entrées de `EXO_INFO` pointent toutes vers un fichier présent dans `exos/` (168/168 chemins résolus). Cela confirme l'existence des fichiers référencés, pas encore leur correspondance visuelle exacte avec chaque mouvement.
- Le code contient encore des styles et libellés techniques `ferro-xp-*` / `ferro-progress-*`. Leur présence dans le CSS ne prouve pas qu'un système XP est visible ou actif. À vérifier dans le rendu réel avant suppression.
- Le texte d'accueil de l'onboarding mentionne encore l'ajout d'onglets par appui long sur le « F ». Vérifier que cette consigne correspond toujours à l'interface et au guide actuel.

## Contrôles fonctionnels à exécuter

### Bibliothèque
- Ouvrir la bibliothèque depuis la navigation.
- Parcourir tous les exercices, pas seulement les premiers résultats.
- Vérifier que chaque fiche s'ouvre et que son illustration correspond exactement au mouvement.
- Vérifier les filtres par groupe musculaire, recherche, matériel et catégorie.
- Contrôler les muscles principaux et secondaires, sans attribuer un muscle simplement stabilisateur comme moteur principal.
- Les 168 chemins d'illustration référencés ont été vérifiés automatiquement : aucun fichier référencé manquant. Reste à contrôler visuellement les variantes, les doublons et le rendu sur téléphone.

### Séances et suivi
- Créer, modifier, terminer et supprimer une séance de test.
- Vérifier les séries, répétitions, charges, unités, repos et calculs de volume.
- Vérifier que les données restent présentes après fermeture et réouverture.
- Vérifier que les données existantes ne sont pas écrasées par l'onboarding.

### Souplesse
- Audit statique du catalogue de souplesse : 49 mouvements déclarés dans `SP_EX`. Aucun des 38 chemins d'illustration renseignés ne pointe vers un fichier manquant. En revanche, 11 mouvements n'ont pas de référence d'illustration dans leurs données : ils sont donc affichés sans image dans le lecteur de séance. C'est un manque identifié à corriger, pas un problème de fichier cassé.
- La durée estimée est calculée à partir des durées des mouvements, des transitions, de l'échauffement et du retour au calme. Il faut néanmoins chronométrer une séance réelle pour confirmer que le temps annoncé correspond à l'expérience.
- Vérifier la durée réelle de chaque séance avec les temps de maintien, transitions et répétitions.
- Vérifier la clarté des consignes et la cohérence de la progression.
- Vérifier que les exercices ne nécessitent pas de matériel ou d'espace non annoncé.
- Vérifier que les options de variété/répétition sont bien respectées.

### Coach FERRO
- Vérifier le kangourou retenu pour V2 et l'absence de l'ancien personnage/disque.
- Vérifier que les interventions sont utiles, brèves, contextuelles et non intrusives.
- Vérifier que les messages ne se répètent pas excessivement.

### Minuteur et Android
- Tester le minuteur en premier plan, écran éteint, application en arrière-plan et téléphone verrouillé.
- Tester son, vibration et permissions sur un appareil réel.
- Le manifeste PWA déclare un affichage `standalone`, une portée `./` et des icônes 192/512 px. Le service worker référence l'accueil, le manifeste, les icônes, la mascotte et les illustrations des 168 fiches. Cela confirme la configuration dans le code, pas l'installation ni le fonctionnement hors connexion sur Android.
- Vérifier installation, mise à jour, icône, démarrage hors connexion et cache des nouvelles images.
- Vérifier qu'une mise à jour ne laisse pas une ancienne version en cache.

## Règles de clôture

- Ne pas déclarer une image vérifiée sans l'avoir affichée.
- Ne pas déclarer une alerte fiable écran verrouillé sans test sur appareil réel.
- Ne pas supprimer une portion de code XP sur la seule base de noms CSS : identifier d'abord ses usages et ses effets.
- Toute correction doit préserver les données locales et l'indépendance de FERRO V1.
