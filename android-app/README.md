# Ferro pour Android
Le code de Ferro reste dans `index.html`, à la racine : `preparer.mjs` le copie ici et ajoute `natif.js`, le pont avec le téléphone.

- `ReposService.java` : minuteur de repos natif (sonne téléphone verrouillé, baisse la musique puis la remonte)
- `FerroPlugin.java` : écran allumé, voix, enregistrement de fichiers, partage

L'APK de test (`com.jappstudio.ferro.test`) est fabriqué par GitHub Actions. `debug.keystore` est une clé de test publique : ne jamais l'utiliser pour le Play Store.
