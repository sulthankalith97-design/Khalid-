# DeenDaily – Animated Mosque UI update

This ZIP is based on the supplied DeenDaily Android project.

## UI changes
- Added a lightweight animated mosque scene below the Home screen Hijri date.
- Added a smaller translucent animated mosque scene behind the Prayer Times hero card.
- Mosque colors and sky automatically adapt to the system Light/Dark appearance.
- Animation uses Android Canvas only; no new Gradle dependency was added.
- Animations stop when the views are detached/hidden.

## Existing functionality
All original project files and app features have been retained. Only `activity_main.xml` was adjusted to host the two scenes, and `MosqueAnimationView.java` was added.

## Build
Open the `DeenDaily` project folder in Android Studio / compatible IDE and run `:app:assembleDebug`.
The build could not be verified in this environment because the Gradle wrapper distribution could not be downloaded (network DNS unavailable).
