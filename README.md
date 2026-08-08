# Garud Kavach — Android

Multi-module native Android app. See [`IMPLEMENTATION_PLAN.md`](./IMPLEMENTATION_PLAN.md) for the full architecture and phased plan.

## First-time setup

1. Open this `android/` folder directly in Android Studio (Koala+ recommended, bundles a Gradle/AGP/Kotlin combo compatible with this project).
2. This repo intentionally does **not** commit `gradlew`, `gradlew.bat`, or `gradle/wrapper/gradle-wrapper.jar` — Android Studio generates these automatically the first time you open/sync the project (or run `gradle wrapper` once if you have a local Gradle install). `gradle/wrapper/gradle-wrapper.properties` already pins the target version (Gradle 8.9) so the generated wrapper resolves correctly.
3. Create `local.properties` (gitignored) pointing at your Android SDK:
   ```
   sdk.dir=/path/to/Android/sdk
   ```
4. The app uses the deployed Render backend by default:
   `https://garud-kavach-server.onrender.com/`

   To use a locally running `Garud-Kavach-Server` from the Android emulator, add this to
   `local.properties` (which is gitignored):
   ```properties
   GARUD_BACKEND=local
   ```
   This selects `http://10.0.2.2:8080/`. Set `GARUD_BACKEND=render` or remove the property
   to return to Render. For a physical device or custom host, `API_BASE_URL` has highest
   precedence and can be supplied in `local.properties` or as a Gradle project property:
   ```properties
   API_BASE_URL=http://192.168.1.10:8080/
   ```

5. Add required secrets/configuration when the corresponding features are enabled:
   - `MAPS_API_KEY` — Google Maps SDK key (needed from Phase 3 onward)
   - `google-services.json` — Firebase config for FCM, place in `app/` (needed from Phase 3 onward)
6. Sync Gradle, then run the `app` configuration on a device/emulator running API 26+.

## Module map

See §1 of `IMPLEMENTATION_PLAN.md` for the full rationale. Quick reference:

| Module | Depends on | Status |
|---|---|---|
| `core:common` | — | Phase 1 |
| `core:network` | `core:common` | Phase 1 |
| `core:auth` | `core:network`, `core:common` | Phase 1 |
| `core:designsystem` | `core:common` | Phase 1 |
| `core:database` | `core:common` | Stub — Phase 4 |
| `core:notifications` | `core:network`, `core:auth` | Stub — Phase 3 |
| `feature:auth` | `core:*` | Phase 1 |
| `feature:{superadmin,manager,hr,finance,customer,guard}` | `core:*` | Phase 1 shells, data wired in Phase 2 |
| `shared:chat` | `core:*` | Stub — Phase 4 |
| `shared:tracking` | `core:*` | Stub — Phase 3 |
| `app` | everything | Phase 1 |

## Note on `core:auth` / `core:network` split

To avoid a circular module dependency (`AuthInterceptor` needs the stored token; login/refresh calls need the network client), `TokenManager` (raw token storage via EncryptedSharedPreferences) lives in `core:network`, not `core:auth`, even though the original plan doc groups it under "auth" conceptually. `core:auth` depends on `core:network` and owns everything role/session-related on top of it: `Role`, `Session`, `SessionManager`, `AuthRepository`. Dependency direction stays one-way: `auth → network → common`.
