# Prisme

Caméra Android privée, pensée d'abord pour le **Google Pixel 9 sous GrapheneOS**, avec une interface Material 3 Expressive.

> État : **v0.1 en développement**. Ce README est complété au fil des branches ; la documentation de référence est dans [`docs/`](docs/).

## Principes

- **Pas de réseau** : l'application ne déclare pas la permission `INTERNET`.
- **Métadonnées supprimées par défaut** pour les photos.
- **Local uniquement** : aucun Play Services, aucun analytics, aucun compte.
- **Pixel 9 d'abord** : une seule cible matérielle pour la v1, les autres Pixel ensuite.

## Démarrage rapide

Prérequis : JDK 17+ (JDK 21 recommandé), Android SDK avec la plateforme `android-37.1` et les build-tools `37.0.0`.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Contribution

- Branches courtes depuis `main` : `feat/...`, `fix/...`, `docs/...`, `chore/...`.
- Commits au format [Conventional Commits](https://www.conventionalcommits.org/).
- Pull request obligatoire, CI verte avant fusion.

## Licence

[GPL-3.0-or-later](LICENSE).
