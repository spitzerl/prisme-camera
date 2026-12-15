# Confidentialité et modèle de menace

Document de référence pour **Prisme 0.1.0** (`dev.spitzerl.prisme`). Il décrit les données que l'application traite, où elles vont, ce qu'elle protège et ce qu'elle ne protège pas encore.

> **Périmètre.** Prisme 0.1 est en développement. Ce document fixe la politique et les garanties visées par la v0.1 ; les points non implémentés sont signalés explicitement (« non couvert en v0.1 »). Les commandes de la section « Vérifier soi-même » permettent de contrôler le build publié.

## En bref

| Sujet | Politique v0.1 |
|---|---|
| Réseau | Aucune permission `INTERNET` ; aucun Play Services, analytics, publicité ni compte. |
| Stockage | Local, via MediaStore : `Pictures/Prisme` (photos) et `Movies/Prisme` (vidéos). |
| Permissions | `CAMERA` ; `RECORD_AUDIO` uniquement pour la vidéo avec son ; `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` uniquement en mode expert avec l'option position activée. |
| Métadonnées photo | Mode strict par défaut : réencodage sans EXIF/GPS/XMP/commentaire/miniature, orientation intégrée aux pixels. Mode expert conservant les métadonnées sur opt-in explicite (sans filtre). Les copies de l'atelier sont toujours réencodées sans métadonnées. |
| Métadonnées vidéo | **Non supprimées en v0.1** : limite connue. |
| Sauvegarde Android | Désactivée (`allowBackup="false"`, règles d'extraction excluant tout). |

## Modèle de menace

### Ce que Prisme cherche à empêcher

- **Exfiltration par l'application ou ses dépendances** : sans permission `INTERNET`, Android refuse les sockets réseau à l'application. Aucun SDK réseau, publicitaire, analytics ou Play Services n'est intégré. Aucun compte.
- **Divulgation involontaire par les fichiers** : par défaut, les photos enregistrées ne contiennent plus de métadonnées EXIF, GPS, XMP, commentaires ni miniatures. L'orientation est appliquée pour que l'image reste droite sans dépendre d'une balise EXIF.
- **Collecte de localisation non consentie** : aucune permission de localisation n'est demandée en mode strict. Elle ne l'est qu'après deux choix explicites : activer le mode expert, puis activer l'option position.
- **Collecte par un tiers via l'écosystème** : pas de Play Services, pas d'identifiant publicitaire, pas de compte, pas de télémétrie.

### Ce que Prisme ne protège pas

- **Appareil compromis ou OS malveillant** : root, OS modifié, application espionne, service d'accessibilité, ou accès physique à l'appareil déverrouillé.
- **Métadonnées vidéo en v0.1** : non supprimées (voir ci-dessous).
- **Métadonnées ajoutées après coup** : lors d'un partage, l'application destinataire (messagerie, réseau social, éditeur, service cloud) peut ajouter, conserver ou supprimer des métadonnées, recompresser le fichier, le renommer ou le stocker hors de l'appareil. Prisme ne contrôle rien après le partage.
- **Autres applications et sauvegardes tierces** : les fichiers de `Pictures/Prisme` et `Movies/Prisme` sont dans le stockage partagé. Toute application disposant de l'accès aux photos/vidéos (ou l'utilisateur via USB, MTP ou `adb`) peut les lire, les copier ou les synchroniser, y compris vers un cloud (par exemple Google Photos si l'utilisateur l'installe et lui donne accès). `allowBackup="false"` protège les données privées de Prisme, pas les fichiers MediaStore.
- **Horodatages et noms de fichiers** : la date de modification et le nom du fichier restent visibles sur l'appareil et lors d'un transfert, même si le fichier ne contient plus de date EXIF.
- **Métadonnées intégrées non couvertes en v0.1** : voir « Ce qui n'est pas couvert en v0.1 » (prévisualisations intégrées, gain maps HDR, DNG, etc.).
- **Confidentialité au repos** : Prisme ne chiffre pas les fichiers enregistrés. Qui peut lire le stockage partagé peut lire les photos et vidéos.

## Flux de données

Tout reste sur l'appareil :

```text
Capteur / micro
  └─> CameraX (mémoire de l'application)
        ├─> Mode strict : suppression des métadonnées photo
        │                 └─> MediaStore : Pictures/Prisme, Movies/Prisme
        └─> Mode expert : métadonnées conservées
                          (+ position si l'option est activée)
                          └─> MediaStore : Pictures/Prisme, Movies/Prisme

Éditeur de filtres : original non modifié
  └─> copie réencodée sans métadonnées -> MediaStore

Réglages -> stockage privé de l'application (Jetpack DataStore)
Réseau   -> aucun
```

- Aucune donnée n'est envoyée à Prisme, à Google ou à un tiers par l'application.
- Aucun serveur, aucun compte, aucun analytics, aucun identifiant publicitaire.
- Aucune connexion à une bibliothèque cloud.

## Permissions

| Permission | Demandée quand | Usage | Si elle est refusée |
|---|---|---|---|
| `android.permission.CAMERA` | Au premier accès à la caméra (ouverture de l'écran de prise de vue), pas au lancement de l'application. | Viseur, photo et vidéo. | Aucune photo ni vidéo ; Prisme ne peut pas afficher le viseur. |
| `android.permission.RECORD_AUDIO` | Uniquement au moment de démarrer une vidéo avec son. Jamais pour la photo. | Piste audio des vidéos avec son. | La vidéo avec son ne peut pas être enregistrée ; aucune autre fonction n'utilise le micro. |
| `android.permission.ACCESS_FINE_LOCATION` et `android.permission.ACCESS_COARSE_LOCATION` | Uniquement quand l'utilisateur active l'option de position, elle-même disponible seulement si le mode expert est déjà activé. | Ajout de la position aux photos en mode expert avec position. | Les photos sont enregistrées sans position ; le mode expert reste utilisable sans localisation. |

Précisions :

- **Permissions attendues en v0.1** : les quatre permissions fonctionnelles ci-dessus, plus la permission signature interne d'AndroidX pour les receivers dynamiques. Le manifeste fusionné ne doit contenir ni `INTERNET`, ni `ACCESS_NETWORK_STATE`, ni permission de compte, de contacts, de calendrier ou de stockage large. Toute autre permission est un écart à corriger ou à documenter ici.
- **Mode strict** : aucune permission de localisation n'est demandée, même si l'utilisateur l'a accordée à Prisme dans le passé ; aucune position n'est collectée dans ce mode.
- **Position approximative** : si Android n'accorde que la position approximative, Prisme se contente de la précision accordée.
- **Révocation** : chaque permission peut être révoquée dans les réglages système à tout moment ; la révocation prend effet pour les fonctions concernées.

## Modes de métadonnées (photos)

### Mode strict (défaut)

- Supprime des photos enregistrées : EXIF (y compris GPS, modèle d'appareil, date de prise de vue, réglages), XMP, commentaires et miniatures intégrées.
- Gère l'orientation : l'image est enregistrée droite sans dépendre d'une balise EXIF.
- N'ajoute aucune position et ne demande aucune permission de localisation.
- S'applique aux photos enregistrées par Prisme, y compris les copies produites par l'éditeur de filtres.
- Ne s'applique pas rétroactivement aux fichiers déjà enregistrés en mode expert.

### Mode expert (opt-in)

- Activé uniquement par un choix explicite dans les réglages ; ce n'est pas le comportement par défaut.
- Conserve les métadonnées de prise de vue (EXIF, etc.). Elles peuvent contenir des informations sensibles : modèle d'appareil, date et heure, paramètres de prise de vue, miniature.
- La position reste une sous-option distincte, désactivée par défaut. Elle n'ajoute des coordonnées GPS que si le mode expert et l'option position sont tous deux activés, et ne déclenche la demande de permission de localisation qu'à ce moment-là.
- N'active aucun flux réseau.
- Revenir en mode strict n'efface pas les métadonnées des fichiers déjà enregistrés.

| Donnée | Strict (défaut) | Expert | Expert + position |
|---|---|---|---|
| EXIF (modèle, date, réglages) | Supprimé | Conservé | Conservé |
| GPS | Supprimé, jamais ajouté | Absent (pas de collecte) | Ajouté à la photo : dernière position connue récente, sinon une position unique demandée au moment de la capture (délai maximal 2,5 s) |
| XMP, commentaires, miniatures | Supprimés | Conservés | Conservés |
| Orientation | Image droite sans dépendre d'une balise EXIF | Conservée | Conservée |
| Permission de localisation | Jamais demandée | Non demandée | Demandée à l'activation de l'option |
| Métadonnées vidéo | Non traitées (limite v0.1) | Non traitées | Non traitées |

Dans ce tableau, « miniatures » désigne les miniatures EXIF. Les autres prévisualisations intégrées ne sont pas garanties couvertes en v0.1 (voir ci-dessous).

### Vidéos

En v0.1, **la suppression des métadonnées vidéo n'est pas implémentée**, et le mode strict/expert ne s'applique qu'aux photos. Une vidéo enregistrée par Prisme peut contenir des métadonnées de conteneur ou de flux : date de création, indications logicielles ou d'appareil, paramètres d'encodage, et éventuellement position si le pipeline système en ajoute. Traiter toute vidéo comme potentiellement porteuse de métadonnées avant de la partager. La suppression est planifiée (voir `docs/PARITY.md`).

## Stockage

- **Photos** : MediaStore, collection Images, dossier relatif `Pictures/Prisme`.
- **Vidéos** : MediaStore, collection Video, dossier relatif `Movies/Prisme`.
- **Écriture** : via MediaStore, sans permission de stockage large (comportement standard d'Android pour ses propres médias).
- **Originaux et copies** : l'éditeur non destructif conserve l'original et enregistre une copie séparée, toujours réencodée sans métadonnées, y compris lorsque l'original avait été pris en mode Expert.
- **Choix d'une photo dans l'Atelier** : l'Atelier propose la dernière photo prise avec Prisme et permet d'en choisir une autre via le sélecteur de photos système (Photo Picker). Ce sélecteur n'accorde à Prisme que l'accès à la photo choisie, sans permission de bibliothèque média. La copie retouchée est écrite dans `Pictures/Prisme` via MediaStore.
- **Réglages** : stockage privé de l'application (Jetpack DataStore), non partagé avec d'autres applications.
- **Cloud** : aucun. Prisme n'effectue aucune sauvegarde ni synchronisation distante.
- **Sauvegarde Android** : désactivée. Le manifeste déclare `allowBackup="false"` et `fullBackupContent="false"`, et `dataExtractionRules` exclut la racine pour `cloud-backup` et `device-transfer`. Les données privées de Prisme (réglages, bases internes éventuelles) ne sont donc ni sauvegardées dans le cloud Android ni transférées d'appareil à appareil. Contrepartie : une réinstallation perd les réglages. Cette exclusion ne couvre pas les fichiers déposés dans MediaStore.

## Ce qui n'est pas couvert en v0.1

- **Métadonnées vidéo** : non supprimées. Toute vidéo peut contenir une date, des indications logicielles ou d'appareil, des paramètres d'encodage, etc. Inspecter la vidéo avec `ffprobe` avant de la partager. La suppression est planifiée.
- **Prévisualisations et miniatures intégrées autres qu'EXIF** : le mode strict vise les miniatures EXIF. Les prévisualisations embarquées dans d'autres conteneurs ou structures (items de prévisualisation HEIF, images secondaires MPF, métadonnées EXIF/XMP dans HEIF, par exemple) ne sont pas garanties couvertes tant qu'elles n'ont pas été vérifiées sur les fichiers réellement produits par Prisme.
- **Gain maps HDR (Ultra HDR / ISO 21496-1, JPEG_R, XMP associé)** : non gérés en v0.1. Si Prisme produit ou importe un jour des fichiers HDR, le gain map et ses métadonnées techniques sont nécessaires à l'affichage ; leur conservation devra être définie explicitement, y compris en mode strict.
- **DNG / RAW** : non pris en charge en v0.1. Un DNG est un TIFF riche en métadonnées, souvent avec prévisualisation intégrée : il exigera une politique dédiée et ne devra pas être présenté comme « sans métadonnées » par défaut.
- **Métadonnées du système de fichiers** : horodatages et noms de fichiers restent visibles localement et lors d'un transfert.
- **Fichiers déjà enregistrés** : un changement de mode ne nettoie pas les fichiers existants ; les photos prises en mode expert gardent leurs métadonnées.
- **Partage et aval** : voir « Ce que Prisme ne protège pas » (métadonnées ajoutées par les applications destinataires, synchronisation cloud tierce, etc.).
- **Sauvegardes et synchronisations tierces** : `allowBackup="false"` ne couvre pas une application tierce à laquelle l'utilisateur donne accès aux médias.

## Vérifier soi-même

Le package debug est `dev.spitzerl.prisme.dev` (suffixe `.dev`) ; le package release est `dev.spitzerl.prisme`. Adapter les commandes et le chemin des build-tools à la version installée.

### 1. Manifeste fusionné : aucune permission réseau

```bash
./gradlew :app:assembleDebug
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions \
  app/build/outputs/apk/debug/app-debug.apk
```

Attendu : `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION` et `ACCESS_COARSE_LOCATION`, plus la permission signature interne `dev.spitzerl.prisme.dev.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` ajoutée par AndroidX (accordée uniquement aux applications signées avec la même clé). Aucune ligne ne doit mentionner `INTERNET` ou `ACCESS_NETWORK_STATE` : `ACCESS_NETWORK_STATE`, apportée transitivement par `media3-common`, est retirée dans le manifeste avec `tools:node="remove"`. Toute autre permission est un écart à signaler.

```bash
find app/build/intermediates -path '*merged*' -name AndroidManifest.xml \
  -exec grep -nH -E 'INTERNET|ACCESS_NETWORK_STATE' {} +
```

Aucune sortie attendue.

```bash
./gradlew :app:dependencies --configuration debugRuntimeClasspath \
  | grep -Ei 'play-services|firebase|crashlytics|analytics|okhttp|retrofit'
```

Aucune sortie attendue (aucun SDK réseau, publicitaire ou analytique).

Pour un APK release déjà installé :

```bash
adb shell pm path dev.spitzerl.prisme
adb pull <chemin-retourné> /tmp/opencode/prisme-base.apk
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions /tmp/opencode/prisme-base.apk
```

### 2. Permissions à l'exécution

1. Désinstaller l'application (`adb uninstall dev.spitzerl.prisme.dev`), la réinstaller et la lancer : aucune permission ne doit être demandée au lancement.
2. Ouvrir la caméra : seule `CAMERA` est demandée.
3. Enregistrer une vidéo avec son : `RECORD_AUDIO` est demandée à ce moment-là.
4. Activer le mode expert : aucune demande de localisation.
5. Activer l'option position : `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` est demandée à ce moment-là.
6. Refuser chaque permission : la fonction correspondante doit être indisponible sans plantage, et aucune autre fonction ne doit demander cette permission.

```bash
adb shell dumpsys package dev.spitzerl.prisme.dev \
  | grep -iE 'CAMERA|RECORD_AUDIO|LOCATION|INTERNET'
```

Aucune permission `INTERNET` ne doit apparaître.

### 3. Photos : inspection des métadonnées

```bash
adb shell ls -l /sdcard/Pictures/Prisme/
adb pull /sdcard/Pictures/Prisme/ /tmp/opencode/prisme-photos/
exiftool -a -G1 -s /tmp/opencode/prisme-photos/<fichier>.jpg
exiftool -gps:all -a -G1 /tmp/opencode/prisme-photos/<fichier>.jpg
```

- **Mode strict** : aucun groupe EXIF, GPS, XMP, commentaire ni miniature ne doit contenir de donnée. Les champs `File:*` et `System:*` affichés par exiftool décrivent le fichier sur le disque (taille, date de téléchargement après `adb pull`) et ne sont pas embarqués dans l'image.
- **Orientation** : `exiftool -Orientation -n <fichier>.jpg` ne doit renvoyer aucune valeur ou `1`, et l'image doit s'afficher droite dans une visionneuse neutre (pas seulement dans Prisme).
- **Miniatures** :

  ```bash
  exiftool -ThumbnailImage -PreviewImage -b /tmp/opencode/prisme-photos/<fichier>.jpg | wc -c
  ```

  Attendu : `0`.
- **Mode expert sans position** : les métadonnées EXIF réapparaissent, sans GPS.
- **Mode expert avec position** : les coordonnées GPS sont présentes.
- **Copie de l'éditeur** : appliquer un filtre et enregistrer une copie ; vérifier que la copie ne contient aucune métadonnée (elle est toujours réencodée sans EXIF, quel que soit le mode) et que l'original est inchangé.

### 4. Vidéos : ce qui reste en v0.1

```bash
adb shell ls -l /sdcard/Movies/Prisme/
adb pull /sdcard/Movies/Prisme/ /tmp/opencode/prisme-videos/
ffprobe -v error -show_entries format_tags:stream_tags -of default=nw=1 \
  /tmp/opencode/prisme-videos/<fichier>.mp4
ffprobe -v error -show_format -show_streams -of json \
  /tmp/opencode/prisme-videos/<fichier>.mp4
```

En v0.1, la présence de tags est attendue (par exemple `creation_time`, indications logicielles ou d'appareil, selon le pipeline d'encodage) : c'est la limite connue. Relever ce qui est présent avant de partager une vidéo sensible.

### 5. Test en mode avion

1. Activer le mode avion (Wi-Fi et données mobiles coupés).
2. Effacer les données de l'application ou la réinstaller, puis la lancer.
3. Dérouler le parcours complet : capture photo en mode strict, vidéo avec son, filtre puis copie, modification de réglages, bascule en mode expert, retour en mode strict.
4. Vérifier qu'aucune étape n'exige le réseau, n'affiche d'erreur réseau ni ne demande de compte ou de connexion.

Le mode avion confirme que l'application fonctionne hors ligne et qu'aucune fonction n'en dépend. La preuve structurelle de l'absence de réseau reste l'absence de permission `INTERNET` dans le manifeste fusionné : sans elle, Android refuse les sockets réseau à l'application.

### 6. Sauvegarde désactivée

```bash
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump xmltree \
  app/build/outputs/apk/debug/app-debug.apk --file AndroidManifest.xml \
  | grep -Ei 'allowBackup|fullBackupContent|dataExtractionRules'
```

Attendu : `allowBackup` à `false` (valeur `0x0`), `fullBackupContent` à `false`, et `dataExtractionRules` pointant vers `@xml/data_extraction_rules`. Vérifier aussi dans `app/src/main/res/xml/data_extraction_rules.xml` que `cloud-backup` et `device-transfer` excluent la racine.

### 7. Partage (contrôle de l'aval)

Partager une photo stricte vers une autre application, puis inspecter le fichier reçu avec `exiftool` : les métadonnées éventuellement présentes à l'arrivée proviennent de l'application destinataire ou du ré-encodage, pas de Prisme.

## À vérifier sur le build final v0.1

- Les quatre permissions effectivement déclarées et l'absence de `INTERNET` dans le manifeste fusionné.
- Le moment réel des demandes de permission (caméra, micro, localisation).
- L'absence de balises EXIF, GPS, XMP, commentaires et miniatures sur une photo produite dans chaque mode, ainsi que sur les copies de l'éditeur.
- Le contenu réel des conteneurs vidéo avec `ffprobe`.
- La présence éventuelle de prévisualisations intégrées ou de métadonnées HDR dans les fichiers réellement produits.
