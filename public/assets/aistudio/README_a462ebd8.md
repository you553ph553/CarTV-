# AABrowser + LiveIPTV

Fusion de [AABrowser 3.5](https://github.com/kododake/AABrowser) (application principale, GPL-3.0)
et de [LiveIPTV 5.7](https://github.com/you553ph553/LiveIPTV). Au lancement : choix Browser ou LiveIPTV.

## Mise en ligne sur GitHub
Créer un dépôt **privé** vide, puis envoyer tout le contenu de ce dossier (y compris `.github`,
fichier caché). Avec GitHub Desktop, ou :

    git init -b main && git add -A && git commit -m "Fusion AABrowser + LiveIPTV"
    git remote add origin https://github.com/VOTRE_COMPTE/VOTRE_DEPOT.git && git push -u origin main

N'utilisez pas le glisser-déposer du site web : il est limité à 100 fichiers.

## Obtenir l'APK
Onglet **Actions** > « Construire l'APK » > dernier passage > **Artifacts**.
En cas d'échec, copier les lignes commençant par `e:` pour les faire corriger.

## Google AI Studio
Mode Build > importer depuis GitHub > choisir le dépôt. AI Studio peut transformer le projet à
l'import ; l'APK de référence est celui de GitHub Actions.

## Voiture
- Android 15 minimum. L'application est déclarée comme « jeu » : Android Auto ne l'affiche
  qu'**à l'arrêt**.
- Installation hors Play Store : activer les sources inconnues dans les paramètres développeur d'Android Auto.

| Bouton | Menus | Lecteur IPTV |
|---|---|---|
| ⏭ / ⏮ | élément suivant / précédent | chaîne suivante / précédente |
| ⏯ | valider | pause / lecture |
| ⏯ deux fois | retour | retour |

L'écran d'accueil affiche le dernier bouton reçu : utile pour vérifier ce que votre voiture transmet.
Certaines voitures envoient les boutons à l'application musicale et non à celle-ci.

## Différences avec les originaux
- Identifiant `com.kododake.aabrowser.liveiptv` : s'installe à côté des originaux ; favoris et listes ne sont pas repris.
- Mise à jour intégrée de LiveIPTV désactivée.
- Connexion Google de LiveIPTV : nécessite votre propre `GOOGLE_WEB_CLIENT_ID` (`app/build.gradle.kts`).
- `debug.keystore` (mot de passe public `android`) signe l'APK : gardez le dépôt privé.

Licence : GPL-3.0 (voir `LICENSE`).
