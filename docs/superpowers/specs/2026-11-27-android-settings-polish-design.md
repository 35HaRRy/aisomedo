# Android settings polish — design (approved 2026-11-27)

## Intent
Tidy the Android Settings step cards (and the shared setup-wizard steps): one-line Instagram connection with
unlink, a two-tab connect entry, a working logo upload, cards that fit without sideways scrolling, and small
visual fixes on Yayın Planı and Medya rızası.

## Goals
1. **Yayın Planı** — `plan_help` no longer renders inline. Settings: `InfoAction` in the panel header, left of the
   save icon (like reminders). Setup wizard: `InfoAction` in `StepHeading`, left of the "Kaydet" button.
2. **Instagram** (shared `InstagramStep`, so setup wizard too)
   - Settings panel icon: Instagram glyph (existing `INSTAGRAM` path in `StartScreens.kt`).
   - Connected: `@username` link → `https://www.instagram.com/<username>/` via `openUrl`; `healthy` → green check
     (accessible name "Sağlıklı"); other health → status label in error color; text-less unlink `IconAction` →
     `AlertDialog` → `model.disconnectInstagram()`.
   - Removed: "Instagram" heading, "Token ile bağlan" button row, "Instagram ile yetkilendir" button, always-visible
     token field.
   - `not_connected` / `reconnect_required` (or no status): two equal-width tab buttons.
     **Yetkilendir** (Instagram gradient, white logo) → `startOAuth`. **Access Token** (toggle) → reveals token
     field + authorize icon on one row; icon disabled while blank, else `connectInstagramToken`.
   - OAuth candidate buttons, "check result" button and attempt status text stay.
3. **Unlink (server)** — `DELETE /api/meta/instagram` → `DojoMetaConnection.disconnect(client_id)` → store
   `delete_active()` (db + memory, emits change), audit `meta.disconnected`; returns `not_connected` status.
   Android: `DojoApi.disconnectInstagram()`, `AppViewModel.disconnectInstagram()` via `mutation("instagram")`.
   Warning text says setup becomes incomplete and publishing stops.
4. **Logo** — tap preview → bytes written to `cacheDir/shared/` → `ACTION_VIEW` via FileProvider in a chooser.
   Bug: after the document picker the activity restarts, live reconnects and `uploadAsset` returns silently on
   `!admit(...)`. Fix: wait (bounded by session/binding) until writes are admitted again. Reproduce in a unit test
   first. Asset references are unique per upload, so header logo and preview refresh by key.
5. **Cards (option B)** — settings frame: cards stacked vertically, no horizontal scroll; each card has a header
   row (title + actions) and a row with a 72dp preview beside the duration field.
6. **Medya rızası** — "Rıza metni sürüm N" bold, followed by a tag icon.

## Non-goals
Web client changes; new health states; changing OAuth flow itself.

## Approaches
Only one sensible way per item: unlink needs a server endpoint (no existing way to delete the token); the logo
fix belongs in the shared upload path (also fixes cards); card layout B chosen by the user over side-by-side A
(A truncates titles/labels at 360dp).

## Builder's calls
Instagram gradient colors, tag icon choice, exact dialog strings, 72dp thumbnail size.
