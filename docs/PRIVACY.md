# Confidentialité et modèle de menace

Document de référence pour **Prisme 0.3.0** (`dev.spitzerl.prisme`). Il décrit les données que l'application traite, où elles vont, ce qu'elle protège et ce qu'elle ne protège pas encore.

> **Périmètre.** Prisme 0.3 est en développement. Ce document fixe la politique et les garanties visées ; les points non implémentés sont signalés explicitement (« non couvert »). Les commandes de la section « Vérifier soi-même » permettent de contrôler le build publié.

## En bref

| Sujet | Politique v0.2 |
|---|---|
| Réseau | Aucune permission `INTERNET` ni `ACCESS_NETWORK_STATE` ; aucun Play Services, analytics, publicité ni compte. |
| Stockage | Local, via MediaStore : `Pictures/Prisme` (photos) et `Movies/Prisme` (vidéos). |
| Permissions | `CAMERA` ; `RECORD_AUDIO` uniquement pour la vidéo avec son ; `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` uniquement en mode Expert avec l'option position activée. |
| Métadonnées photo | Mode Strict par défaut : réencodage sans EXIF/GPS/XMP/commentaire/miniature, orientation intégrée aux pixels. Mode Expert : JPEG brut conservé en 4:3 et 16:9, sauf selfie inversé ou recadrage 1:1 qui réencodent sans EXIF. |
| Métadonnées vidéo | **Non supprimées en v0.2** : limite connue. |
| Galerie | Lecture seule, sans permission de bibliothèque média : elle lit les photos créées par Prisme dans l'installation courante. Aucune retouche, aucun filtre, aucun partage intégré. |
| Sauvegarde Android | Désactivée (`allowBackup="false"`, règles d'extraction excluant tout). |

## Modèle de menace

### Ce que Prisme cherche à empêcher

- **Exfiltration par l'application ou ses dépendances** : sans permission réseau, Android refuse les sockets à l'application. Aucun SDK réseau, publicitaire, analytics ou Play Services n'est intégré. Aucun compte.
- **Divulgation involontaire par les fichiers** : par défaut, les photos enregistrées ne contiennent plus de métadonnées EXIF, GPS, XMP, commentaires ni miniatures. L'orientation est appliquée aux pixels pour que l'image reste droite sans balise EXIF.
- **Collecte de localisation non consentie** : aucune permission de localisation n'est demandée en mode Strict. Elle ne l'est qu'après deux choix explicites : activer le mode Expert, puis activer l'option position.
- **Collecte par un tiers via l'écosystème** : pas de Play Services, pas d'identifiant publicitaire, pas de compte, pas de télémétrie.

### Ce que Prisme ne protège pas

- **Appareil compromis ou OS malveillant** : root, OS modifié, application espionne, service d'accessibilité ou accès physique à l'appareil déverrouillé.
- **Métadonnées vidéo** : non supprimées (voir ci-dessous).
- **Recadrage 1:1 en mode Expert** : le recadrage nécessite un réencodage ; la photo 1:1 obtenue ne contient pas les EXIF de la photo brute. C'est un effet de bord protecteur, pas une garantie générale du mode Expert.
- **Métadonnées ajoutées après coup** : lors d'un partage, l'application destinataire peut ajouter, conserver ou supprimer des métadonnées, recompresser le fichier, le renommer ou le stocker hors de l'appareil. Prisme ne contrôle rien après le partage.
- **Autres applications et sauvegardes tierces** : les fichiers de `Pictures/Prisme` et `Movies/Prisme` sont dans le stockage partagé. Toute application disposant de l'accès aux photos/vidéos (ou l'utilisateur via USB, MTP ou `adb`) peut les lire, les copier ou les synchroniser, y compris vers un cloud. `allowBackup="false"` protège les données privées de Prisme, pas les fichiers MediaStore.
- **Horodatages et noms de fichiers** : la date de modification et le nom du fichier restent visibles sur l'appareil et lors d'un transfert, même si le fichier ne contient plus de date EXIF.
- **Confidentialité au repos** : Prisme ne chiffre pas les fichiers enregistrés. Qui peut lire le stockage partagé peut lire les photos et vidéos.

## Flux de données

Tout reste sur l'appareil :

```text
Capteur / micro
  └─> CameraX (mémoire de l'application)
        ├─> Mode Strict : décodage, orientation, recadrage éventuel, réencodage sans EXIF
        │                 └─> MediaStore : Pictures/Prisme, Movies/Prisme
        └─> Mode Expert : JPEG brut conservé en 4:3 / 16:9, réencodé en 1:1 ou selfie inversé
                          (+ position si l'option est activée)
                          └─> MediaStore : Pictures/Prisme, Movies/Prisme

Galerie (lecture seule) ──> requête MediaStore limitée à Pictures/Prisme
Réglages ──> stockage privé de l'application (Jetpack DataStore)
Réseau   ──> aucun
```

- Aucune donnée n'est envoyée à Prisme, à Google ou à un tiers par l'application.
- Aucun serveur, aucun compte, aucun analytics, aucun identifiant publicitaire.
- Aucune connexion à une bibliothèque cloud.

## Permissions

| Permission | Demandée quand | Usage | Si elle est refusée |
|---|---|---|---|
| `android.permission.CAMERA` | Sur l'écran d'accueil de Prisme, après avoir touché « Autoriser l'appareil photo ». | Viseur, photo et vidéo. | Aucune photo ni vidéo ; Prisme reste sur l'écran d'accueil. |
| `android.permission.RECORD_AUDIO` | Au passage en mode Vidéo avec son activé, ou au premier enregistrement avec son. Jamais pour la photo. | Piste audio des vidéos avec son. | Le son de la vidéo est désactivé ; la vidéo reste possible sans audio. |
| `android.permission.ACCESS_FINE_LOCATION` et `ACCESS_COARSE_LOCATION` | Uniquement quand l'utilisateur active l'option de position, elle-même disponible seulement si le mode Expert est déjà activé. | Ajout des coordonnées GPS aux photos. | Les photos sont enregistrées sans position ; le mode Expert reste utilisable. |

Précisions :

- **Permissions attendues** : les quatre permissions fonctionnelles ci-dessus, plus la permission signature interne `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` ajoutée par AndroidX pour les receivers dynamiques (accordée uniquement aux applications signées avec la même clé). `ACCESS_NETWORK_STATE`, apportée transitivement par `media3-common`, est retirée dans le manifeste avec `tools:node="remove"`. Le manifeste fusionné ne doit contenir ni `INTERNET`, ni `ACCESS_NETWORK_STATE`, ni permission de stockage large.
- **Mode Strict** : aucune permission de localisation n'est demandée, même si l'utilisateur l'a accordée à Prisme dans le passé ; aucune position n'est collectée dans ce mode.
- **Position approximative** : si Android n'accorde que la position approximative, Prisme se contente de la précision accordée.
- **Révocation** : chaque permission peut être révoquée dans les réglages système à tout moment ; la révocation prend effet pour les fonctions concernées.

## Modes de métadonnées (photos)

### Mode Strict (défaut)

- La photo est décodée, orientée, recadrée si le format 1:1 est sélectionné, puis réencodée en JPEG sans EXIF.
- Supprime : EXIF (GPS, modèle d'appareil, date de prise de vue, réglages), XMP, commentaires et miniatures intégrées.
- Gère l'orientation : l'image est enregistrée droite sans dépendre d'une balise EXIF.
- N'ajoute aucune position et ne demande aucune permission de localisation.
- Ne s'applique pas rétroactivement aux fichiers déjà enregistrés.

### Mode Expert (opt-in)

- Activé uniquement par un choix explicite dans les réglages ; ce n'est pas le comportement par défaut.
- En **4:3** et **16:9**, sans position, le JPEG brut de CameraX est conservé tel quel : les EXIF techniques, la date, le modèle et la miniature éventuelle restent présents. Exception : avec l'option « Inverser les selfies » sur la caméra avant, l'effet miroir impose un réencodage sans EXIF.
- En **1:1**, le recadrage centré est appliqué aux pixels : la photo est réencodée sans EXIF, même en mode Expert.
- La position reste une sous-option distincte, désactivée par défaut. Elle n'ajoute des coordonnées GPS que si le mode Expert et l'option position sont tous deux activés. Si la photo est réencodée (1:1), les coordonnées sont ajoutées au fichier réencodé.
- Revenir en mode Strict n'efface pas les métadonnées des fichiers déjà enregistrés.

| Donnée | Strict (défaut) | Expert 4:3 / 16:9 | Expert 1:1 | Expert + position |
|---|---|---|---|---|
| EXIF (modèle, date, réglages) | Supprimé | Conservé | Supprimé par le recadrage | Conservé en 4:3 / 16:9 ; supprimé en 1:1 |
| GPS | Supprimé, jamais ajouté | Absent | Absent | Ajouté à la photo |
| XMP, commentaires, miniatures | Supprimés | Conservés | Supprimés | Conservés en 4:3 / 16:9 ; supprimés en 1:1 |
| Orientation | Image droite sans balise EXIF | Conservée | Image droite sans balise | Conservée ou intégrée aux pixels |
| Permission de localisation | Jamais demandée | Non demandée | Non demandée | Demandée à l'activation de l'option |

### Position : un point, pas un suivi

Quand l'option position est active et qu'une photo est prise, `AndroidLocationSource` :

1. vérifie les permissions fine et approximative ;
2. réutilise une dernière position connue de moins de 10 minutes si elle existe ;
3. sinon demande **une seule** position fraîche au fournisseur GPS ou réseau, avec un délai maximal de 2,5 secondes ;
4. en cas d'échec, enregistre la photo sans position.

Aucun écouteur continu n'est enregistré et aucun historique n'est conservé. La validation d'un fix GPS réel sur Pixel 9 reste à faire.

### Vidéos

En v0.2, **la suppression des métadonnées vidéo n'est pas implémentée** : le mode Strict/Expert ne s'applique qu'aux photos. Une vidéo enregistrée par Prisme peut contenir des métadonnées de conteneur ou de flux : date de création, indications logicielles ou d'appareil, paramètres d'encodage. Traiter toute vidéo comme potentiellement porteuse de métadonnées avant de la partager. La suppression est planifiée (voir `docs/PARITY.md`).

## Stockage et galerie

- **Photos** : MediaStore, collection Images, dossier relatif `Pictures/Prisme`, fichier `PRISME_yyyyMMdd_HHmmss.jpg`.
- **Vidéos** : MediaStore, collection Video, dossier relatif `Movies/Prisme`, fichier `PRISME_VIDEO_yyyyMMdd_HHmmss.mp4`.
- **Écriture** : via MediaStore, sans permission de stockage large.
- **Galerie** : la vignette en bas à gauche du viseur ouvre une feuille qui interroge MediaStore avec le filtre `RELATIVE_PATH LIKE 'Pictures/Prisme%'`. Sans permission `READ_MEDIA_IMAGES`, Android ne retourne que les fichiers créés par l'application courante. Après désinstallation/réinstallation, les anciennes photos restent dans `Pictures/Prisme` mais n'apparaissent plus dans la galerie de Prisme. Aucune suppression n'est proposée depuis la galerie.
- **Visionneuse** : le toucher d'une vignette ouvre un dialogue plein écran noir avec l'image en `ContentScale.Fit` et un bouton de fermeture. Aucune donnée n'est copiée ni exportée.
- **Réglages** : stockage privé de l'application (Jetpack DataStore), non partagé avec d'autres applications.
- **Cloud** : aucun. Prisme n'effectue aucune sauvegarde ni synchronisation distante.
- **Sauvegarde Android** : désactivée. Le manifeste déclare `allowBackup="false"` et `fullBackupContent="false"`, et `dataExtractionRules` exclut la racine pour `cloud-backup` et `device-transfer`. Contrepartie : une réinstallation perd les réglages. Cette exclusion ne couvre pas les fichiers déposés dans MediaStore.

## Ce qui n'est pas couvert en v0.2

- **Métadonnées vidéo** : non supprimées. Toute vidéo peut contenir une date, des indications logicielles ou d'appareil, des paramètres d'encodage. Inspecter la vidéo avec `ffprobe` avant de la partager.
- **Prévisualisations intégrées autres qu'EXIF** : en mode Strict, l'image est réencodée à partir des pixels, donc les miniatures et prévisualisations de la source ne sont pas recopiées. Les formats autres que JPEG ne sont pas pris en charge pour l'instant.
- **Gain maps HDR (Ultra HDR / ISO 21496-1, JPEG_R, XMP associé)** : non gérés. Si Prisme produit ou importe un jour des fichiers HDR, le gain map et ses métadonnées techniques devront être conservés même en mode Strict.
- **DNG / RAW** : non pris en charge. Un DNG est un TIFF riche en métadonnées, souvent avec prévisualisation intégrée : il exigera une politique dédiée.
- **Métadonnées du système de fichiers** : horodatages et noms de fichiers restent visibles localement et lors d'un transfert.
- **Fichiers déjà enregistrés** : un changement de mode ne nettoie pas les fichiers existants.
- **Partage et aval** : voir « Ce que Prisme ne protège pas ».
- **Sauvegardes et synchronisations tierces** : `allowBackup="false"` ne couvre pas une application tierce à laquelle l'utilisateur donne accès aux médias.

## Vérifier soi-même

Le package debug est `dev.spitzerl.prisme.dev` (suffixe `.dev`) ; le package release est `dev.spitzerl.prisme`. Adapter les commandes et le chemin des build-tools à la version installée.

### 1. Manifeste fusionné : aucune permission réseau

```bash
./gradlew :app:assembleDebug
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions \
  app/build/outputs/apk/debug/app-debug.apk
```

Attendu : `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION` et `ACCESS_COARSE_LOCATION`, plus la permission signature interne `dev.spitzerl.prisme.dev.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Aucune ligne ne doit mentionner `INTERNET` ou `ACCESS_NETWORK_STATE`. Toute autre permission est un écart à signaler.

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

### 2. Permissions à l'exécution

1. Désinstaller l'application (`adb uninstall dev.spitzerl.prisme.dev`), la réinstaller et la lancer : aucune permission système ne doit être demandée au lancement.
2. Toucher « Autoriser l'appareil photo » : seule `CAMERA` est demandée.
3. Passer en mode Vidéo avec son : `RECORD_AUDIO` est demandée à ce moment-là.
4. Activer le mode Expert : aucune demande de localisation.
5. Activer l'option position : `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` est demandée à ce moment-là.
6. Refuser chaque permission : la fonction correspondante doit être indisponible sans plantage.

```bash
adb shell dumpsys package dev.spitzerl.prisme.dev \
  | grep -iE 'CAMERA|RECORD_AUDIO|LOCATION|INTERNET'
```

Aucune permission réseau ne doit apparaître.

### 3. Photos : inspection des métadonnées

```bash
adb shell ls -l /sdcard/Pictures/Prisme/
adb pull /sdcard/Pictures/Prisme/ /tmp/opencode/prisme-photos/
exiftool -a -G1 -s /tmp/opencode/prisme-photos/<fichier>.jpg
exiftool -gps:all -a -G1 /tmp/opencode/prisme-photos/<fichier>.jpg
```

- **Mode Strict** : aucun groupe EXIF, GPS, XMP, commentaire ni miniature. Les champs `File:*`/`System:*` décrivent le fichier sur le disque et ne sont pas embarqués.
- **Format 1:1 en Strict** : dimensions carrées, image droite, 0 balise EXIF.
- **Mode Expert en 4:3 ou 16:9 sans position** : les EXIF techniques réapparaissent, sans GPS.
- **Mode Expert en 1:1** : la photo carrée est réencodée et ne contient pas d'EXIF.
- **Mode Expert avec position** : les coordonnées GPS sont présentes lorsque le fix a abouti.

### 4. Vidéos : ce qui reste en v0.2

```bash
adb shell ls -l /sdcard/Movies/Prisme/
adb pull /sdcard/Movies/Prisme/ /tmp/opencode/prisme-videos/
ffprobe -v error -show_entries format_tags:stream_tags -of default=nw=1 \
  /tmp/opencode/prisme-videos/<fichier>.mp4
```

La présence de tags (`creation_time`, etc.) est attendue : c'est la limite connue. Relever ce qui est présent avant de partager une vidéo sensible.

### 5. Galerie

- Après une photo, la vignette en bas à gauche affiche la photo.
- Toucher la vignette ouvre la feuille « Galerie » avec les photos de l'installation courante.
- Toucher une vignette ouvre la visionneuse plein écran ; aucun bouton de retouche, de filtre, de suppression ou de partage n'est présent.
- Aucune permission de stockage ou de bibliothèque média n'est demandée.

### 6. Mode avion et sauvegarde

1. Activer le mode avion, effacer les données de l'application, la relancer et dérouler photo, vidéo, formats, zoom et galerie : aucune étape ne doit exiger le réseau.
2. La preuve structurelle reste l'absence de permission réseau dans le manifeste fusionné.

```bash
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump xmltree \
  app/build/outputs/apk/debug/app-debug.apk --file AndroidManifest.xml \
  | grep -Ei 'allowBackup|fullBackupContent|dataExtractionRules'
```

Attendu : `allowBackup` à `false`, `fullBackupContent` à `false`, et `dataExtractionRules` pointant vers `@xml/data_extraction_rules`.

## À vérifier sur le build final

- Les quatre permissions fonctionnelles, la permission signature AndroidX et l'absence de toute permission réseau.
- Le moment réel des demandes de permission (caméra, micro, localisation).
- L'absence de balises EXIF, GPS, XMP, commentaires et miniatures sur une photo Strict en 4:3, 1:1 et 16:9.
- Le comportement Expert en 4:3 / 16:9 (EXIF conservés) et en 1:1 (réencodé).
- Le fix GPS réel en mode Expert + position sur Pixel 9.
- Le contenu réel des conteneurs vidéo avec `ffprobe`.
- La portée de la galerie après réinstallation (photos de l'installation courante uniquement).
