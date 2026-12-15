# Prisme

[![CI](https://github.com/spitzerl/prisme-camera/actions/workflows/ci.yml/badge.svg)](https://github.com/spitzerl/prisme-camera/actions/workflows/ci.yml)

**La photo, sans traces.** Une caméra Android privée, pensée d'abord pour le **Google Pixel 9 sous GrapheneOS**, avec une interface **Material 3 Expressive**.

> **État : v0.1.0 en développement.** Le socle caméra, les réglages, la confidentialité par défaut et l'atelier de filtres sont implémentés. Les fonctions computationnelles avancées (HDR multi-images, mode Nuit, RAW, 50 Mpx, portrait, 4K60) sont planifiées et ne sont pas présentées comme disponibles. Voir [la feuille de route](#feuille-de-route) et [`docs/PARITY.md`](docs/PARITY.md).

## Aperçu

| Accueil | Réglages | Atelier |
|---|---|---|
| ![Écran d'accueil et demande de permission caméra](docs/screenshots/accueil.png) | ![Réglages Material 3 Expressive](docs/screenshots/reglages.png) | ![Atelier de filtres non destructif](docs/screenshots/atelier.png) |

*Captures réelles sur émulateur Android 16 (profil Pixel 9, caméra émulée). Les teintes bleutées viennent des couleurs dynamiques Material You de l'émulateur ; sans couleurs dynamiques, Prisme utilise sa palette mint, ambre et violet.*

## Ce que fait Prisme

| Domaine | Disponible en v0.1 | Limites connues |
|---|---|---|
| **Photo** | Capture CameraX, mise au point au toucher, zoom par pincement et paliers 0,5× / 1× / 2× (+ 5× si la plage caméra l'expose), flash auto/activé/désactivé, minuteur 3 s / 10 s, grille, passage avant/arrière | Pas de HDR multi-images, pas de mode Nuit, pas de RAW/DNG, pas de 50 Mpx, pas de portrait, pas de macro dédiée |
| **Vidéo** | Enregistrement Full HD ou 4K selon l'objectif, avec ou sans son, minuteur d'enregistrement, arrêt par le bouton ou Retour | Pas de 4K60, pas de ralenti, pas de HDR vidéo, pas de nettoyage des métadonnées vidéo |
| **Filtres** | Six ambiances (`Original`, `Solaire`, `Argent`, `Boréal`, `Film`, `Prisme`) applicables à la capture, avec intensité ; atelier non destructif sur la dernière photo ou une photo choisie via le sélecteur système (avant/après, copie séparée) | Traitement sur le CPU en v0.1 ; pas de filtres en direct dans le viseur, pas de filtres vidéo |
| **Confidentialité** | Mode **Strict** par défaut (photo réencodée sans EXIF/GPS/XMP), mode **Expert** opt-in, position uniquement en Expert + permission, aucune permission réseau | Les vidéos conservent leurs métadonnées de conteneur en v0.1 ; les copies de l'atelier sont toujours réencodées sans métadonnées |
| **Interface** | Material 3 Expressive, couleurs dynamiques Material You, thème clair/sombre/système, ressource Manrope pour la typographie, écran de réglages complet et écran de parité | Interface en français uniquement ; orientation portrait fixe |
| **Stockage** | MediaStore : `Pictures/Prisme` pour les photos et copies, `Movies/Prisme` pour les vidéos. Aucune permission de stockage large | Les fichiers restent lisibles par les autres applications ayant accès aux médias |
| **Appareils** | Cible de référence : **Pixel 9** sous GrapheneOS | Non validé sur matériel Pixel 9 à ce stade ; les autres Pixel et appareils sont hors périmètre v0.1 |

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
| **Strict** (défaut) | La photo est décodée, orientée, éventuellement filtrée, puis réencodée en JPEG. Aucun EXIF, GPS, XMP, commentaire ou miniature n'est écrit. La position est désactivée de force. |
| **Expert** | Sans filtre, le JPEG brut de la caméra est conservé tel quel (EXIF techniques compris). Avec un filtre, l'image est réencodée, donc nettoyée. La position reste désactivée sauf activation explicite. |
| **Atelier** | Chaque copie est réencodée à partir des pixels et enregistrée sans EXIF. L'original n'est jamais modifié. |

**Limite v0.1 :** les vidéos ne sont pas encore nettoyées. Leur conteneur MP4 peut contenir date de création, logiciel, paramètres d'encodage ou position. Le remuxage est planifié.

### Vérifier soi-même

```bash
# Permissions réellement déclarées (aucune ligne INTERNET / ACCESS_NETWORK_STATE attendue)
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions app/build/outputs/apk/debug/app-debug.apk

# Photos : mode strict = pas de groupe EXIF/GPS/XMP
exiftool -a -G1 -s /tmp/prisme-photos/PRISME_*.jpg
```

Le mode avion ne doit gêner aucune fonction. Les sauvegardes Android sont désactivées (`allowBackup="false"`), donc une réinstallation efface les réglages mais pas les photos de MediaStore.

## Design

- **Material 3 Expressive** via Compose Material 3 `1.5.0` : thème expressif, formes généreuses, composants sélectionnables en pilule, mouvement expressif, couleurs dynamiques Material You.
- **Viseur plein écran** toujours sombre, avec dégradés de lisibilité, commandes en verre sombre et accent mint/ambre/violet.
- **Hiérarchie** : statut de confidentialité et réglages en haut ; zoom, filtres actifs, déclencheur, galerie et changement d'objectif en bas ; sélecteur `Photo · Vidéo · Atelier`.
- **Atelier** : aperçu de la dernière photo sur fond encre, bande de filtres, curseur d'intensité, comparaison maintenue et enregistrement d'une copie.
- **Typographie** : Manrope (instances statiques 400 à 800 générées depuis la police variable, licence OFL) pour les titres et libellés, avec les tailles et graisses Material 3 Expressive.

## Architecture

```
app/src/main/java/dev/spitzerl/prisme/
├── camera/      CameraBinder : liaison CameraX, photo, vidéo, zoom, mise au point
├── data/        PhotoStore + MediaStorePhotoStore : écriture et lecture MediaStore
├── imaging/     FilterEngine : moteur colorimétrique pur Kotlin, testé en JVM
├── privacy/     PhotoProcessor, AndroidLocationSource : politique de métadonnées
├── settings/    AppSettings + DataStoreSettingsRepository
├── core/        AppContainer : graphe de dépendances manuel
└── ui/          Compose : camera, studio, settings, parity, theme, components
```

Choix structurants :

- **CameraX `1.7.0`** pour le viseur, `ImageCapture` et `VideoCapture` ; pas de fork de GrapheneOS Camera.
- **Pipeline photo maîtrisé** : la capture photo arrive en mémoire, passe par `PhotoProcessor`, puis est écrite dans MediaStore. C'est ce qui permet de garantir le mode Strict et les filtres sans modifier l'original.
- **Moteur de filtres pur** : `FilterEngine.render(pixels, width, height, id, intensity)` travaille sur un `IntArray` ARGB, sans dépendance Android, avec LUT sRGB linéaire, balance des blancs, saturation préservant la luminance, contraste, split-toning, vignettage et grain déterministe. 15 tests JVM couvrent les invariants.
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

Le projet produit un APK release **non signé** (`app/build/outputs/apk/release/app-release-unsigned.apk`). Signez-le avec votre propre clé (`apksigner`) avant distribution ; ne commitez jamais de keystore. La minification R8 et la suppression des ressources sont activées.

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
| `FilterEngineTest` (15 tests : no-op, alpha, monochromie, déterminisme, look par preset, bornes) | ✅ |
| `AppSettingsTest` (défauts privés, position forcée à faux en Strict, modes Expert) | ✅ |
| `lintDebug` | ✅ aucune erreur |
| `assembleDebug` / `assembleRelease` | ✅ |
| Manifeste fusionné : `INTERNET` et `ACCESS_NETWORK_STATE` absentes | ✅ vérifié avec `aapt2` |
| Parcours émulateur Android 16 (profil Pixel 9, API 36, caméra émulée) : permission, photo, filtre de capture, atelier, Photo Picker, réglages, vidéo | ✅ vérifié visuellement |
| Photo mode Strict : 0 balise EXIF/GPS/XMP | ✅ vérifié (`exifread`, `ffprobe`) |
| Photo mode Expert sans filtre : EXIF techniques conservés, sans GPS | ✅ vérifié (29 balises) |
| Copie Atelier : 0 balise EXIF, original inchangé | ✅ vérifié |
| Vidéo : tags de conteneur (`creation_time`, etc.) présents | ✅ constaté — limite documentée, nettoyage planifié |
| Validation matérielle Pixel 9 / GrapheneOS | ⏳ à faire |
| Géolocalisation réelle (fix GPS) et permission de localisation | ⏳ permission testée ; fix GPS non validé sur émulateur |

La CI GitHub Actions exécute les tests unitaires, le lint et la construction de l'APK debug à chaque pull request.

### Checklist de validation Pixel 9

- [x] Premier lancement : écran d'accueil, demande de permission caméra uniquement après action. *(émulateur)*
- [x] Photo avec flash auto/on/off, minuteur 3 s/10 s, grille, passage avant/arrière. *(émulateur, hors flash matériel)*
- [x] Photo en mode Strict : aucune balise EXIF, GPS ou XMP ; image droite. *(émulateur)*
- [x] Filtre `Solaire` appliqué dans l'Atelier puis copie : original identique, copie sans métadonnées. *(émulateur)*
- [x] Photo Picker dans l'Atelier : sélection d'une photo hors Prisme et copie. *(émulateur)*
- [x] Vidéo avec son, arrêt par bouton, fichier lu par `ffprobe`. *(émulateur)*
- [x] Mode Expert sans position : EXIF techniques présents. *(émulateur)*
- [x] Retour en Strict : la position redevient désactivée et non demandée. *(émulateur)*
- [ ] Viseur, mise au point au toucher, zoom 0,5× / 1× / 2× et pincement. **À confirmer sur Pixel 9** : l'émulateur n'expose ni 0,5× ni plusieurs capteurs physiques.
- [ ] Vidéo 4K réelle et qualité des capteurs. **À confirmer sur Pixel 9.**
- [ ] Mode Expert avec position : coordonnées ajoutées après autorisation. **Permission testée ; fix GPS réel à confirmer.**
- [ ] Mode avion : parcours complet sans erreur. **À refaire sur appareil.**
- [ ] Thème clair/sombre/système, couleurs dynamiques activées/désactivées, grande taille de police. **À refaire sur appareil.**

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

Types : `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `perf`, `build`, `ci`. Scopes courants : `camera`, `imaging`, `settings`, `privacy`, `ui`, `docs`, `ci`.

Exemples : `feat(imaging): add Boréal filter look`, `fix(privacy): strip EXIF on filtered exports`, `docs(parity): document Night mode status`.

Voir [`CONTRIBUTING.md`](CONTRIBUTING.md) pour le détail et la checklist de pull request.

## Feuille de route

| Étape | Contenu |
|---|---|
| **v0.1 — socle** | Caméra photo/vidéo, confidentialité, filtres, atelier, réglages, Material 3 Expressive |
| **v0.2 — Pixel 9** | Validation matérielle, HDR multi-images, mode Nuit via extension ou pipeline propre, nettoyage des métadonnées vidéo par remuxage |
| **v0.3 — capacités avancées** | RAW/DNG, photo 50 Mpx, 4K60, stabilisation, portrait local, zoom computationnel 2×–8× |
| **Plus tard** | Autres Pixel par paliers, modes panorama/photo animée si pertinents, accélération GPU du pipeline |

Les fonctions computationnelles sont des objectifs, pas des engagements de date. Le registre détaillé, avec statut et justification pour chaque fonction, est dans [`docs/PARITY.md`](docs/PARITY.md).

## Licence et crédits

- **Code** : [GPL-3.0-or-later](LICENSE).
- **Police Manrope** : © The Manrope Project Authors, SIL Open Font License 1.1 — voir [`licenses/OFL-Manrope.txt`](licenses/OFL-Manrope.txt).
- **AndroidX, CameraX, Material Components, Media3** : Apache License 2.0.
- **Material Icons** : Apache License 2.0.
- Prisme n'utilise aucun code, modèle, asset ou marque de Pixel Camera / Google Camera. Les noms Google, Pixel, Pixel Camera, GrapheneOS et Material sont cités à titre descriptif.
