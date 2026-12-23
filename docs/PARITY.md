# Registre de parité — Prisme et Pixel Camera (Pixel 9)

Ce registre décrit ce que Prisme prend en charge, prévoit ou exclut par rapport à Pixel Camera sur Google Pixel 9. Il sert de référence pour l'interface, la documentation et les décisions de périmètre.

- **Prisme** : version 0.3.1 (`dev.spitzerl.prisme`), en développement.
- **Appareil de référence** : Google Pixel 9, unique appareil Tier 1 visé par la v1. Les autres Pixel sont prévus plus tard et ne sont pas couverts par ce registre.
- **Comparaison** : Pixel Camera tel qu'il fonctionne généralement sur Pixel 9. Le comportement exact varie selon la version de Pixel Camera, la version d'Android/GrapheneOS et les réglages ; les descriptions ci-dessous sont indicatives et non contractuelles.

## Statuts

| Statut | Signification |
|---|---|
| **Implémenté en v0.2** | Présent dans le code de la v0.2 et couvert par le build, les tests unitaires et les vérifications émulateur disponibles. La validation matérielle sur Pixel 9 sous GrapheneOS reste à effectuer. |
| **Planifié** | Envisagé après la v0.2, sans engagement de date ni de livraison. |
| **Non prévu** | Hors du périmètre du projet. |
| **Dépend de l'OS** | Ne dépend pas uniquement de Prisme : le comportement est fixé par Android/GrapheneOS, l'application photo par défaut ou le matériel. |

## Principes de périmètre

- **Un réglage n'est exposé que s'il produit un effet réel.** Aucune option factice, aucune entrée « à venir » dans l'interface. Une fonction au statut `Planifié` n'apparaît pas dans les réglages tant qu'elle n'est pas opérationnelle.
- **Pas de réseau, pas de Play Services, pas d'analytics, pas de compte.** L'application ne déclare ni `INTERNET` ni `ACCESS_NETWORK_STATE`.
- **Pixel 9 d'abord.** Capteurs concernés : grand-angle 50 MP, ultra grand-angle 48 MP avec mise au point macro, avant 10,5 MP. Le Pixel 9 n'a pas de téléobjectif.
- **Zoom.** Paliers de qualité optique 0,5x (ultra grand-angle), 1x (grand-angle) et 2x (recadrage du capteur principal). Pixel Camera va au-delà avec le Super Res Zoom. **Prisme n'implémente pas le Super Res Zoom et ne revendique pas de qualité équivalente au-delà de 2x.**
- **Périmètre v0.2 volontairement réduit.** Les filtres, l'atelier de retouche et le Photo Picker ont été retirés. La galerie est en lecture seule.
- **Fonctions Google, cloud ou compte hors périmètre.** Add Me, Best Take, Magic Editor, Video Boost, Zoom Enhance, Frequent Faces, Lens et la sauvegarde cloud sont explicitement exclus.
- **Raccourcis système.** Le double-appui sur le bouton d'alimentation, le raccourci de l'écran de verrouillage et les intents de capture média dépendent de l'OS : un APK tiers ne peut pas se les approprier.

## Photo

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Prise de photo | Prise de vue principale avec traitement automatique (fusion multi-images, HDR+). | Implémenté en v0.2 | Capture via CameraX. Pas de fusion multi-images ni de HDR computationnel. |
| Format 4:3 | Format par défaut, pleine résolution du capteur. | Implémenté en v0.2 | Viseur 3:4 entouré de bandes noires haut et bas, commandes dans les bandes. Photo 4:3. |
| Format 1:1 | Recadrage carré selon la version. | Implémenté en v0.2 | Viseur carré centré avec bandes noires. La photo est recadrée au centre après orientation. En mode Expert, ce recadrage impose un réencodage sans EXIF. |
| Format 16:9 | Format vidéo/cinéma. | Implémenté en v0.2 | Viseur 9:16 pleine largeur ; les commandes recouvrent le bas de l'image sur un dégradé. Photo 16:9. |
| Mise au point au toucher | Oui. | Implémenté en v0.2 | AF/AE/AWB sur le point touché, avec anneau visuel. |
| Paliers de zoom 0,5x / 1x / 2x (+ 5x numérique) | 0,5x (ultra grand-angle 48 MP), 1x (grand-angle 50 MP), 2x (qualité optique par recadrage du grand-angle, pas de téléobjectif). | Implémenté en v0.2 | Paliers logiques CameraX selon la plage exposée, plus pincement. |
| Réglage précis du zoom | Curseur/arc de zoom de Pixel Camera. | Implémenté en v0.2 | Appui long sur un palier puis glissement horizontal : demi-cercle gradué, échelle logarithmique, valeur courante, bornes min/max. |
| Super Res Zoom (au-delà de 2x, jusqu'à 8x) | Zoom numérique assisté par calcul, jusqu'à 8x selon la version et les conditions. | Non prévu | Algorithme propriétaire ; Prisme ne l'implémente pas et ne promet pas de qualité équivalente au-delà de 2x. |
| HDR+ / HDR automatique | Fusion multi-images pour étendre la plage dynamique. | Planifié | Fonction computationnelle avancée ; roadmap non garantie. |
| Mode Nuit (Night Sight) | Expositions longues et fusion pour les scènes sombres. | Planifié | Roadmap non garantie. Dépend de l'extension Nuit fournie sur Pixel et de sa validation sur GrapheneOS. |
| RAW / DNG | Capture RAW ou JPEG+RAW selon les réglages avancés et la version. | Planifié | Roadmap non garantie. Un DNG contient des métadonnées riches : politique dédiée requise avant prise en charge. |
| Ultra HDR | JPEG HDR avec gain map sur les versions récentes. | Planifié | Roadmap non garantie. Les métadonnées techniques du gain map devront être conservées même en mode strict. |
| Mode 50 MP | Capture pleine résolution 50 MP sur le grand-angle, selon version et réglages. | Planifié | Roadmap non garantie. |
| Mode Portrait | Flou d'arrière-plan et traitements associés. | Planifié | Roadmap non garantie. |
| Panorama | Guidage de balayage et assemblage. | Planifié | Roadmap non garantie. |
| Photo animée (Motion Photo) | Enregistre un court instant autour de la photo, exploité notamment par Google Photos. | Non prévu | Format et lecture liés à l'écosystème Google. |
| Mise au point proche (macro) | Mise au point rapprochée permise par l'ultra grand-angle à mise au point macro, avec bascule automatique généralement. | Dépend de l'OS | Pas de mode Macro dédié : CameraX utilise l'objectif logique arrière et le HAL choisit l'ultra grand-angle à mise au point proche quand l'appareil le propose (Pixels notamment). Sur un appareil sans capteur macro, la bascule n'a simplement pas lieu. |
| Flash | Flash automatique, activé ou désactivé. | Implémenté en v0.2 | Commande du flash pour la photo, dans l'en-tête du viseur. |
| Minuteur | Retardateur avant déclenchement. | Implémenté en v0.2 | 3 s ou 10 s, dans l'en-tête du viseur. |
| Grille | Grille de composition affichable dans le viseur. | Implémenté en v0.2 | Repères des tiers dans le cadre de l'image. |

## Vidéo

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Enregistrement vidéo | Capture vidéo avec stabilisation et traitement automatiques selon la version. | Implémenté en v0.2 | Capture CameraX en Full HD ou 4K (cadence standard), viseur 16:9. **La suppression des métadonnées vidéo n'est pas implémentée.** |
| Vidéo avec son | Enregistre l'audio avec la vidéo. | Implémenté en v0.2 | La permission `RECORD_AUDIO` n'est demandée que pour une vidéo avec son ; bouton micro dans l'en-tête. |
| Zoom vidéo | Paliers et pincement pendant l'enregistrement. | Implémenté en v0.2 | Paliers et réglage précis disponibles avant et pendant l'enregistrement ; pas de Super Res Zoom. |
| 4K à 60 i/s | Option 4K 60 i/s selon version et réglages. | Planifié | Roadmap non garantie. |
| Ralenti | Modes ralenti à cadence élevée selon la version. | Planifié | Roadmap non garantie. |
| Vidéo basse lumière (Night Sight vidéo) | Traitement basse lumière en vidéo sur les versions récentes, selon le modèle. | Planifié | Roadmap non garantie. |

## Galerie

| Fonction | Pixel Camera / Google Photos | Prisme | Note |
|---|---|---|---|
| Accès à la dernière photo | Vignette en bas du viseur ouvrant la galerie. | Implémenté en v0.2 | Vignette circulaire en bas à gauche ; icône si aucune photo. |
| Mini-galerie des photos prises | Galerie complète Google Photos. | Implémenté en v0.2 | Feuille « Galerie » en lecture seule : grille de vignettes des photos créées par Prisme, visionneuse plein écran au toucher. |
| Retouche et filtres | Nombreuses retouches Google Photos. | Non prévu | Retirés en v0.2 pour garder une caméra simple. |
| Partage intégré | Partage vers les applications et le cloud. | Non prévu | Prisme reste local ; aucun partage intégré. |
| Photos des installations précédentes | Bibliothèque persistante. | Dépend de l'OS | Sans permission de bibliothèque média, la galerie ne voit que les fichiers créés par l'installation courante. Les fichiers restent dans `Pictures/Prisme`. |

## Confidentialité

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Réseau (`INTERNET`) | Pixel Camera appartient à l'écosystème Google ; certaines fonctions passent par le réseau. | Implémenté en v0.2 | Aucune permission `INTERNET` ni `ACCESS_NETWORK_STATE` déclarée. |
| Compte, Play Services, analytics | Intégré à l'écosystème Google. | Implémenté en v0.2 | Aucun compte, aucun Play Services, aucun analytics. |
| Mode de métadonnées strict (défaut) | Conserve des métadonnées photo riches ; ajoute la position si la géolocalisation est active. | Implémenté en v0.2 | La photo est décodée, orientée, recadrée si besoin, puis réencodée sans EXIF, GPS, XMP, commentaire ni miniature ; l'orientation est intégrée aux pixels. |
| Mode expert (métadonnées conservées) | Pas d'équivalent direct. | Implémenté en v0.2 | Opt-in explicite. En 4:3 ou 16:9, le JPEG brut de la caméra est conservé (EXIF techniques potentiellement sensibles). En 1:1, le recadrage réencode la photo sans EXIF. |
| Géolocalisation des photos | Ajoute la position si la permission est accordée et l'option activée. | Implémenté en v0.2 | Uniquement en mode expert **et** avec l'option position activée ; permissions demandées à ce moment-là. Position récente ou point unique à la capture (délai maximal 2,5 s), sans suivi continu. Validation GPS réelle à faire sur Pixel 9. |
| Suppression des métadonnées vidéo | Pas de suppression à l'export à notre connaissance. | Planifié | **Non implémenté en v0.2** : les vidéos peuvent conserver date, logiciel, paramètres d'encodage, etc. |
| Métadonnées techniques DNG / Ultra HDR | DNG et Ultra HDR conservent les métadonnées nécessaires au rendu. | Planifié | Non pris en charge en v0.2. |
| Sauvegarde cloud | Sauvegarde possible via Google Photos. | Non prévu | Prisme écrit uniquement en local (MediaStore) ; sauvegarde Android désactivée (`allowBackup="false"`). |

## Interface et raccourcis

| Réglage / fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Interface Material 3 Expressive | Interface de l'appareil photo Pixel, cohérente avec Android/Material You. | Implémenté en v0.2 | Thème Material 3 Expressive, couleurs dynamiques, en-tête limité à paramètres, flash, minuteur et format ; modes `Photo · Vidéo`. Interface en français, portrait fixe. |
| Réglages de l'application | Réglages photo et vidéo intégrés à Pixel Camera. | Implémenté en v0.2 | Format photo, grille, minuteur, flash, son de l'obturateur, qualité vidéo, son vidéo, métadonnées, position, apparence. Aucun réglage sans effet. |
| Double-appui sur le bouton d'alimentation | Raccourci système vers l'application photo par défaut. | Dépend de l'OS | Un APK tiers ne peut pas installer ce raccourci lui-même. |
| Raccourci caméra de l'écran de verrouillage | Ouvre l'application photo depuis l'écran de verrouillage, selon l'OS. | Dépend de l'OS | Dépend du système et de l'application photo par défaut. |
| Intents de capture média (`ACTION_IMAGE_CAPTURE`, `ACTION_VIDEO_CAPTURE`) | Application photo système ciblée par défaut par les applications tierces. | Dépend de l'OS | Prisme ne déclare pas ces intents ; le comportement dépend de l'OS. |

## Fonctions hors périmètre

Les fonctions suivantes sont **non prévues**. Elles reposent sur des services, comptes, modèles propriétaires ou traitements Google, ou sont hors de portée d'une application locale sans réseau ni Play Services.

| Fonction | Pixel Camera (Pixel 9) | Prisme | Note |
|---|---|---|---|
| Add Me | Insère le photographe dans une photo de groupe à partir de plusieurs prises de vue. | Non prévu | Fonction Google/cloud. |
| Best Take | Compose une photo à partir d'une rafale en choisissant les expressions. | Non prévu | Écosystème Google Photos et compte. |
| Magic Editor | Retouche générative dans Google Photos. | Non prévu | Fonction Google propriétaire. |
| Video Boost | Traitement vidéo dans le cloud. | Non prévu | Nécessite un compte Google et le cloud. |
| Zoom Enhance | Amélioration du zoom par IA générative dans Google Photos. | Non prévu | Fonction Google propriétaire. |
| Frequent Faces | Mémorise les visages fréquents pour améliorer les suggestions. | Non prévu | Reconnaissance faciale et profil Google. |
| Google Lens | Recherche visuelle, traduction, reconnaissance de texte via Google. | Non prévu | Service Google. |
| Sauvegarde cloud (Google Photos) | Sauvegarde des photos et vidéos sur un compte Google. | Non prévu | Voir aussi Confidentialité. |
| Filtres et retouche intégrés | Retouches via Google Photos ou une application tierce. | Non prévu | Retirés en v0.2. |

## Comment maintenir ce registre

### Version de référence à figer

| Élément | Référence |
|---|---|
| Prisme | 0.3.1, `versionCode` 4, `dev.spitzerl.prisme` |
| Appareil | Google Pixel 9 |
| OS | À valider : GrapheneOS sur Pixel 9 — build à renseigner |
| Pixel Camera | version installée sur l'appareil de référence — à renseigner |
| Date du relevé | à renseigner à la validation matérielle de la v0.2 |

Tant que la v0.2 n'est pas validée sur un Pixel 9 réel, les champs « à renseigner » restent vides : ne pas inventer de numéro de version. La version figée servira de référence à toutes les comparaisons jusqu'à la prochaine mise à jour du registre.

### Règles de mise à jour

- Décrire l'état du code fusionné sur `main` pour la version indiquée, jamais une intention.
- Le statut « Implémenté en v0.2 » décrit le code fusionné et testé sur les environnements de développement (tests JVM, lint, émulateur). La mention « Validé Pixel 9 » ne s'ajoute qu'après un test sur Pixel 9 sous GrapheneOS avec la build figée.
- Une fonction non implémentée reste `Planifié`, `Non prévu` ou `Dépend de l'OS`.
- Toute modification de permission, de métadonnées ou de stockage met à jour `docs/PRIVACY.md` dans la même PR.
- À chaque nouvelle version de Pixel Camera ou de GrapheneOS, et à chaque release de Prisme, relire les lignes `Planifié` sans les promouvoir sans décision explicite.

### Checklist de pull request

- [ ] Les lignes ajoutées, modifiées ou supprimées ont un statut exact.
- [ ] Toute nouvelle ligne « Implémenté » est réellement couverte par le code et les tests ; la validation Pixel 9 est suivie séparément.
- [ ] Aucun réglage sans effet n'est exposé ; aucune fonction `Planifié` n'apparaît comme disponible dans l'interface.
- [ ] Aucune revendication de Super Res Zoom ni de parité avec une fonction Google/cloud.
- [ ] Les limites de confidentialité connues (notamment les métadonnées vidéo et le réencodage 1:1 en mode Expert) sont toujours mentionnées.
- [ ] `docs/PRIVACY.md` est à jour si les permissions, les métadonnées, le stockage ou les flux de données changent.
- [ ] La version de référence et la date du relevé sont mises à jour si Pixel Camera ou GrapheneOS a changé.
