# La clé de signature de Notchess

Android n'installe une mise à jour que si elle est signée avec la même clé que
l'app déjà présente sur le téléphone. Cette clé est donc ce qui garantit qu'une
mise à jour vient bien de nous.

Jusqu'à la version 2.2.0, les APK étaient signés avec une clé de test, publique
puisqu'elle est dans ce dépôt. À partir de la 2.3.0, ils le sont avec une **clé
privée**. Le passage d'une clé à l'autre se fait sans désinstaller l'app :
`tools/sign-apk.sh` joint à l'APK la preuve que l'ancienne clé désigne la nouvelle.

| Téléphone | Ce qui se passe |
| --- | --- |
| Android 9 et plus | Accepte la 2.3.0, puis **refuse** tout APK signé avec l'ancienne clé seule. |
| Android 8 | Accepte les mises à jour, mais ne connaît que l'ancienne clé. |

Sans la clé privée dans les secrets du dépôt, la CI construit et teste l'app, mais
**refuse de publier**.

## Créer la clé (une seule fois)

Sur ton ordinateur, avec Java installé :

```sh
git clone https://github.com/nambininasafidison/notchess
cd notchess
tools/make-signing-key.sh
```

Le script demande un mot de passe (12 caractères au moins), crée
`notchess-key.jks` dans ton dossier personnel, puis :

- si `gh` est installé et connecté, il propose d'enregistrer lui-même les secrets ;
- sinon, il indique les 4 secrets à ajouter à la main dans
  **Settings → Secrets and variables → Actions → New repository secret** :

| Secret | Valeur |
| --- | --- |
| `NOTCHESS_KEYSTORE_BASE64` | le contenu du fichier `notchess-key.jks.base64.txt` |
| `NOTCHESS_KEYSTORE_PASSWORD` | le mot de passe |
| `NOTCHESS_KEY_PASSWORD` | le même mot de passe |
| `NOTCHESS_KEY_ALIAS` | `notchess` |

Sous Windows, lancer ces commandes dans **Git Bash**.

## Garder la clé

- Conserver `notchess-key.jks` et son mot de passe dans **deux endroits sûrs** (par
  exemple une clé USB et un gestionnaire de mots de passe).
- **Clé perdue** : plus aucune mise à jour possible sur les téléphones déjà
  équipés, il faudrait désinstaller l'app et perdre la progression. GitHub ne permet
  pas de relire un secret.
- **Clé divulguée** : quelqu'un d'autre pourrait signer une fausse mise à jour.
- Ne jamais mettre la clé ni le mot de passe dans le dépôt, un message ou une
  capture d'écran.

## Et sur le Play Store ?

La même clé servira : voir [PLAY_STORE.md](PLAY_STORE.md).
