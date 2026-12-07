# CSMCI TV CAMERA

Application Android de captation et de diffusion pour **CSMCI TV**, la chaîne du Conseil Supérieur des Madjlisses en Côte d'Ivoire.

L'application transforme un téléphone Android en mini-régie de télévision : la caméra filme en continu avec le **logo CSMCI TV incrusté en permanence**, les vidéos sont enregistrées en **4K paysage** avec le logo et les bandeaux gravés dans le fichier final, les photos sont prises en **portrait ou paysage** avec le **sceau C.S.M.C.I.** incrusté, et les **directs YouTube / Facebook** diffusent le logo et les bandes défilantes dans le flux RTMP.

* * *

## 1\. Fonctionnalités

| Fonction | Détail |
| --- | --- |
| **Sécurité niveau moyen** | Une seule adresse autorisée : `madjilissecsmci23@gmail.com`, **sans mot de passe**. Liaison à l'appareil (device binding) + session chiffrée de 12 h. |
| **Logo incrusté** | Logo CSMCI TV affiché en permanence sur le preview, gravé dans les vidéos, dans les photos (sceau rond) et dans le flux live. |
| **Enregistrement vidéo** | Jusqu'à **4K UHD (3840×2160) paysage**, audio inclus, sauvegarde dans `Movies/CSMCI TV`. |
| **Photos** | Portrait **et** paysage, résolution maximale, sceau C.S.M.C.I. incrusté, sauvegarde dans `Pictures/CSMCI TV`. |
| **Bande intervenant** | Apparaît automatiquement **toutes les 3 minutes** pendant 15 s (intervalle et durée réglables). Nom + fonction, barre dorée, point rouge clignotant. |
| **Bandes défilantes** | Liste éditable : ajouter, modifier le texte, activer/désactiver, supprimer chaque bande individuellement. |
| **Direct RTMP** | YouTube et Facebook, URL + clé de flux, overlay logo + bandeau dans le flux diffusé, compteur de durée et débit. |
| **Publication** | Partage direct vers Facebook / YouTube après enregistrement (FileProvider). |
| **Qualité** | Sélecteur UHD / FHD / HD ; repli automatique si le téléphone ne supporte pas l'UHD. |

* * *

## 2\. Prérequis

-   **Android Studio** Ladybug (2024.2) ou plus récent, ou un JDK 17 + Android SDK 35.
-   Un téléphone **Android 7.0 (API 24)** minimum, Android 14/15 recommandé.
-   Pour le direct : une clé RTMP YouTube (`studio.youtube.com` → _Direct_) ou Facebook (`facebook.com/live/producer`).

* * *

## 3\. Compilation

### Avec Android Studio (recommandé)

1.  Décompresser `CSMCI_TV_CAMERA.zip`.
2.  Dans Android Studio : **File → Open** → sélectionner le dossier `CSMCI_TV_CAMERA`.
3.  Laisser Gradle synchroniser (téléchargement des dépendances CameraX, RootEncoder, Compose…).
4.  Brancher le téléphone en USB avec le débogage activé, puis **Run ▶**.

### En ligne de commande

```bash
cd CSMCI_TV_CAMERA
./gradlew assembleDebug
# APK généré : app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Pour une version signée :

```bash
./gradlew assembleRelease
```

> Le wrapper Gradle 8.9 (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) est inclus : aucun Gradle local n'est nécessaire.

### Configuration technique

| Élément | Valeur |
| --- | --- |
| Package | `com.csmci.tvcamera` |
| compileSdk / targetSdk | 35 |
| minSdk | 24 |
| Kotlin | 2.0.21 |
| AGP | 8.7.2 |
| CameraX | 1.4.1 |
| RootEncoder | 2.5.5 (JitPack) |
| UI | Jetpack Compose + Material 3 |

* * *

## 4\. Utilisation

### 4.1 Connexion

1.  Ouvrir l'application : l'écran **« NIVEAU DE SÉCURITÉ : MOYEN »** s'affiche.
2.  Saisir **`madjilissecsmci23@gmail.com`** (aucun mot de passe).
3.  Appuyer sur **ACCÉDER AU STUDIO**.
    -   Une autre adresse → message _« Cette adresse e-mail n'est pas autorisée. »_
    -   Premier lancement → l'appareil est automatiquement lié.
    -   Autre appareil → accès refusé (_« Compte déjà lié à un autre appareil »_).

La session est chiffrée (`EncryptedSharedPreferences`, AES-256) et expire après **12 heures**.

**Réinitialisation administrateur** : sur l'écran de connexion, appuyer **7 fois** sur le logo → boîte de dialogue _« Réinitialiser la liaison appareil »_. Cela permet de changer de téléphone sans réinstaller.

### 4.2 Filmer

-   Accueil → **FILMER** (ou onglet CAMÉRA).
-   Le téléphone passe en **paysage** ; le logo et le bandeau sont visibles.
-   Bouton central : démarre / arrête l'enregistrement (compteur REC en haut).
-   Icône éclair : torche. Icône appareil photo : bascule photo.
-   Fichier final : `Movies/CSMCI TV/CSMCI_TV_AAAA-MM-JJ_HH-MM-SS.mp4`.

### 4.3 Photos

-   Onglet CAMÉRA → bouton **PHOTO**.
-   L'orientation n'est plus forcée : tenez le téléphone en portrait ou paysage.
-   Le sceau C.S.M.C.I. et le cadre doré sont appliqués après la prise de vue.
-   Fichier : `Pictures/CSMCI TV/CSMCI_PHOTO_....jpg`.

### 4.4 Bandes

Onglet **BANDES** :

-   **Bandes défilantes** : interrupteur d'activation, crayon pour modifier le texte, corbeille pour supprimer, bouton **+** pour ajouter.
-   **Bande intervenant** : nom, fonction, intervalle (30 s à 600 s, réglage fin par pas de 18 s → 3 min par défaut), durée d'affichage (5 à 60 s).
-   **Logo & bandeau** : activer/désactiver le logo, taille (8–35 %), position (4 coins), opacité, vitesse de défilement, hauteur du bandeau.

Tout est enregistré automatiquement (JSON via Gson).

### 4.5 Direct YouTube / Facebook

1.  Onglet **DIRECT**.
2.  Choisir la plateforme (YouTube ou Facebook).
3.  Renseigner l'**URL RTMP** et la **clé de flux** :
    -   YouTube : `rtmp://a.rtmp.youtube.com/live2` + votre clé.
    -   Facebook : `rtmps://live-api-s.facebook.com:443/rtmp/` + votre clé.
4.  Bouton **OBTENIR MA CLÉ** : ouvre YouTube Studio ou Facebook Live Producer.
5.  **LANCER LE DIRECT** : connexion, puis badge **EN DIRECT** et compteur.
6.  Le logo et le bandeau défilant sont injectés dans le flux via les filtres OpenGL de RootEncoder.

### 4.6 Publier une vidéo

Après un enregistrement, le bouton de publication propose **Facebook** ou **YouTube** : l'app ouvre l'application correspondante avec le fichier partagé (FileProvider), ou le site web en secours.

* * *

## 5\. Architecture du code

```
app/src/main/java/com/csmci/tvcamera/
├── CsmciApp.kt                 Application
├── MainActivity.kt             Point d'entrée Compose
├── core/
│   ├── AppPrefs.kt             EncryptedSharedPreferences
│   ├── AuthManager.kt          Email unique, device binding, session 12 h
│   ├── Models.kt               TickerBand, IntervenantBand, OverlayConfig, StreamSettings
│   └── BandRepository.kt       Persistance JSON (Gson)
├── camera/
│   ├── WatermarkPainter.kt     Moteur d'incrustation partagé (logo, ticker, intervenant, photo)
│   ├── CameraEngine.kt         CameraX : Preview + VideoCapture + ImageCapture + OverlayEffect
│   └── PhotoProcessor.kt       Rotation EXIF + sceau + sauvegarde MediaStore
├── stream/
│   ├── RtmpStreamer.kt         RootEncoder RtmpCamera2
│   └── StreamOverlay.kt        Filtres GL (logo + texte défilant)
├── ui/
│   ├── LoginScreen.kt          Écran de sécurité
│   ├── HomeScreen.kt           Tableau de bord
│   ├── CameraScreen.kt         Prise de vue / enregistrement
│   ├── BandsScreen.kt          Édition des bandes et du logo
│   ├── LiveScreen.kt           Direct RTMP
│   ├── SettingsScreen.kt       Compte, qualité, chemins
│   ├── Navigation.kt           NavHost
│   └── theme/Theme.kt          Couleurs CSMCI (rouge #C8102E, or #F2B705)
└── util/
    ├── MediaStoreHelper.kt     Enregistrement vidéo / photo
    └── PublishHelper.kt        Partage Facebook / YouTube
```

**Point clé** : `WatermarkPainter` est l'unique moteur de dessin. Il est appelé par le preview CameraX, par l'enregistrement vidéo (`OverlayEffect`), par le post-traitement photo et par le live (équivalent GL). Le rendu est donc identique partout.

* * *

## 6\. Permissions demandées

| Permission | Usage |
| --- | --- |
| `CAMERA` | Capture vidéo / photo |
| `RECORD_AUDIO` | Son des vidéos et des directs |
| `INTERNET`, `ACCESS_NETWORK_STATE` | RTMP, publication |
| `POST_NOTIFICATIONS` | Notification d'enregistrement (Android 13+) |
| `WAKE_LOCK` | Éviter la mise en veille pendant un direct |
| `READ_MEDIA_IMAGES/VIDEO` | Accès à la galerie |
| `WRITE_EXTERNAL_STORAGE` (≤ API 28) | Sauvegarde des fichiers |

* * *

## 7\. Limites connues

-   **L'APK n'est pas fourni compilé** : le projet source est livré ; il doit être compilé avec Android Studio (aucun SDK Android n'était disponible dans l'environnement de génération). Le code est complet et prêt à builder.
-   **4K** dépend du matériel : si le téléphone ne gère pas l'UHD, CameraX bascule automatiquement en FHD. Le 4K à 60 fps n'est pas garanti.
-   **Direct** : la qualité dépend de la connexion (défaut 1080p / 30 fps / 4000 kbps, réglable dans `StreamSettings`). Les clés RTMP ne sont **pas** stockées de façon sécurisée dans cette version : à saisir à chaque session.
-   **Facebook** peut exiger une page vérifiée pour le direct RTMP.
-   **Overlay live** : les filtres GL de RootEncoder sont encapsulés dans `runCatching` ; selon la version de la librairie, le rendu du bandeau texte peut varier. Le logo, lui, est stable.
-   **Maquette HTML** (`preview/index.html`) : c'est une démonstration interactive de l'interface, pas l'application. Elle simule la caméra avec une image de fond et un minuteur accéléré pour la bande intervenant (toutes les 14 s au lieu de 3 min).

* * *

## 8\. Personnalisation rapide

-   **Changer l'e-mail autorisé** : `core/AuthManager.kt`, constante `ALLOWED_EMAIL`.
-   **Changer la durée de session** : `SESSION_DURATION_MS` (12 h par défaut).
-   **Couleurs** : `res/values/colors.xml` et `ui/theme/Theme.kt`.
-   **Textes** : `res/values/strings.xml` (français).
-   **Logos** : `res/drawable/logo_tv.png` (vidéo/live) et `res/drawable/logo_seal.png` (photos).
-   **Intervalle intervenant par défaut** : `Models.kt`, `IntervenantBand.intervalSeconds = 180`.

* * *

## 9\. Dépannage

| Problème | Solution |
| --- | --- |
| « Adresse non autorisée » | Vérifier l'orthographe exacte de l'e-mail (minuscules). |
| « Compte lié à un autre appareil » | 7 appuis sur le logo → réinitialiser la liaison. |
| Pas de 4K proposé | Téléphone non compatible ; FHD utilisé automatiquement. |
| Direct qui ne démarre pas | Vérifier URL + clé, réseau, et que le direct est créé côté plateforme. |
| Vidéo sans logo | Vérifier que le logo est activé dans BANDES → LOGO & BANDEAU. |
| Fichiers introuvables | `Movies/CSMCI TV` et `Pictures/CSMCI TV` (visible dans la galerie). |

* * *

© CSMCI TV — Conseil Supérieur des Madjlisses en Côte d'Ivoire.