# CarTV+ — Interface Android Auto (Jetpack Car App Library & Media3)

Architecture **pure templates officiels Jetpack Car App Library 1.7.0** (compatible API 1.4+, `minCarApiLevel = 2`) et **Jetpack Media3 Session** pour des menus épurés façon Google Maps — **sans carte ni `SurfaceCallback`**.

Conçue pour une compatibilité universelle avec les commandes physiques des véhicules (boutons au volant, molette rotative / jog dial, pavé directionnel DPAD, bouton `BACK` et commandes médias) en respectant strictement les règles **Google Play / Android Auto** (aucune API cachée, aucun hack `AccessibilityService`).

---

## Arborescence du dépôt

```text
.
├── .github/workflows/release-apk.yml          # Compilation & vérification de signature fixe
├── gradle/libs.versions.toml                  # Catalogue de versions (Car App 1.7.0, Media3 1.5.1)
├── app/
│   ├── build.gradle.kts                       # Configuration Gradle Kotlin DSL
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml            # CartvCarAppService, CartvMediaSessionService, minCarApiLevel=2
│       │   ├── res/
│       │   │   ├── drawable/
│       │   │   │   ├── ic_car_categories.xml  # Icône navigation catégories
│       │   │   │   ├── ic_car_channel.xml     # Icône lignes de chaînes
│       │   │   │   ├── ic_car_search.xml      # Icône action Recherche (ActionStrip)
│       │   │   │   └── ic_car_settings.xml    # Icône action Paramètres (ActionStrip)
│       │   │   ├── values/strings.xml         # Libellés courts localisés
│       │   │   └── xml/automotive_app_desc.xml# Déclaration <uses name="template" />
│       │   └── java/com/example/car/
│       │       ├── CarKeys.kt                 # Compatibilité autoradio Škoda MaxiDOT / Swing 3
│       │       ├── input/
│       │       │   ├── CarRestrictionPolicy.kt   # Limites anti-distraction & troncature rotative
│       │       │   └── MediaControlNormalizer.kt # Normalisation & anti-rebond volant
│       │       ├── media/
│       │       │   └── CartvMediaSessionService.kt # Service média officiel Media3 (arrière-plan)
│       │       └── auto/
│       │           ├── CartvAutoPlaybackController.kt # État partagé Car App / Media3
│       │           ├── CartvCarAppService.kt     # HostValidator strict (debug DHU vs release)
│       │           ├── CartvCarSession.kt        # Cycle de vie (thème jour/nuit automatique)
│       │           ├── CartvHomeScreen.kt        # ListTemplate (APP_ICON + 2 actions max)
│       │           ├── CartvCategoriesScreen.kt  # ListTemplate + SectionedItemList + BACK
│       │           ├── CartvDetailScreen.kt      # PaneTemplate (2 boutons d'action max + BACK)
│       │           └── CartvSearchScreen.kt      # SearchTemplate filtré (bloqué en conduite)
│       └── test/java/com/example/car/
│           ├── CarRestrictionPolicyTest.kt
│           ├── MediaControlNormalizerTest.kt
│           └── CartvCarAppScreensTest.kt      # Tests Robolectric (SDK 36) + TestCarContext
└── README.md
```

---

## Principes d'ergonomie & conformité Google Play

1. **Écran principal (`CartvHomeScreen`)** — `ListTemplate` épuré :
   - En-tête : **`Action.APP_ICON`**.
   - `ActionStrip` limité à **2 actions maximum** : **Recherche** et **Paramètres** (protégé par `ParkedOnlyOnClickListener`).
   - Liste plate sans imbrication complexe, icône + titre court + sous-titre optionnel, plafonnée via `ConstraintManager.CONTENT_LIMIT_TYPE_LIST`.
2. **Sous-menus (`CartvCategoriesScreen`)** — `ListTemplate` + **`SectionedItemList`** :
   - Catégories claires regroupant les chaînes.
   - Chaque `Row` possède une icône, un titre court et un sous-titre.
   - Retour arrière propre via **`Action.BACK`** et `screenManager.pop()`.
3. **Détail / Confirmation (`CartvDetailScreen`)** — `PaneTemplate` :
   - Strictement **2 boutons d'action maximum** (`Lire / Pause` et `Suivante`).
   - Retour arrière via **`Action.BACK`** et `screenManager.pop()`.
4. **Recherche (`CartvSearchScreen`)** — `SearchTemplate` :
   - Relie la saisie clavier ou vocale à une liste de résultats filtrée.
   - Bloque automatiquement la saisie en mouvement via `MessageTemplate`.
5. **Thème jour / nuit automatique** :
   - Aucune couleur forcée en dur : l'hôte Android Auto applique automatiquement le thème jour/nuit du véhicule (phares).
6. **Commandes médias volant (`CartvMediaSessionService`)** :
   - `MediaSessionService` Jetpack Media3 gérant `play`, `pause`, `seekToNext`, `seekToPrevious` et `seekTo` même en arrière-plan avec anti-rebond (`MediaControlNormalizer.Debouncer`).

---

## Guide de test reproductible sans voiture : Desktop Head Unit (DHU)

### Lancement rapide (Linux / macOS)

```bash
adb devices
adb forward tcp:5277 tcp:5277
"${ANDROID_HOME:-$HOME/Android/Sdk}/extras/google/auto/desktop-head-unit"
```

### Lancement rapide (Windows PowerShell)

```powershell
adb devices
adb forward tcp:5277 tcp:5277
& "$env:LOCALAPPDATA\Android\Sdk\extras\google\auto\desktop-head-unit.exe"
```

### Commandes DHU & raccourcis clavier

| Action physique véhicule | Commande console DHU | Raccourci clavier |
|---|---|---|
| Rotation molette gauche (précédent) | `rotate -1` | `1` / `Flèche Gauche` (mode rotatif) |
| Rotation molette droite (suivant) | `rotate 1` | `2` / `Flèche Droite` (mode rotatif) |
| Nudge directionnel Haut / Bas | `dpad up` / `dpad down` | `W` / `S` ou `Flèche Haut` / `Bas` |
| Nudge directionnel Gauche / Droite | `dpad left` / `dpad right` | `A` / `D` ou `Flèche Gauche` / `Droite` |
| Clic / Validation (`DPAD_CENTER`) | `dpad click` | `Entrée` ou `Espace` |
| Bouton physique `BACK` | `back` | `Échap` ou `Backspace` |
| Commande volant **Play / Pause** | `media play` / `media pause` | `P` |
| Commande volant **Suivante / Précédente** | `media next` / `media prev` | `N` / `B` |
| Bascule **Nuit / Jour** (phares) | `daynight night` / `daynight day` | Console DHU |
| Simulation **Conduite / Arrêt** | `restrict driving` / `restrict none` | Console DHU |

### Tests unitaires et Robolectric

```bash
./gradlew :app:testDebugUnitTest
```

---

## Checklist de vérification avant test sur véhicule réel

- [ ] **Focus visuel molette rotative** : ordre de focus linéaire de l'`ActionStrip` (2 boutons) aux `Row` et boutons du `PaneTemplate`, sans piège ni double validation.
- [ ] **Bouton physique `BACK`** : dépile proprement `screenManager.pop()` jusqu'à l'écran d'accueil.
- [ ] **Bascule jour / nuit automatique** : les icônes, textes et fonds s'adaptent automatiquement (`daynight night` / `daynight day` dans le DHU).
- [ ] **Restrictions en conduite** : liste limitée (6 éléments max en mouvement), recherche clavier bloquée, réglages réservés à l'arrêt (`ParkedOnlyOnClickListener`).
- [ ] **Commandes médias au volant** : `Play/Pause`, `Suivante`, `Précédente` répondent en arrière-plan sans rebond et cèdent l'audio focus lors d'un appel ou du GPS.
- [ ] **Reconnexion USB / sans fil** : reconnexion propre de `CartvCarAppService` et de `CartvMediaSessionService` sans plantage.
- [ ] **Build Release conforme** : `HostValidator` n'utilise plus `ALLOW_ALL_HOSTS_VALIDATOR`, aucune permission carte inutile ni `AccessibilityService`.
