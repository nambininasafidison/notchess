# Publier Notchess sur le Play Store

Tout est prêt dans le dépôt : le bundle (AAB) est construit par la CI, la fiche
(textes anglais et français, icône, bannière) est dans `fastlane/metadata/android/`,
et la politique de confidentialité dans [PRIVACY.md](../PRIVACY.md). Les étapes
ci-dessous demandent un compte développeur Google Play.

## 1. Compte développeur Google Play

Créer un compte sur <https://play.google.com/console> (frais unique de 25 $,
vérification d'identité). Les comptes personnels récents doivent faire tester l'app
par au moins 12 testeurs pendant 14 jours avant la production (« test fermé »).

## 2. Clé d'envoi (une seule fois)

Sur l'ordinateur de publication (Java installé) :

```sh
tools/make-upload-key.sh
```

Le script crée `notchess-upload.jks` et affiche les 4 secrets à ajouter dans GitHub :
**Settings → Secrets and variables → Actions → New repository secret**.
Le fichier `.jks` et son mot de passe se conservent en lieu sûr, hors du dépôt.

À chaque push, la CI produit alors `notchess-aab` (onglet **Actions**) signé avec
cette clé. Sans les secrets, l'AAB est signé avec la clé de debug et le Play Store le
refuse.

## 3. Créer l'app dans la Play Console

- Nom : **Notchess**, langue par défaut : anglais (États-Unis), ajouter le français.
- Gratuite. Type : « Jeu », catégorie « Plateau » (ou « Application » › « Éducation »).
- Textes : copier `fastlane/metadata/android/en-US/*.txt` et `fr-FR/*.txt`.
- Images : `icon.png` (512×512) et `featureGraphic.png` (1024×500) dans
  `images/`. Captures d'écran : celles de l'artefact `emulateur` de la CI.
- Politique de confidentialité : l'URL de `PRIVACY.md` sur GitHub.
- Sécurité des données : aucune donnée collectée ni partagée ; connexions à
  chess.com et Lichess seulement à la demande du joueur.
- Classification du contenu : questionnaire (pas de violence, pas d'achats).

## 4. Publier

Test fermé → envoyer `app-release.aab` (artefact `notchess-aab`) → testeurs →
production. Pour chaque mise à jour, la CI augmente le `versionCode`
automatiquement.

L'app signée par Google Play (Play App Signing) n'aura pas la même signature que
l'APK de la release `latest` : désinstaller l'une avant d'installer l'autre.
