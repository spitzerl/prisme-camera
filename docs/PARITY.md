# Registre de parité — Prisme et Pixel Camera (Pixel 9)

Ce registre décrit ce que Prisme prend en charge, prévoit ou exclut par rapport à Pixel Camera sur Google Pixel 9. Il sert de référence pour l'interface, la documentation et les décisions de périmètre.

- **Prisme** : version 0.1.0 (`dev.spitzerl.prisme`), en développement.
- **Appareil de référence** : Google Pixel 9, unique appareil Tier 1 visé par la v1. Les autres Pixel sont prévus plus tard et ne sont pas couverts par ce registre.
- **Comparaison** : Pixel Camera tel qu'il fonctionne généralement sur Pixel 9. Le comportement exact varie selon la version de Pixel Camera, la version d'Android/GrapheneOS et les réglages ; les descriptions ci-dessous sont indicatives et non contractuelles.

## Statuts

| Statut | Signification |
|---|---|
| **Implémenté en v0.1** | Présent dans le code de la v0.1 et couvert par le build et les tests disponibles. La validation matérielle sur Pixel 9 sous GrapheneOS reste à effectuer avant de qualifier la v0.1 de publiée (voir « Comment maintenir ce registre »). |
| **Planifié** | Envisagé après la v0.1, sans engagement de date ni de livraison. |
| **Non prévu** | Hors du périmètre du projet. |
| **Dépend de l'OS** | Ne dépend pas uniquement de Prisme : le comportement est fixé par Android/GrapheneOS, l'application photo par défaut ou le matériel. |

## Principes de périmètre

- **Un réglage n'est exposé que s'il produit un effet réel.** Aucune option factice, aucune entrée « à venir » dans l'interface. Une fonction au statut `Planifié` n'apparaît pas dans les réglages tant qu'elle n'est pas opérationnelle.
- **Pas de réseau, pas de Play Services, pas d'analytics, pas de compte.** L'application ne déclare pas la permission `INTERNET`.
- **Pixel 9 d'abord.** Capteurs concernés : grand-angle 50 MP, ultra grand-angle 48 MP avec mise au point macro, avant 10,5 MP. Le Pixel 9 n'a pas de téléobjectif.
- **Zoom.** Paliers de qualité optique 0,5x (ultra grand-angle), 1x (grand-angle) et 2x (recadrage du capteur principal). Pixel Camera va au-delà avec le Super Res Zoom (jusqu'à 8x). **Prisme n'implémente pas le Super Res Zoom et ne revendique pas de qualité équivalente au-delà de 2x.**
- **Fonctions Google, cloud ou compte hors périmètre.** Add Me, Best Take, Magic Editor, Video Boost, Zoom Enhance, Frequent Faces, Lens et la sauvegarde cloud sont explicitement exclus (voir la section dédiée).
- **Raccourcis système.** Le double-appui sur le bouton d'alimentation, le raccourci de l'écran de verrouillage et les intents de capture média dépendent de l'OS et de l'application photo par défaut : un APK tiers ne peut pas se les approprier.

## Photo

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Prise de photo | Prise de vue principale avec traitement automatique (fusion multi-images, HDR+). | Implémenté en v0.1 | Capture via CameraX. Pas de fusion multi-images ni de HDR computationnel en v0.1. |
| Paliers de zoom 0,5x / 1x / 2x (+ 5x numérique) | 0,5x (ultra grand-angle 48 MP), 1x (grand-angle 50 MP), 2x (qualité optique par recadrage du grand-angle, pas de téléobjectif). | Implémenté en v0.1 | Préréglages 0,5x / 1x / 2x et 5x numérique si la plage de zoom exposée par la caméra le permet, plus pincement. Disponibles en photo et avant enregistrement vidéo. |
| Super Res Zoom (au-delà de 2x, jusqu'à 8x) | Zoom numérique assisté par calcul, jusqu'à 8x selon la version et les conditions. | Non prévu | Algorithme propriétaire ; Prisme ne l'implémente pas et ne promet pas de qualité équivalente au-delà de 2x. |
| HDR+ / HDR automatique | Fusion multi-images pour étendre la plage dynamique. | Planifié | Fonction computationnelle avancée ; roadmap non garantie, pas en v0.1. |
| Mode Nuit (Night Sight) | Expositions longues et fusion pour les scènes sombres. | Planifié | Roadmap non garantie, pas en v0.1. |
| RAW / DNG | Capture RAW ou JPEG+RAW selon les réglages avancés et la version. | Planifié | Roadmap non garantie. Un DNG contient des métadonnées riches (dont une prévisualisation) : politique dédiée requise avant prise en charge. |
| Ultra HDR | JPEG HDR avec gain map sur les versions récentes. | Planifié | Roadmap non garantie. Les métadonnées techniques du gain map devront être conservées même en mode strict. |
| Mode 50 MP | Capture pleine résolution 50 MP sur le grand-angle, selon version et réglages. | Planifié | Roadmap non garantie, pas en v0.1. |
| Mode Portrait | Flou d'arrière-plan et traitements associés. | Planifié | Roadmap non garantie, pas en v0.1. |
| Panorama | Guidage de balayage et assemblage. | Planifié | Roadmap non garantie, pas en v0.1. |
| Photo animée (Motion Photo) | Enregistre un court instant autour de la photo, exploité notamment par Google Photos. | Planifié | Roadmap non garantie ; format et lecture liés à l'écosystème Google. |
| Mise au point proche (macro) | Mise au point rapprochée permise par l'ultra grand-angle à mise au point macro, avec bascule automatique généralement. | Dépend de l'OS | Aucune bascule macro dédiée dans le périmètre v0.1. Le comportement dépend du capteur et de la mise au point exposée par CameraX/Camera2 ; à vérifier sur Pixel 9. |
| Flash | Flash automatique, activé ou désactivé. | Implémenté en v0.1 | Commande du flash pour la photo. |
| Minuteur | Retardateur avant déclenchement. | Implémenté en v0.1 | Réglage du minuteur photo. |
| Grille | Grille de composition affichable dans le viseur. | Implémenté en v0.1 | Grille dans le viseur. |
| Filtres et retouche | Pas de filtres intégrés comparables à notre connaissance ; retouches via Google Photos ou une application tierce. | Implémenté en v0.1 | Six ambiances, intensité réglable, filtre de capture et atelier non destructif (dernière photo ou photo choisie via le Photo Picker) qui enregistre une copie. L'original n'est pas modifié ; la copie est toujours réencodée sans métadonnées. Rendu CPU en v0.1, pas de filtre en direct dans le viseur. |

## Vidéo

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Enregistrement vidéo | Capture vidéo avec stabilisation et traitement automatiques selon la version. | Implémenté en v0.1 | Capture vidéo via CameraX en Full HD ou 4K (cadence standard). **La suppression des métadonnées vidéo n'est pas implémentée en v0.1** (voir Confidentialité). |
| Vidéo avec son | Enregistre l'audio avec la vidéo. | Implémenté en v0.1 | La permission `RECORD_AUDIO` n'est demandée que pour une vidéo avec son. |
| Zoom vidéo 0,5x / 1x / 2x | Paliers de zoom pendant l'enregistrement (jusqu'à 8x avec Super Res Zoom selon la version). | Implémenté en v0.1 | Paliers 0,5x / 1x / 2x (+ 5x numérique) avant l'enregistrement et zoom par pincement ; pas de Super Res Zoom. Les paliers sont masqués pendant l'enregistrement. |
| 4K à 60 i/s | Option 4K 60 i/s selon version et réglages. | Planifié | Roadmap non garantie, pas en v0.1. |
| Ralenti | Modes ralenti à cadence élevée selon la version. | Planifié | Roadmap non garantie, pas en v0.1. |
| Vidéo basse lumière (Night Sight vidéo) | Traitement basse lumière en vidéo sur les versions récentes, selon le modèle. | Planifié | Roadmap non garantie, pas en v0.1. |

## Confidentialité

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Réseau (`INTERNET`) | Pixel Camera appartient à l'écosystème Google ; certaines fonctions (sauvegarde, Lens, traitements cloud) passent par le réseau. | Implémenté en v0.1 | Aucune permission `INTERNET` déclarée. Vérifiable dans le manifeste fusionné (voir `docs/PRIVACY.md`). |
| Compte, Play Services, analytics | Intégré à l'écosystème Google (compte, Play Services). | Implémenté en v0.1 | Aucun compte, aucun Play Services, aucun analytics. |
| Mode de métadonnées strict (défaut) | Conserve des métadonnées photo riches (EXIF, modèle, réglages) ; ajoute la position si la géolocalisation est active. | Implémenté en v0.1 | Par défaut : la photo est réencodée sans EXIF, GPS, XMP, commentaire ni miniature ; l'orientation est intégrée aux pixels. |
| Mode expert (métadonnées conservées) | Pas d'équivalent direct : pas de bascule « tout supprimer / tout conserver » à notre connaissance. | Implémenté en v0.1 | Opt-in explicite dans les réglages. Sans filtre, le JPEG brut de la caméra est conservé (EXIF techniques potentiellement sensibles). Avec un filtre appliqué, l'image est réencodée et nettoyée. |
| Géolocalisation des photos | Ajoute la position si la permission de localisation est accordée et l'option activée (selon la version). | Implémenté en v0.1 | Uniquement en mode expert **et** avec l'option position activée ; `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` demandées seulement à ce moment-là. Prisme utilise une position récente ou demande un point unique au moment de la capture ; aucun suivi continu. Validation GPS réelle à faire sur Pixel 9. |
| Suppression des métadonnées vidéo | Pas de suppression à l'export à notre connaissance. | Planifié | **Non implémenté en v0.1** : les vidéos peuvent conserver des métadonnées de conteneur ou de flux. Ne pas présenter les vidéos comme sans métadonnées. |
| Métadonnées techniques DNG / Ultra HDR | DNG et Ultra HDR conservent les métadonnées nécessaires au rendu (gain map, etc.). | Planifié | Non pris en charge en v0.1 ; la politique devra préciser quelles métadonnées techniques sont conservées en mode strict. |
| Sauvegarde cloud | Sauvegarde possible via Google Photos (compte Google, cloud). | Non prévu | Prisme écrit uniquement en local (MediaStore) ; sauvegarde Android désactivée (`allowBackup="false"`). |

## Interface et raccourcis

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Interface Material 3 Expressive | Interface de l'appareil photo Pixel, cohérente avec Android/Material You. | Implémenté en v0.1 | Thème Material 3 Expressive, couleurs dynamiques, réglages et atelier. Interface en français, portrait fixe. |
| Réglages de l'application | Réglages photo et vidéo intégrés à Pixel Camera. | Implémenté en v0.1 | Seuls les réglages qui ont un effet réel sont affichés. |
| Double-appui sur le bouton d'alimentation | Raccourci système qui ouvre l'application photo par défaut ; Pixel Camera l'est sur un Pixel configuré par défaut. | Dépend de l'OS | Un APK tiers ne peut pas installer ce raccourci lui-même. Le comportement dépend d'Android/GrapheneOS et de l'application photo par défaut ; la possibilité de définir Prisme par défaut (si l'OS l'offre) est à vérifier sur l'appareil. |
| Raccourci caméra de l'écran de verrouillage | Ouvre l'application photo depuis l'écran de verrouillage, selon l'OS. | Dépend de l'OS | Même limite : dépend du système et de l'application photo par défaut ; Prisme ne contrôle pas ce raccourci. |
| Intents de capture média (`ACTION_IMAGE_CAPTURE`, `ACTION_VIDEO_CAPTURE`) | Application photo système ciblée par défaut par les applications tierces ; Pixel Camera gère ces intents. | Dépend de l'OS | Prisme ne déclare pas ces intents en v0.1 ; le comportement dépend de l'OS et de l'application photo par défaut. Prise en charge non garantie. |

## Fonctions hors périmètre

Les fonctions suivantes sont **non prévues**. Elles reposent sur des services, comptes, modèles propriétaires ou traitements Google, ou sont hors de portée d'une application locale sans réseau ni Play Services.

| Fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Add Me | Insère le photographe dans une photo de groupe à partir de plusieurs prises de vue ; repose sur l'écosystème Google. | Non prévu | Fonction Google/cloud. |
| Best Take | Compose une photo à partir d'une rafale en choisissant les expressions ; dépend de Google Photos. | Non prévu | Écosystème Google Photos et compte. |
| Magic Editor | Retouche générative dans Google Photos (traitement Google, local ou cloud selon la fonction et la version). | Non prévu | Fonction Google propriétaire. |
| Video Boost | Traitement vidéo dans le cloud (HDR+, stabilisation, etc.). | Non prévu | Nécessite un compte Google et le cloud. |
| Zoom Enhance | Amélioration du zoom par IA générative dans Google Photos, selon version et appareil. | Non prévu | Fonction Google propriétaire. |
| Frequent Faces | Mémorise les visages fréquents pour améliorer les suggestions, dans l'écosystème Google Photos. | Non prévu | Reconnaissance faciale et profil Google. |
| Google Lens | Recherche visuelle, traduction, reconnaissance de texte via Google. | Non prévu | Service Google. |
| Sauvegarde cloud (Google Photos) | Sauvegarde des photos et vidéos sur un compte Google. | Non prévu | Voir aussi Confidentialité. |
| Autres retouches Google (Top Shot, Photo Unblur, Audio Magic Eraser, etc.) | Fonctions Google Photos / Tensor, selon version et disponibilité. | Non prévu | Exclues pour les mêmes raisons ; ne pas les exposer dans l'interface. |

## Comment maintenir ce registre

### Version de référence à figer

| Élément | Référence |
|---|---|
| Prisme | 0.1.0, `versionCode` 1, `dev.spitzerl.prisme` |
| Appareil | Google Pixel 9 |
| OS | À valider : GrapheneOS sur Pixel 9 — build à renseigner |
| Pixel Camera | version installée sur l'appareil de référence — à renseigner |
| Date du relevé | à renseigner à la validation matérielle de la v0.1 |

Tant que la v0.1 n'est pas validée sur un Pixel 9 réel, les champs « à renseigner » restent vides : ne pas inventer de numéro de version. La version figée servira de référence à toutes les comparaisons jusqu'à la prochaine mise à jour du registre.

### Règles de mise à jour

- Décrire l'état du code fusionné sur `main` pour la version indiquée, jamais une intention.
- Le statut « Implémenté en v0.1 » décrit le code fusionné et testé sur les environnements de développement (tests JVM, lint, émulateur). La mention « Validé Pixel 9 » ne s'ajoute qu'après un test sur Pixel 9 sous GrapheneOS avec la build figée, en citant la date et le résultat dans la PR.
- Une fonction non implémentée reste `Planifié` ou `Non prévu`, et n'est pas exposée dans l'interface.
- Le comportement Pixel Camera est indicatif : le revérifier sur la version figée avant toute modification de cette colonne.
- En cas de doute sur une fonction Google, cloud ou compte, la classer dans « Fonctions hors périmètre » plutôt qu'en `Planifié`.
- Toute modification de permission, de métadonnées ou de stockage met à jour `docs/PRIVACY.md` dans la même PR.
- À chaque nouvelle version de Pixel Camera ou de GrapheneOS, et à chaque release de Prisme, relire les lignes `Planifié` sans les promouvoir sans décision explicite.

### Checklist de pull request

À copier dans la description de la PR :

- [ ] Les lignes ajoutées, modifiées ou supprimées ont un statut exact.
- [ ] Toute nouvelle ligne « Implémenté en v0.1 » (ou disponible dans une version) a été testée sur Pixel 9 sous GrapheneOS ; le résultat est cité dans la PR.
- [ ] Aucun réglage sans effet n'est exposé ; aucune fonction `Planifié` n'apparaît comme disponible dans l'interface ou les chaînes.
- [ ] Aucune revendication de Super Res Zoom ni de parité avec une fonction Google/cloud.
- [ ] Les limites de confidentialité connues (notamment les métadonnées vidéo) sont toujours mentionnées.
- [ ] `docs/PRIVACY.md` est à jour si les permissions, les métadonnées, le stockage ou les flux de données changent.
- [ ] La version de référence et la date du relevé sont mises à jour si Pixel Camera ou GrapheneOS a changé.
