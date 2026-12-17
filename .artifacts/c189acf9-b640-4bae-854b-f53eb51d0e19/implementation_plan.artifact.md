# Phase 2: Vibe Playlist Generator Implementation

Implement the Vibe / Mood Playlist Generator feature consuming the Spotify Web API (`GET /v1/me/top/artists`, `GET /v1/search`, `POST /v1/me/playlists`, `POST /v1/playlists/{playlist_id}/items`) using Retrofit and Gson, structured in clean packages (`network`, `viewmodel`, `model`), with robust error handling (`safeApiCall.kt`), StateFlow, MVVM, and unit testing.

## User Review Required

> [!IMPORTANT]
> - Ensure Spotify Client ID is configured in `strings.xml`.
> - Uses Spotify API 2026 guidelines (no deprecated `/v1/recommendations`, `/v1/audio-features`, or `/v1/users/{user_id}/playlists`).
> - Respects `limit=10` per call on `/v1/search`.

## Open Questions

None. Proceeding with clean architectural layers and idiomatic Kotlin.

## Proposed Changes

### [Network & Models]
- [NEW] [SpotifyApiService.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/network/SpotifyApiService.kt)
- [NEW] [SafeApiCall.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/network/SafeApiCall.kt)
- [NEW] [SpotifyModels.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/model/SpotifyModels.kt)
- [MODIFY] [build.gradle.kts](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/build.gradle.kts)
- [MODIFY] [libs.versions.toml](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/gradle/libs.versions.toml)

### [ViewModel & Repository]
- [NEW] [VibePlaylistViewModel.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/viewmodel/VibePlaylistViewModel.kt)
- [NEW] [SpotifyRepository.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/data/SpotifyRepository.kt)

### [UI & Integration]
- [NEW] [VibePlaylistScreen.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/ui/VibePlaylistScreen.kt)
- [MODIFY] [MainActivity.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/main/java/com/example/vybz/MainActivity.kt)

### [Tests]
- [NEW] [VibePlaylistViewModelTest.kt](file:///C:/Users/Eduardo/AndroidStudioProjects/Vybz/app/src/test/java/com/example/vybz/VibePlaylistViewModelTest.kt)

## Verification Plan

### Automated Tests
- Run unit tests with `./gradlew test` via Gradle build tool.
- Verify compilation and lint checks.

### Manual Verification
- Deploy app to device/emulator, login with Spotify OAuth PKCE, select a Vibe (Focus, Treino, Chill, Party), generate playlist, and verify tracks are added to Spotify account.
