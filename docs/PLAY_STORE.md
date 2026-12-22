# Publier Notchess sur le Play Store

Tout est prêt dans le dépôt : le bundle (AAB) est construit par la CI, la fiche
(textes anglais et français, icône, bannière) est dans `fastlane/metadata/android/`,
et la politique de confidentialité dans [PRIVACY.md](../PRIVACY.md). Les étapes
ci-dessous demandent un compte développeur Google Play.

## 1. Compte développeur Google Play

Créer un compte sur <https://play.google.com/console> (frais unique de 25 $,
vérification d'identité). Les comptes personnels récents doivent faire tester l'app
par au moins 12 testeurs pendant 14 jours avant la production (« test fermé »).

## 2. Clé de signature

La clé privée de l'app, décrite dans [SIGNATURE.md](SIGNATURE.md), signe aussi le
bundle du Play Store. À chaque push, la CI produit `notchess-aab` (onglet **Actions**)
signé avec elle. Sans la clé, l'AAB est signé avec la clé de test et le Play Store le
refuse.

À la création de l'app, dans **Intégrité de l'app → Signature d'application**, choisir
d'**utiliser une clé existante** et fournir cette même clé : les joueurs venus de
GitHub (Android 9 et plus) pourront passer au Play Store sans désinstaller.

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

Test fermé → envoyer `app-play-release.aab` (artefact `notchess-aab`) → testeurs →
production. Pour chaque mise à jour, la CI augmente le `versionCode`
automatiquement.

La version du Play Store ne se met pas à jour elle-même, Google l'interdit : la
variante `play` n'a ni l'écran de mise à jour ni l'autorisation d'installer des
applications.
