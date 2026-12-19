# Natív alkalmazás (Android + iOS)

## Android
Nyisd meg az `android/` mappát Android Studio-ban.
- Kotlin + Jetpack Compose, minSdk 24
- `game/`: a nyolc játék és a terminál-cellás rács (`Term.kt`), az eredeti mechanikával
- `ui/`: kézi konzol, menü, játékfelület, jelly érintőgombok, a rács Canvas-rajzolója (`GridCanvas.kt`)
- `app/`: helyi mentés (legjobb pontszámok, játékbeállítások), OTA frissítés (`UpdateManager.kt`)
- Nincs kiosk / képernyőrögzítés
- Flipper: saját fizika (`game/Pinball.kt`, rögzített 1/240 s lépés), 3 bumper (mindhárom meglövése = szorzó), sling-ek, labdamentés, rugós indító; a tábla bal/jobb fele a bal/jobb flipper (többujjas), a két kerek gomb is használható; rajz: `ui/PinballBoard.kt`
- Memória: szinte teljes képernyős tábla, választható pályaméret (2×3 … 6×6), lapos alakzatok (`game/MemoryShapes.kt`, generált), rekord méretenként

## iOS
Nyisd meg az `ios/ZenithGameBox.xcodeproj` projektet Xcode 16+-ban; iOS 17+.
- SwiftUI Canvas rajzolás, `UserDefaults` mentés
- Ugyanaz a játéklogika és felület, mint Androidon (frissítés-ablak nélkül); a memóriatábla a `ZenithViews.swift`-ben (`MemoryBoard`), a flipper `Pinball.swift` + `PinballBoard`

## Build és release
A `.github/workflows/native-build.yml` építi az Android Release APK-t és az iOS IPA-t. A kiadás az Android-build sikerén múlik; az iOS IPA akkor kerül mellé, ha az is elkészült.
- Képernyő: minden játék szinte teljes képernyős (a karakterrács torzítás nélkül, az eredeti oldalarányával tölti ki a területet); minden játéknál indítás előtt választható karakterszín (Pong: labda/ütő, Jump: skin, Memory: lapháttér, Flipper: labda); fekvő mód: a két gomb a képernyő két oldalán, középen a játék/menü (Android: `ConsoleControlsSide`, iOS: ugyanígy). Fekvő módban a flipper kamerája követi a labdát.
- Grafika: minden klasszikus játéknak saját témája van (animált háttér, domború vektoros sprite-ok, vignetta, színes keret): Bird – égbolt, felhők, dombok; Dino – naplemente, hegyek, sivatag; Pong – neon synthwave rács; Space – csillagok és ködök; Jump – égbolt, felhők; Snake – füves sakktábla. A játékok a `Grid.themed(...)`-del kérik a témát és `rect/ell/disc/tri` elemekkel rajzolnak (Android: `ui/Themes.kt`, iOS: `Themes.swift`).
