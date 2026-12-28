# Bibipet History — live update contract (implementation plan)

## Non-negotiable user experience
1. Website and app share one canonical content backend.
2. A normal content/media/configuration update must not require APK reinstall.
3. Fetch updates in the background. Do not reload the current screen, reset navigation, close a book, seek/restart media, or make a viewer wait.
4. Apply a compatible update only at a safe boundary (for example, after a page/section is opened or when a media item changes). Keep the currently displayed snapshot alive until then.
5. Publish immutable versioned snapshots atomically. A client must see either the old complete snapshot or the new complete snapshot, never a half-written one.
6. Keep the previous known-good snapshot and roll back if validation fails.
7. Cache metadata and recently used media only. Cache eviction must never delete cloud originals.
8. Do not hot-load arbitrary executable code. Native code/permission/security changes go through an official app release.

## Proposed read API (not yet deployed)
`GET /functions/v1/bibipet-content-manifest?channel=stable&platform=android`

Example response:
```json
{
  "schemaVersion": 1,
  "contentVersion": "2026-12-28T18:00:00Z-0001",
  "minimumAppVersion": 1,
  "publishedAt": "2026-12-28T18:00:00Z",
  "sections": [
    {"id":"books","version":"...","manifestUrl":"..."},
    {"id":"gallery","version":"...","manifestUrl":"..."},
    {"id":"music-player","version":"...","manifestUrl":"..."},
    {"id":"video-songs-player","version":"...","manifestUrl":"..."},
    {"id":"video-player","version":"...","manifestUrl":"..."}
  ],
  "assets": [],
  "checksum": "sha256:..."
}
```

The manifest should describe every public website section and its content revision. Every media record should include a stable ID, category, language, title, source/stream URL, thumbnail, license/attribution, and checksum where applicable. Video Player records must be validated to exclude music/song content, separate from Music Player and Video Songs Player.

## Proposed author-write API (not yet deployed)
Website admin and authorized app authoring use the same authenticated write service. It validates the editor's role, writes a draft revision, validates references/assets, then atomically publishes a new manifest pointer. Anonymous visitors have read-only access. Never trust user-editable profile metadata as an author role; use server-validated authorization.

## Safe client algorithm
- On launch/resume and periodic background work, request only the manifest revision/ETag.
- If unchanged, do nothing.
- If changed, download metadata and required small assets to a staging cache, verify schema and checksums, and keep the current screen's snapshot untouched.
- Atomically mark the new snapshot as available.
- Switch newly opened sections to the new snapshot; keep a currently open book/video/audio session pinned to its existing snapshot until the user naturally leaves it.
- If download/validation fails, retain the last-known-good snapshot and retry with backoff.
- Never clear cache while an asset is actively in use. Evict least-recently-used unpinned cache entries only.

## Rollout and rollback
- Add read endpoints first; do not alter existing website routes/actions.
- Test the new API in staging and compare its content inventory with the live website.
- Release the app client behind a feature flag.
- Enable one content section at a time; monitor errors, latency, and cache use.
- Roll back by restoring the previous manifest pointer. Keep old manifests/assets available during the rollback window.

## Current gap
The inspected existing Edge Function supports `public-feed`, `youtube-search`, `video-search`, and App Store actions among other visitor actions. It does not yet expose the complete versioned content manifest and safe two-way authoring contract described above. Do not claim full live parity until these endpoints, authorization, RLS/storage access, all section adapters, and real-device tests are completed.
