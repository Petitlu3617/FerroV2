# FERRO V2 — vérifications Android

Cette liste distingue les contrôles du code et les essais qui nécessitent un vrai navigateur mobile. Cocher uniquement après avoir effectué l'essai sur l'appareil.

## Profil et programme de musculation
- [ ] Créer un profil avec les champs obligatoires et vérifier les messages de validation.
- [ ] Sélectionner uniquement la salle, uniquement les haltères, uniquement les élastiques, uniquement la barre de traction, puis plusieurs équipements.
- [ ] Vérifier qu'un équipement décoché ne génère plus ses exercices.
- [ ] Choisir « Séances répétitives » et vérifier que les exercices peuvent revenir d'une séance à l'autre.
- [ ] Choisir « Séances variées » et vérifier que le générateur privilégie les exercices non encore utilisés dans le programme.
- [ ] Régénérer une proposition puis recharger la page : le profil et les préférences doivent rester enregistrés.
- [ ] Utiliser le programme, ouvrir une séance, modifier une série, enregistrer puis vérifier l'historique.

## Coach kangourou et séance
- [ ] Vérifier que le coach reste discret lorsque la séance n'est pas commencée.
- [ ] Cocher une série : le conseil de progression doit apparaître sans bloquer les commandes.
- [ ] Saisir un ressenti élevé (RPE 9 ou 10) : le conseil de récupération doit apparaître.
- [ ] Vérifier le coach avec la mascotte activée puis désactivée.
- [ ] Terminer la séance et vérifier que les séries, notes et durée sont conservées.

## Sauvegardes et restauration
- [ ] Exporter une sauvegarde contenant séances, mesures et activités.
- [ ] Importer cette sauvegarde dans un profil de test.
- [ ] Réimporter le même fichier : les séances et activités déjà présentes ne doivent pas être écrasées.
- [ ] Essayer un fichier JSON invalide et vérifier le message d'erreur.
- [ ] Vérifier qu'une sauvegarde volumineuse est refusée proprement.

## Chrono de repos
- [ ] Lancer un repos de 30 s : un petit bip double sonne 5 s avant la fin, puis la sonnerie de fin.
- [ ] Décocher « Petit bip 5 s avant la fin » : seul le son de fin reste.
- [ ] Lancer un repos, verrouiller le téléphone : le bip et la sonnerie doivent s'entendre écran éteint.
- [ ] Même essai avec de la musique (Spotify, YouTube…) : la musique ne doit pas s'arrêter.
- [ ] Mettre en pause puis reprendre un repos : aucun son ne doit sonner pendant la pause.

## Souplesse
- [ ] Aucun exercice ne demande de matériel (mur, serviette, chaise, coussin…).
- [ ] Choisir « Debout uniquement » : aucun exercice assis ou allongé, même à l'échauffement et au retour au calme.
- [ ] Créer un programme avec une zone sensible sélectionnée.
- [ ] Vérifier que les exercices ciblant cette zone sont exclus, y compris si la liste principale est vide.
- [ ] Vérifier que les adaptations selon l'âge et le niveau sont cohérentes.
- [ ] Lancer une séance, utiliser le minuteur, passer un exercice, terminer puis vérifier que la séance est comptabilisée.
- [ ] Enregistrer un test de souplesse et vérifier son affichage après rechargement.

## Contrôle général Android
- [ ] Ouvrir FERRO V2 dans Chrome Android et vérifier l'affichage portrait.
- [ ] Tester les boutons, formulaires, claviers numériques, menus et fenêtres modales.
- [ ] Mettre l'application en arrière-plan pendant une séance puis revenir : vérifier l'état et le minuteur.
- [ ] Recharger la page puis vérifier la persistance des données.
- [ ] Tester le téléchargement et la réimportation d'une sauvegarde.
- [ ] Vérifier l'absence de débordement horizontal et de boutons masqués.

**Statut actuel :** corrections du code publiées ; cette liste n'est pas une preuve de tests exécutés. Les essais Android restent à effectuer sur un appareil réel.

## Installation de la PWA sur Android
1. Ouvrir https://petitlu3617.github.io/FerroV2/ dans Chrome.
2. Attendre la fin du chargement initial pour mettre en cache les ressources et illustrations.
3. Dans le menu ⋮ de Chrome, choisir « Installer l'application » ou « Ajouter à l'écran d'accueil » selon la version de Chrome.
4. Confirmer puis lancer FERRO depuis l'icône créée.

## Test hors connexion
- [ ] Après une première ouverture complète, fermer Chrome puis lancer FERRO depuis son icône.
- [ ] Activer le mode avion et vérifier que l'accueil et les fonctions principales s'ouvrent.
- [ ] Vérifier que les illustrations d'exercices consultées sont disponibles hors connexion.
- [ ] Désactiver le mode avion et vérifier que l'application revient en ligne sans perdre les données.

La publication GitHub Pages et les contrôles de fichiers ne remplacent pas ces essais sur un vrai téléphone.
