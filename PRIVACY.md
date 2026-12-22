# Notchess — Privacy policy / Politique de confidentialité

_Last updated / Dernière mise à jour : 2026-12-22_

## English

Notchess does not collect, store or share any personal data on a server.

- **No account, no ads, no analytics, no tracking.**
- Your games, ratings, progress, reviews and settings are stored **only on your
  phone**, in the app's private storage. Uninstalling the app deletes them.
- The chess engine (Stockfish) runs **on your phone**.
- **New versions**: once a day, even while it is closed, the app asks
  `api.github.com` for its latest version. The request carries nothing about you or your games. A new version is
  downloaded from GitHub only if you accept it. You can turn this check off in the
  settings. The Play Store version does not do this.
- Otherwise, the app connects to the internet only when **you** ask it to:
  - **Import your games** from chess.com or Lichess: the app sends the username you
    type to `api.chess.com` or `lichess.org` and downloads that player's public games.
  - **Play online on Lichess**: you sign in on lichess.org in your browser; the app
    receives an access token from Lichess, keeps it on your phone, and uses it only
    to play your games and to read the masters' statistics (below). You can sign out at any time in the app, and revoke the token
    on lichess.org.
  - **Masters page of the explorer**: with your Lichess account linked, the app sends
    the position on the board (never your games or your name) with your Lichess token
    to `explorer.lichess.org`, which returns the masters' games statistics.
  These requests go directly from your phone to those sites, under their own privacy
  policies. Notchess has no server of its own.
- **Notifications**: the daily reminder and the news of a new version are prepared on
  your phone, without any notification server. Each can be turned off in the settings.

Contact: open an issue at https://github.com/nambininasafidison/notchess/issues

## Français

Notchess ne collecte, ne stocke et ne partage aucune donnée personnelle sur un serveur.

- **Pas de compte, pas de pub, pas de statistiques, pas de pistage.**
- Tes parties, ton classement, ta progression, tes révisions et tes réglages sont
  enregistrés **uniquement sur ton téléphone**, dans l'espace privé de l'app.
  Désinstaller l'app les efface.
- Le moteur d'échecs (Stockfish) tourne **sur ton téléphone**.
- **Nouvelles versions** : une fois par jour, même fermée, l'app demande à
  `api.github.com` quelle est sa dernière version. La requête ne contient rien sur toi ni sur tes parties. Une
  nouvelle version n'est téléchargée depuis GitHub que si tu l'acceptes. Tu peux
  désactiver cette vérification dans les réglages. La version du Play Store ne le fait
  pas.
- Pour le reste, l'app ne se connecte à internet que quand **tu** le demandes :
  - **Importer tes parties** depuis chess.com ou Lichess : l'app envoie le pseudo que
    tu tapes à `api.chess.com` ou `lichess.org` et télécharge les parties publiques de
    ce joueur.
  - **Jouer en ligne sur Lichess** : tu te connectes sur lichess.org dans ton
    navigateur ; l'app reçoit un jeton d'accès de Lichess, le garde sur ton téléphone
    et ne s'en sert que pour jouer tes parties et lire les statistiques des maîtres
    (ci-dessous). Tu peux te déconnecter à tout moment
    dans l'app, et révoquer le jeton sur lichess.org.
  - **Page Maîtres de l'explorateur** : avec ton compte Lichess relié, l'app envoie
    la position de l'échiquier (jamais tes parties ni ton nom) avec ton jeton Lichess
    à `explorer.lichess.org`, qui renvoie les statistiques des parties de maîtres.
  Ces échanges vont directement de ton téléphone à ces sites, selon leurs propres
  règles de confidentialité. Notchess n'a aucun serveur.
- **Notifications** : le rappel quotidien et l'annonce d'une nouvelle version sont
  préparés sur ton téléphone, sans serveur de notifications. Chacun se désactive dans
  les réglages.

Contact : ouvre une issue sur https://github.com/nambininasafidison/notchess/issues
