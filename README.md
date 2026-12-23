# Prisme

[![CI](https://github.com/spitzerl/prisme-camera/actions/workflows/ci.yml/badge.svg)](https://github.com/spitzerl/prisme-camera/actions/workflows/ci.yml)

**La photo, sans traces.** Une caméra Android privée, pensée d'abord pour le **Google Pixel 9 sous GrapheneOS**, avec une interface **Material 3 Expressive** volontairement simple.

> **État : v0.3.1.** Interface simplifiée : plus de filtres ni d'atelier de retouche, un viseur cadré en 4:3 / 1:1 / 16:9, un réglage précis du zoom au demi-cercle et une galerie en lecture seule des photos prises. Les fonctions computationnelles avancées (HDR multi-images, mode Nuit, RAW, 50 Mpx, portrait, 4K60) restent planifiées. Voir [la feuille de route](#feuille-de-route) et [`docs/PARITY.md`](docs/PARITY.md).

## Aperçu

| Accueil | Viseur 4:3 |
|---|---|
| ![Écran d'accueil et demande de permission caméra](docs/screenshots/accueil.png) | ![Viseur 4:3 avec bandes noires et boutons paramètres, flash, minuteur, format](docs/screenshots/viseur.png) |
| **Zoom précis** | **Galerie** |
| ![Demi-cercle de réglage précis du zoom pendant un appui long](docs/screenshots/zoom.png) | ![Mini-galerie en lecture seule des photos prises](docs/screenshots/galerie.png) |
| **Réglages** | |
| ![Réglages Material 3 Expressive](docs/screenshots/reglages.png) | |

*Captures réelles sur émulateur Android 16 (profil Pixel 9, caméra émulée). Les teintes bleutées viennent des couleurs dynamiques Material You de l'émulateur ; sans couleurs dynamiques, Prisme utilise sa palette mint, ambre et violet.*

## Ce que fait Prisme

| Domaine | Disponible en v0.2 | Limites connues |
|---|---|---|
| **Photo** | Capture CameraX, mise au point au toucher, flash auto/activé/désactivé, minuteur 3 s / 10 s, grille, passage avant/arrière | Pas de HDR multi-images, pas de mode Nuit, pas de RAW/DNG, pas de 50 Mpx, pas de portrait |
| **Format** | 4:3, 1:1 et 16:9, sélectionnables depuis le bouton en haut du viseur ou les réglages. Le 4:3 et le 1:1 s'affichent entre des bandes noires haut et bas ; la photo est recadrée au format choisi (le 1:1 est recadré au centre) | Le 16:9 laisse les commandes recouvrir le bas du viseur avec un dégradé de lisibilité |
| **Zoom** | Paliers 0,5× / 1× / 2× / 5× selon la plage exposée, pincement sur le viseur. **Appui long sur un palier puis glissement horizontal** : un demi-cercle apparaît pour ajuster précisément le zoom sur une échelle logarithmique | Au-delà de 2×, zoom numérique sans Super Res Zoom |
| **Galerie** | La vignette en bas à gauche affiche la dernière photo. Elle ouvre une galerie en lecture seule des photos prises avec Prisme (grille de vignettes, visionneuse plein écran) | Pas de retouche, pas de filtres, pas de partage intégré ; après réinstallation, seules les photos créées par la nouvelle installation sont listées (pas de permission de bibliothèque média) |
| **Vidéo** | Enregistrement Full HD ou 4K selon l'objectif, avec ou sans son, minuteur d'enregistrement, arrêt par le bouton ou Retour | Pas de 4K60, pas de ralenti, pas de HDR vidéo, pas de nettoyage des métadonnées vidéo |
| **Confidentialité** | Mode **Strict** par défaut (photo réencodée sans EXIF/GPS/XMP), mode **Expert** opt-in, position uniquement en Expert + permission, aucune permission réseau | Les vidéos conservent leurs métadonnées de conteneur ; en mode Expert, un recadrage 1:1 est réencodé et perd ses EXIF |
| **Interface** | Material 3 Expressive, couleurs dynamiques Material You, thème clair/sombre/système, Manrope, en-tête de raccourcis **format, flash et minuteur** (menus déployés sous la barre) et bascule **Full HD / 4K** en vidéo, modes `Photo · Vidéo` | Interface en français uniquement ; orientation portrait fixe |
| **Stockage** | MediaStore : `Pictures/Prisme` pour les photos, `Movies/Prisme` pour les vidéos. Aucune permission de stockage large | Les fichiers restent lisibles par les autres applications ayant accès aux médias |
| **Appareils** | Compatible **Android 13 et plus récent** (API 33 minimum). Cible de référence : **Pixel 9** sous GrapheneOS | Non validé sur matériel Pixel 9 à ce stade ; sur les autres appareils (Redmi, etc.), le rendu, les qualités vidéo et les paliers de zoom dépendent du matériel et de la couche constructeur |

### Ce que Prisme n'essaie pas de faire

- **Pas de clone de Pixel Camera.** Les fonctions Google/cloud (Add Me, Best Take, Magic Editor, Video Boost, Zoom Enhance, Frequent Faces, Lens, sauvegarde cloud) sont hors périmètre.
- **Pas de Super Res Zoom.** Les paliers 0,5× / 1× / 2× s'appuient sur les capteurs du Pixel 9 ; au-delà, le zoom est numérique et aucune qualité équivalente à Google n'est revendiquée.
- **Pas de caméra système.** Sur GrapheneOS, les intents de capture média et le raccourci caméra de l'écran verrouillé restent contrôlés par l'application caméra système. Un APK tiers ne peut pas se les approprier.
- **Pas de réseau.** L'application ne déclare ni `INTERNET` ni `ACCESS_NETWORK_STATE` (retirée explicitement du manifeste fusionné).

## Confidentialité

Prisme applique une politique « local d'abord », documentée en détail dans [`docs/PRIVACY.md`](docs/PRIVACY.md).

### Permissions

| Permission | Moment de la demande | Usage |
|---|---|---|
| `CAMERA` | Sur l'écran d'accueil, quand l'utilisateur touche « Autoriser l'appareil photo » | Viseur, photos, vidéos |
| `RECORD_AUDIO` | Au passage en mode Vidéo avec son activé, ou au premier enregistrement avec son | Bande-son des vidéos uniquement |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Uniquement après avoir activé le mode Expert **puis** l'option « Enregistrer la position » | Ajout des coordonnées GPS aux photos : dernière position récente, sinon un point unique demandé à la capture (délai maximal 2,5 s), sans suivi continu |

Aucune autre permission sensible n'est demandée. Une permission signature interne (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) est ajoutée par AndroidX pour les receivers dynamiques ; elle n'est accordée qu'aux applications signées avec la même clé.

### Métadonnées photo

| Mode | Traitement |
|---|---|
| **Strict** (défaut) | La photo est décodée, orientée, recadrée si besoin, puis réencodée en JPEG. Aucun EXIF, GPS, XMP, commentaire ou miniature n'est écrit. La position est désactivée de force. |
| **Expert** | En 4:3 ou 16:9, le JPEG brut de la caméra est conservé tel quel (EXIF techniques compris). En 1:1, le recadrage centré impose un réencodage : la photo perd ses EXIF. La position reste désactivée sauf activation explicite. |

**Limite v0.2 :** les vidéos ne sont pas encore nettoyées. Leur conteneur MP4 peut contenir date de création, logiciel, paramètres d'encodage ou position. Le remuxage est planifié.

### Vérifier soi-même

```bash
# Permissions réellement déclarées (aucune ligne INTERNET / ACCESS_NETWORK_STATE attendue)
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions app/build/outputs/apk/debug/app-debug.apk

# Photos : mode strict = pas de groupe EXIF/GPS/XMP
exiftool -a -G1 -s /tmp/prisme-photos/PRISME_*.jpg
```

Le mode avion ne doit gêner aucune fonction. Les sauvegardes Android sont désactivées (`allowBackup="false"`), donc une réinstallation efface les réglages mais pas les photos de MediaStore.

## Design

- **Material 3 Expressive** via Compose Material 3 `1.5.0` : thème expressif, formes en pilule, mouvement expressif, couleurs dynamiques Material You et palette de secours mint / ambre / violet.
- **Un seul objectif par écran.** Le viseur noir et blanc cassé reste la surface principale ; l'en-tête ne contient que les quatre commandes demandées : **paramètres, flash, minuteur, format** (`4:3`, `1:1`, `16:9`). En vidéo, l'en-tête se réduit aux paramètres et au son.
- **Cadrage honnête.** Le format 4:3 (par défaut) et le 1:1 sont affichés entre des bandes noires, avec les commandes dans ces bandes ; le 16:9 occupe toute la largeur et laisse les commandes flotter sur un dégradé. Le cadre du viseur est calculé à partir de l'espace réellement disponible entre les barres.
- **Zoom précis au demi-cercle.** Un appui long sur un palier de zoom ouvre un cadran en demi-cercle : arc de 180°, graduations, pouce, valeur courante et bornes min/max. Le glissement horizontal fait tourner le pouce sur l'arc selon une échelle logarithmique (plus de précision autour de 0,5×–2×). Un appui simple reste un saut direct au palier.
- **Mini-galerie sans ambiguïté.** La vignette circulaire en bas à gauche montre la dernière photo ; elle ouvre une feuille de galerie en lecture seule, avec grille de vignettes et visionneuse plein écran. Aucun mode Atelier, aucun filtre.
- **Typographie** : Manrope (instances statiques 400 à 800, licence OFL) pour les titres et libellés.

## Architecture

```
app/src/main/java/dev/spitzerl/prisme/
├── camera/      CameraBinder, PreviewLayout, ZoomMath : liaison CameraX, cadrage, zoom
├── data/        PhotoStore + MediaStorePhotoStore : écriture et lecture MediaStore
├── privacy/     PhotoProcessor, AndroidLocationSource : politique de métadonnées
├── settings/    AppSettings, PhotoRatio + DataStoreSettingsRepository
├── core/        AppContainer : graphe de dépendances manuel
└── ui/          Compose : camera, gallery, settings, parity, theme, components
```

Choix structurants :

- **CameraX `1.7.0`** pour le viseur, `ImageCapture` et `VideoCapture` ; pas de fork de GrapheneOS Camera.
- **Pipeline photo maîtrisé** : la capture arrive en mémoire, passe par `PhotoProcessor`, puis est écrite dans MediaStore. Le mode Strict garantit le réencodage sans EXIF ; le recadrage 1:1 est appliqué au centre après orientation.
- **Géométrie testée** : `PreviewLayout.frame(...)` place le viseur 4:3 / 1:1 entre les barres et laisse le 16:9 déborder sous les commandes. `ZoomMath.toFraction` / `fromFraction` convertissent entre ratio et position 0..1 sur le demi-cercle.
- **Réglages réactifs** : DataStore expose un `Flow<AppSettings>` ; les écrans se recomposent et le mode Strict force la position à `false` même si une valeur incohérente était stockée.
- **Permissions au bon moment** : caméra sur l'écran d'accueil, micro au passage en vidéo, localisation seulement en Expert + position.
- **Aucun DI lourd ni navigation tierce** : `AppContainer`, état d'écran Compose et `BackHandler` suffisent pour cette taille.

## Construire et installer

### Prérequis

- JDK 21 recommandé (testé avec Temurin 21 ; le JDK 17 devrait suffire, le JDK 25 sans `javac` ne convient pas)
- Android SDK avec :
  - `platforms;android-37.1`
  - `build-tools;37.0.0`
  - `platform-tools`
- Le SDK peut être installé depuis Android Studio ou avec `sdkmanager` :

```bash
sdkmanager "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"
```

Créez `local.properties` (ignoré par Git) ou exportez `ANDROID_HOME` :

```properties
sdk.dir=/chemin/vers/Android/Sdk
```

### Build debug et installation

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

L'APK debug utilise l'identifiant `dev.spitzerl.prisme.dev` pour cohabiter avec une version release.

### Build release

```bash
./gradlew :app:assembleRelease
```

Sans variables d'environnement, le projet produit un APK release **non signé** (`app/build/outputs/apk/release/app-release-unsigned.apk`). Pour produire l'APK signé (`app-release.apk`), fournissez la clé de release via l'environnement :

```bash
export PRISME_KEYSTORE_PATH=/chemin/vers/prisme-release.jks
export PRISME_KEYSTORE_PASSWORD='...'
export PRISME_KEY_ALIAS=prisme
export PRISME_KEY_PASSWORD='...'
./gradlew :app:assembleRelease
```

Ne commitez jamais de keystore ni de mot de passe. La minification R8 et la suppression des ressources sont activées.

### Distribution et mises à jour (GitHub Releases + dépôt F-Droid)

Chaque tag `vX.Y.Z` (doit correspondre à `versionName`, avec un `versionCode` strictement croissant) déclenche `.github/workflows/release.yml`, qui :

1. construit l'APK release signé ;
2. crée la release GitHub avec l'APK en pièce jointe ;
3. publie l'APK et l'index signé dans un dépôt F-Droid auto-hébergé sur la branche `gh-pages`, servi par GitHub Pages.

Configuration unique du dépôt GitHub :

1. Générer une clé de signature pérenne (à sauvegarder, elle est obligatoire pour que les mises à jour s'installent par-dessus) :
   ```bash
   keytool -genkeypair -v -storetype PKCS12 -keystore prisme-release.jks \
     -alias prisme -keyalg RSA -keysize 4096 -validity 10000
   base64 -w0 prisme-release.jks
   ```
2. Ajouter dans **Settings → Secrets and variables → Actions** :
   - `PRISME_KEYSTORE_BASE64` : contenu base64 du keystore ;
   - `PRISME_KEYSTORE_PASSWORD` : mot de passe du keystore ;
   - `PRISME_KEY_ALIAS` : alias de la clé (`prisme`) ;
   - `PRISME_KEY_PASSWORD` : mot de passe de la clé (identique au précédent avec PKCS12).
3. Activer **Settings → Pages → Source : Deploy from a branch**, branche `gh-pages`, dossier `/ (root)`. La branche est créée au premier tag.
4. Mettre à jour `versionCode` et `versionName` dans `app/build.gradle.kts`, puis pousser le tag :
   ```bash
   git tag v0.3.1 && git push origin v0.3.1
   ```

Pour recevoir les mises à jour dans F-Droid : **Paramètres → Dépôts → Ajouter un dépôt** et saisir :

```
https://spitzerl.github.io/prisme-camera/fdroid/repo
```

F-Droid vérifie l'index avec la clé de signature du dépôt et propose automatiquement les versions dont le `versionCode` est supérieur. Les métadonnées affichées (description, licence, catégorie) sont dans `fdroid/metadata/dev.spitzerl.prisme.yml`. La clé utilisée pour signer l'APK sert aussi à signer l'index du dépôt : si elle change, les utilisateurs devront supprimer puis réajouter le dépôt et réinstaller l'application.

### Orion Store

Prisme est compatible avec Orion Store : l'APK signé est publié dans les releases GitHub sous le nom `Prisme-X.Y.Z.apk` (APK universel unique) et les pages GitHub Pages exposent un lien direct vers l'APK. Pour l'ajouter manuellement dans Orion, utiliser l'URL du dépôt GitHub `https://github.com/spitzerl/prisme-camera` ou celle du dépôt F-Droid `https://spitzerl.github.io/prisme-camera/fdroid/repo`.

### Installation sur GrapheneOS

1. Installez l'APK par `adb install` ou depuis un gestionnaire de fichiers.
2. Ouvrez Prisme et autorisez la caméra.
3. Prisme reste une application ordinaire : l'application caméra système de GrapheneOS continue de répondre aux demandes de capture des autres applications. Pour la photographie courante, lancez Prisme depuis le tiroir d'applications ou un raccourci d'écran d'accueil.
4. Le mode Expert et la position sont désactivés par défaut ; aucune connexion réseau n'est possible.

## Tests et vérifications

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

| Vérification | Résultat |
|---|---|
| `AppSettingsTest` (6 tests : défauts 4:3, position forcée à faux en Strict, modes Expert, ratios) | ✅ |
| `ZoomMathTest` (5 tests : bornes, aller-retour, plage Pixel 9, saturation, plage dégénérée) | ✅ |
| `PreviewLayoutTest` (5 tests : bandes noires 4:3/1:1, 16:9, écrans courts, barres non mesurées) | ✅ |
| `lintDebug` | ✅ aucune erreur |
| `assembleDebug` / `assembleRelease` | ✅ |
| Manifeste fusionné : `INTERNET` et `ACCESS_NETWORK_STATE` absentes | ✅ vérifié avec `aapt2` |
| Émulateur Android 16 (profil Pixel 9, API 36, caméra émulée) : viseur 4:3 avec bandes noires, 1:1, 16:9, cycle du bouton format | ✅ vérifié visuellement et par analyse des captures |
| Émulateur : photo 1:1 en mode Strict, 1392×1392, 0 balise EXIF | ✅ vérifié (`exifread`) |
| Émulateur : mode Expert en 4:3 conserve les EXIF (29 balises) ; en 1:1, le recadrage est réencodé sans EXIF | ✅ vérifié (`exifread`) |
| Émulateur : appui long sur un palier → demi-cercle, glissement 1× → 2,1×, fermeture au relâchement, palier 2× mis en évidence | ✅ vérifié visuellement |
| Émulateur : galerie en lecture seule avec 3 vignettes et visionneuse plein écran | ✅ vérifié visuellement |
| Émulateur : mode Vidéo 16:9, enregistrement avec son, fichier MP4 créé | ✅ vérifié |
| Vidéo : tags de conteneur (`creation_time`, etc.) présents | ✅ constaté — limite documentée, nettoyage planifié |
| Validation matérielle Pixel 9 / GrapheneOS | ⏳ à faire |
| Géolocalisation réelle (fix GPS) | ⏳ permission testée ; fix GPS non validé sur émulateur |

La CI GitHub Actions exécute les tests unitaires, le lint et la construction de l'APK debug à chaque pull request.

### Checklist de validation Pixel 9

- [x] Premier lancement : écran d'accueil, demande de permission caméra uniquement après action. *(émulateur)*
- [x] En-tête : paramètres, flash, minuteur et format ; aucun bouton de filtre. *(émulateur)*
- [x] Format 4:3 par défaut avec bandes noires haut et bas ; 1:1 et 16:9 sélectionnables et persistés. *(émulateur)*
- [x] Photo 1:1 en mode Strict : carrée, sans EXIF. *(émulateur)*
- [x] Zoom : appui simple sur un palier et appui long + glissement pour le demi-cercle. *(émulateur, plage 1×–10×)*
- [x] Galerie : vignette de la dernière photo, grille en lecture seule, visionneuse plein écran. *(émulateur)*
- [x] Vidéo avec son, arrêt par bouton, fichier lu par `ffprobe`. *(émulateur)*
- [x] Thème clair/sombre/système, couleurs dynamiques, réglages sans section filtre. *(émulateur)*
- [ ] Paliers réels 0,5× / 1× / 2×, bascule ultra-grand-angle et macro. **À confirmer sur Pixel 9** : l'émulateur n'expose qu'une plage 1×–10×.
- [ ] Qualité des capteurs et vidéo 4K réelle. **À confirmer sur Pixel 9.**
- [ ] Mode Expert + position : coordonnées ajoutées après autorisation. **Permission testée ; fix GPS réel à confirmer.**
- [ ] Mode avion : parcours complet sans erreur. **À refaire sur appareil.**
- [ ] Grande taille de police et TalkBack sur le viseur et le demi-cercle. **À refaire sur appareil.**

## Développement

### Branches

`main` est toujours publiable. Chaque changement part d'une branche courte et passe par une pull request :

| Préfixe | Usage |
|---|---|
| `feat/` | nouvelle fonctionnalité |
| `fix/` | correction |
| `docs/` | documentation |
| `chore/` | outillage, configuration, dépendances |
| `refactor/` | réorganisation sans changement de comportement |
| `test/` | tests seuls |

### Commits

[Conventional Commits](https://www.conventionalcommits.org/fr/v1.0.0/) obligatoires :

```text
<type>(<scope>): <description>
```

Types : `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `perf`, `build`, `ci`. Scopes courants : `camera`, `gallery`, `settings`, `privacy`, `ui`, `docs`, `ci`.

Exemples : `feat(camera): add precision zoom dial`, `fix(privacy): keep strict mode on square crops`, `docs(parity): update v0.2 scope`.

Voir [`CONTRIBUTING.md`](CONTRIBUTING.md) pour le détail et la checklist de pull request.

## Feuille de route

| Étape | Contenu |
|---|---|
| **v0.1 — socle** | Caméra photo/vidéo, confidentialité, réglages, Material 3 Expressive |
| **v0.2 — viseur simplifié** | Filtres et atelier retirés, formats 4:3 / 1:1 / 16:9 avec bandes noires, zoom précis au demi-cercle, galerie en lecture seule |
| **v0.3 — Pixel 9** | Validation matérielle, HDR multi-images, mode Nuit via extension ou pipeline propre, nettoyage des métadonnées vidéo par remuxage |
| **Plus tard** | RAW/DNG, photo 50 Mpx, 4K60, portrait local, zoom computationnel 2×–8×, autres Pixel par paliers |

Les fonctions computationnelles sont des objectifs, pas des engagements de date. Le registre détaillé, avec statut et justification pour chaque fonction, est dans [`docs/PARITY.md`](docs/PARITY.md).

## Licence et crédits

- **Code** : [GPL-3.0-or-later](LICENSE).
- **Police Manrope** : © The Manrope Project Authors, SIL Open Font License 1.1 — voir [`licenses/OFL-Manrope.txt`](licenses/OFL-Manrope.txt).
- **AndroidX, CameraX, Material Components, Media3** : Apache License 2.0.
- **Material Icons** : Apache License 2.0.
- Prisme n'utilise aucun code, modèle, asset ou marque de Pixel Camera / Google Camera. Les noms Google, Pixel, Pixel Camera, GrapheneOS et Material sont cités à titre descriptif.
