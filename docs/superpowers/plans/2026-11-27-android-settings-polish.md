# Android Settings Polish Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Instagram unlink + two-tab connect, working logo upload/open, stacked cards, and header/consent polish in Android Settings (shared setup-wizard steps follow).

**Architecture:** One additive server endpoint (`DELETE /api/meta/instagram`) through dojo-core's `DojoMetaConnection` and its store; the Android client calls it through `DojoApi`/`AppViewModel.mutation`. UI changes stay inside the existing composables (`InstagramStep`, `BrandingSteps`, `ScheduleStep`, `ConsentStep`, `SettingsScreen`).

**Tech Stack:** Python 3.12 / FastAPI / pytest (uv); Kotlin / Jetpack Compose / JUnit + MockWebServer (Gradle).

**Spec:** `docs/superpowers/specs/2026-11-27-android-settings-polish-design.md`

## Global Constraints

- Turkish UI copy lives in `android/app/src/main/res/values/strings.xml`; no hard-coded strings.
- Every icon-only control has an accessible name (`IconAction` label / `contentDescription`).
- Writes go through `AppViewModel.mutation(step)`; never bypass `admit`.
- No commits unless the user asks (repo has unrelated uncommitted work). "Commit" steps below are skipped.
- After any route change: `uv run --project backend python backend/scripts/export_openapi.py` then `uv run --project backend python backend/scripts/generate_clients.py` (CI checks they are current).

## Review Focus

1. Unlink while not connected → `DELETE` returns 200 `not_connected` (idempotent), never 404/500. (Task 1 test)
2. Upload picked while live is reconnecting but the network is gone → no endless wait, no later surprise upload. (Task 3 test)
3. Username with characters unsafe in a URL path → link must be built from `Uri.encode(username)`; never open a non-instagram host. (Task 4 step)
4. Token field cleared when the app backgrounds and after submit (existing `manualTokenClearsOnSubmissionAndBackground`). (Task 4 test update)
5. `refresh_due` health → treated as connected (status text, no tabs); `reconnect_required` → tabs shown. (Task 4 step)

---

### Task 1: Server — disconnect Instagram

**Files:**
- Modify: `dojo-core/src/dojo/ports.py` (`MetaConnectionStore`), `dojo-core/src/dojo/adapters/memory.py`, `dojo-core/src/dojo/adapters/db.py`, `dojo-core/src/dojo/meta_connection.py`, `backend/src/backend/routes/meta.py`
- Regenerate: `backend/openapi.json`, `web/src/api/openapi.ts`, `android/.../api/GeneratedApi.kt`
- Test: `backend/tests/test_meta_token_api.py`, `dojo-core/tests/test_meta_store.py`

**Interfaces:**
- Produces: store `delete_active() -> bool` (`@emits("settings", "setup", "dashboard")`, True when a row was removed);
  `DojoMetaConnection.disconnect(client_id: int) -> MetaConnectionStatus` (returns `health="not_connected"`, appends audit `meta.disconnected` with actor `str(client_id)` only when something was removed);
  route `DELETE /api/meta/instagram` → `StatusOut`.

- [ ] **Step 1: Failing tests** in `test_meta_token_api.py`:
  - `test_disconnect_requires_app_authentication`: `client.delete("/api/meta/instagram")` → 401.
  - `test_disconnect_removes_token_and_is_idempotent`: connect via the existing mock-provider pattern, then `DELETE` → 200, `json()["health"] == "not_connected"`, `ig_username is None`; `GET /api/meta/status` → `not_connected`; second `DELETE` → 200 `not_connected`; `meta._store.get_active_snapshot() is None`.
  - In `test_meta_store.py` (pg): `test_delete_active_removes_connection(pg_store)`: upsert, `delete_active() is True`, `get_meta_status() is None`, `delete_active() is False`.
- [ ] **Step 2:** `uv run --project backend pytest backend/tests/test_meta_token_api.py -k disconnect -v` → FAIL (405).
- [ ] **Step 3:** Implement the interfaces above; memory adapter clears `_meta_conn`, `_meta_enc_token`, `_meta_expires_at` under `_meta_lock`; db adapter deletes the `MetaConnectionRow` in the session. `disconnect` calls `_require_active_organization()` first.
- [ ] **Step 4:** Same pytest command → PASS; `uv run --project dojo-core pytest dojo-core/tests/test_meta_store.py -v` (skips without PostgreSQL — report that).
- [ ] **Step 5:** Run export + generate scripts; `uv run --project backend pytest backend/tests -q` → all pass.

### Task 2: Android — disconnect call

**Files:**
- Modify: `android/app/src/main/java/com/dojo/aisomedo/api/DojoApi.kt`, `android/app/src/main/java/com/dojo/aisomedo/AppViewModel.kt`
- Test: `android/app/src/test/java/com/dojo/aisomedo/AppViewModelTest.kt`

**Interfaces:**
- Consumes: `DELETE /api/meta/instagram` → `StatusOut`.
- Produces: `DojoApi.disconnectInstagram(): StatusOut`; `AppViewModel.disconnectInstagram()` — `mutation("instagram") { state.instagram = response }`.

- [ ] **Step 1: Failing test** `disconnectInstagramClearsConnection`: fixture with `/api/meta/status` = `{"health":"healthy","ig_username":"dojo"}`, navigate SETTINGS, await `canConfigure("instagram")`; set `/api/meta/instagram` body `{"health":"not_connected"}` and status body to the same; call `disconnectInstagram()`; await `!busy`; assert `seen` has one `"DELETE /api/meta/instagram"` and `state.instagram?.health == "not_connected"`.
- [ ] **Step 2:** `cd android; ./gradlew :app:testDebugUnitTest --tests "*AppViewModelTest.disconnectInstagram*"` → FAIL (unresolved).
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Same command → PASS.

### Task 3: Android — branding upload survives picker return

**Files:**
- Modify: `android/app/src/main/java/com/dojo/aisomedo/AppViewModel.kt` (`uploadAsset`)
- Test: `AppViewModelTest.kt`

- [ ] **Step 1: Failing test** `brandingSelectionSurvivesPickerReturn`: like `brandingSelectionSurvivesReturnRefresh` (logo only) but mimic `MainActivity`: `setForeground(false)`, `runCurrent()`, `setForeground(true)`, `refresh()`, then `uploadAsset("logo_asset", byteArrayOf(1,2,3))`; await `!busy && livePhase == LIVE`; assert one `POST /api/settings/branding/assets` and `branding.logoAsset == "branding/assets/image.png"`.
- [ ] **Step 2: Failing test** `queuedBrandingSelectionDropsWhenNetworkLost`: same start, but before uploading set `network.value = NetworkStatus(false, 1)`; await `!networkConnected`; upload; restore network; await `!busy && livePhase == LIVE`; assert no `POST /api/settings/branding/assets`.
- [ ] **Step 3:** Run both → first FAILS (0 POSTs — confirms the root cause), second passes or fails; record which.
- [ ] **Step 4:** In `uploadAsset`, replace the `busy`-only wait with: wait while `networkConnected && (busy || livePhase in {CONNECTING, SYNCING})` (same generation/binding escape as today), then fall through to the existing `admit` check.
- [ ] **Step 5:** Both tests + existing `*Branding*` tests PASS.

### Task 4: Instagram step UI

**Files:**
- Modify: `android/app/src/main/java/com/dojo/aisomedo/onboarding/InstagramStep.kt`, `ui/SettingsScreen.kt` (panel icon), `ui/StartScreens.kt` (make `INSTAGRAM` path `internal` and add `internal val InstagramIcon = icon(INSTAGRAM)`), `res/values/strings.xml`
- Test: `androidTest/.../onboarding/OnboardingTest.kt`, `androidTest/.../ui/DojoAppTest.kt`

**Interfaces:**
- Consumes: `AppViewModel.disconnectInstagram()` (Task 2), `startOAuth`, `connectInstagramToken`, `selectAccount`, `checkOAuth`.
- Produces: `InstagramTokenForm(busy, active, onSubmit, canMutate = true)` now renders one row: token `OutlinedTextField` (tag `instagram-token`, label `instagram_token`) + `IconAction(label = instagram_connect, Icons.Default.Check)` enabled only when `canMutate && !busy && active && token.isNotBlank()`. Same clearing behavior as today.

- [ ] **Step 1: Strings:** `oauth_start` → "Yetkilendir"; add `instagram_access_token` = "Access Token", `instagram_unlink` = "Instagram bağlantısını kaldır", `instagram_unlink_warning` = "Kaydedilmiş Instagram erişim tokenı silinecek. Instagram zorunlu bir kurulum adımı olduğu için kurulum eksik sayılacak ve yeniden bağlanana kadar paylaşım yapılamayacak.", `instagram_unlink_confirm` = "Bağlantıyı kaldır", `instagram_profile` = "%1$s Instagram profilini aç".
- [ ] **Step 2: Update tests first:** `OnboardingTest` — replace `onNodeWithText("Token ile bağlan")` with `onNodeWithContentDescription("Token ile bağlan")`. `DojoAppTest` — `"Instagram ile yetkilendir"` → `"Yetkilendir"`. Add `instagramUnlinkAsksBeforeDeleting` to `DojoAppTest` (status healthy `dojo`): unlink icon (content description `instagram_unlink`) click → dialog text visible, no DELETE yet; confirm → one `DELETE /api/meta/instagram`.
- [ ] **Step 3: Implement `InstagramStep`:**
  - Connected = `instagram != null && health !in {"not_connected", "reconnect_required"}` and `igUsername != null`.
  - Account row (when `igUsername != null`): `TextButton`-styled link `@username` → `openUrl("https://www.instagram.com/${Uri.encode(username)}/")` with accessible label `instagram_profile`; `healthy` → `Icon(Icons.Default.CheckCircle, tint = Color(0xFF2E7D32), contentDescription = stringResource(R.string.healthy))`; otherwise `Text(statusLabel(health), color = error)`; then `IconAction(instagram_unlink, UnlinkIcon, canConfigure("instagram"))` → `AlertDialog` (confirm in error color → `model.disconnectInstagram()`, dismiss `cancel`).
  - `UnlinkIcon`: Material Symbols `link_off` path added to `DojoWidgets.kt` beside the other paths.
  - Not connected: `Row` of two `Modifier.weight(1f)` buttons. Yetkilendir: `Button` with `Brush.linearGradient(#F58529, #DD2A7B, #8134AF, #515BD4)` background, white `InstagramIcon` + label → `startOAuth(openUrl)`; disabled look when `!canConfigure("instagram")`. Access Token: `OutlinedButton` toggling `rememberSaveable var tokenOpen`; selected state shown with `secondaryContainer` fill and `semantics { selected = tokenOpen }`. When open: `InstagramTokenForm(state.busy, active, model::connectInstagramToken, canConfigure("instagram"))`.
  - Keep the attempt candidate buttons, `oauth_check` button and attempt status text below.
- [ ] **Step 4:** `SettingsScreen` instagram section icon → `InstagramIcon`.
- [ ] **Step 5:** `cd android; ./gradlew :app:compileDebugAndroidTestKotlin :app:assembleDebug` → BUILD SUCCESSFUL. If a device/emulator is attached (`adb devices`), run `./gradlew :app:connectedDebugAndroidTest --tests` for `OnboardingTest` and `DojoAppTest`; otherwise report not run.

### Task 5: Branding — stacked cards and open-in-app logo

**Files:**
- Modify: `android/app/src/main/java/com/dojo/aisomedo/onboarding/BrandingSteps.kt`, `res/values/strings.xml`, `res/xml/shared_files.xml` (comment only: images too)

- [ ] **Step 1:** Settings-frame cards (`frame != null && cards`): drop `horizontalScroll` and fixed `width(260.dp)`; render the two `Surface` cards in a `Column` (`fillMaxWidth`). Inside a card: existing header row, then a `Row(spacedBy 12.dp, CenterVertically)` holding `BrandingPreview(..., Modifier.size(72.dp))` and the duration field (`weight(1f)`). Offline note / pending note stay below.
- [ ] **Step 2:** `BrandingPreview` gains `modifier: Modifier = Modifier` and `onOpen: ((ByteArray) -> Unit)? = null`; keeps the last fetched bytes; when `onOpen != null` the image is `clickable(role = Role.Button, onClickLabel = open_image)`. Logo in settings passes `onOpen`: write bytes to `cacheDir/shared/logo-preview.<ext>` (ext from asset), `FileProvider.getUriForFile(context, "${context.packageName}.files", file)`, start `Intent.createChooser(Intent(ACTION_VIEW).setDataAndType(uri, "image/png|jpeg").addFlags(FLAG_GRANT_READ_URI_PERMISSION), null)`; on `ActivityNotFoundException` show `Toast(R.string.image_viewer_missing)`.
- [ ] **Step 3:** Strings: `open_image` = "Görseli aç", `image_viewer_missing` = "Görseli açabilecek bir uygulama bulunamadı."
- [ ] **Step 4:** `./gradlew :app:assembleDebug` → BUILD SUCCESSFUL.

### Task 6: Schedule info icon + consent version

**Files:**
- Modify: `onboarding/OnboardingScreen.kt` (`ScheduleStep`, `ConsentStep`), `ui/SettingsScreen.kt` (schedule actions), `ui/DojoWidgets.kt` (`TagIcon`)

- [ ] **Step 1:** `ScheduleStep`: remove `InfoNote(plan_help)`; when `header` add `InfoAction(stringResource(R.string.plan_help))` before the Kaydet `Button` in `StepHeading`. `SettingsScreen` schedule `actions`: `InfoAction(plan_help)` before the save `IconAction`.
- [ ] **Step 2:** `ConsentStep`: the version `Text` becomes a `Row(spacedBy 6.dp, CenterVertically)` with `Text(..., style = titleMedium, fontWeight = FontWeight.Bold)` then `Icon(TagIcon, null, Modifier.size(18.dp), tint = primary)`; heading semantics stay on the text. `TagIcon` = Material Symbols `sell`/`label` path.
- [ ] **Step 3:** `./gradlew :app:assembleDebug :app:testDebugUnitTest` → BUILD SUCCESSFUL, tests pass.

### Task 7: Verification

- [ ] `uv run --project backend pytest backend/tests -q` → pass.
- [ ] `uv run --project dojo-core pytest dojo-core/tests -q -k "meta"` → pass/skip (report skips).
- [ ] `cd android; ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin` → BUILD SUCCESSFUL.
- [ ] `git status` shows only intended files plus regenerated contract files.
