# Contributing to Xsoft CMMS

## Development Setup
See [README.md](README.md#requirements--secrets) and [Firebase Console Setup](README.md#firebase-console-setup-one-time-per-project).

## Branching
- `main`: production-ready
- `develop`: integration
- `feature/<name>`: new feature
- `fix/<name>`: bug fix

## Commit Convention
Follow [Conventional Commits](https://www.conventionalcommits.org/):
- `feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`

## PR Checklist
- [ ] `./gradlew :app:testDebugUnitTest` passes
- [ ] `./gradlew :app:assembleDebug` passes
- [ ] `npm run test:rules` passes (if `firestore.rules` changed)
- [ ] `CHANGELOG.md` updated
- [ ] Screenshots updated (if UI changed)
- [ ] `README.md` (EN) and `app/README.md` (VI) synced (if features or config changed)

## Code Style
- Kotlin: follow the [Android Kotlin Style Guide](https://developer.android.com/kotlin/style-guide) and root `.editorconfig`.
- Compose: prefer stateless composables with hoisted state and 48dp minimum touch targets.
- DI: use Manual DI via `AppModule` object (no annotation-processor DI frameworks).
