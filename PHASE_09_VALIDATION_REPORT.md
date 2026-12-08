# Phase 09 — Validation Report

## Static checks performed while preparing the archive

- Android XML resource files parsed successfully.
- Android manifest security attributes checked: backup disabled, cleartext traffic disabled, launcher activity exported, internal activities not exported.
- Phase 08 `RewardsFragment` compile-fix retained: redundant `Int.dp()` extension is absent and chart height uses `dp(104)`.
- Session refresh policy and `AuthRepository.restoreSession()` wiring checked in source.
- New local and instrumented test source files checked for expected package paths and test classes.
- `local.properties` and keystore files are not included in the project archive.
- ZIP integrity checked after packaging.

## Not executed in the archive environment

- Gradle compilation and test execution.
- Android emulator/device instrumentation tests.
- Supabase live RLS, Storage, RPC, and account-isolation tests.
- Signed release APK generation and physical-device acceptance test.

The project pins Gradle 9.6.0 and a JDK 25 Gradle daemon toolchain, while the archive environment has JDK 21 and no configured Android SDK. Therefore, no claim is made that Gradle build or APK installation has passed. Run the commands in `PHASE_09_TESTING_FINALIZATION.md` using the configured Android Studio environment.
