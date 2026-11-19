# 04: Bottom-sheet menus, dialogs, Onboarding, and Always-On Display conversion

**What to build:** Reskin `NewMenuComponents.kt`, track/entity bottom-sheet menus, all dialogs (`Dialog.kt` and `ui/menu/*Dialog*.kt`), `OnboardingScreen.kt`, and `AodShapeUtils.kt` into sharp `0.dp` Watch Dogs HUD components, verified by JUnit 4 unit tests (`./gradlew :app:testFossMobileUniversalDebugUnitTest`) and debug APK build (`./gradlew :app:assembleFossMobileUniversalDebug`).

**Blocked by:** 01: Shared HUD sub-screen header, route interception, and preference primitives

**Status:** done

- [x] `NewActionButton`, `MenuSurfaceSection`, `NewMenuItem`, `NewMenuSectionHeader`, and `NewIconButton` render sharp `0.dp` Watch Dogs HUD tiles and rows
- [x] `Dialog.kt` and `ui/menu/*` dialogs use sharp `0.dp` `#121822` containers and HUD action styling
- [x] `OnboardingScreen.kt` and `AodShapeUtils.kt` replace rounded / `Ghostish` shapes with sharp `0.dp` Watch Dogs HUD containers
- [x] `WatchDogsRemainingScreensTest`, `./gradlew :app:testFossMobileUniversalDebugUnitTest`, and `./gradlew :app:assembleFossMobileUniversalDebug` pass with zero errors
