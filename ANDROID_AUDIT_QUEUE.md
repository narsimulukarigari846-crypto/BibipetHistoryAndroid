# Android Audit Queue — Bibipet History

Status: audit in progress. Do not publish a final APK until every release-blocking item is reviewed and CI is green.

## Release-blocking audit queue

1. **WebView JavaScript bridge origin isolation**
   - Audit whether the legacy `addJavascriptInterface` bridge is exposed to subframes or untrusted content.
   - Replace it with an origin-scoped bridge where supported, or remove/restrict native bridge exposure without breaking the remote-control feature.
   - Add tests or an explicit compatibility-safe fallback.

2. **Navigation and external intents**
   - Verify official-site navigation, redirects, OAuth/login flows, external links, `intent:` URLs, downloads, camera and gallery flows.
   - Keep untrusted origins from accessing privileged native functionality.
   - Add regression coverage for allowed and blocked navigation cases.

3. **Background version-check reliability**
   - Verify WorkManager periodic scheduling, unique-work policy, constraints, retry/backoff, timeout behavior, persisted status and UI refresh.
   - Confirm that a background version check only detects a new version; it must not falsely claim that WebView content was applied.
   - Confirm manual Sync and Apply remain available and pending recovery is never overwritten.

4. **Recovery transaction and lifecycle**
   - Audit process death, app restart, rotation/recreation, WebView reload, redirect, delayed/stale callbacks and duplicate callbacks.
   - Verify SharedPreferences commit failures preserve pending recovery.
   - Verify primary/backup snapshot conflicts, corruption, cleanup interruption and completion-marker replay.
   - Expand deterministic JVM tests for policy decisions and add instrumentation tests where feasible.

5. **Snapshot JavaScript validation**
   - Check save/restore schema parity, malformed values, duplicate field identities, dynamic forms, radio/checkbox groups, multi-select, contenteditable, file/password exclusion and oversized data.
   - Ensure a partial restore never destroys the only valid snapshot.
   - Add focused regression tests.

6. **Network and HTTP behavior**
   - Verify connect/read/call timeouts, transient versus permanent failures, retry limits, stale cached responses and offline recovery.
   - Confirm status timestamps and last-check success flags are truthful.

7. **Release and APK integrity**
   - Verify Gradle wrapper/dependency versions, SDK compatibility, manifest permissions/provider paths, package/version metadata, signing configuration and artifact provenance.
   - Verify the final APK artifact is from the exact audited commit and installable build job.
   - Do not publish a release artifact before explicit final approval.

8. **Website–Android version/content synchronization**
   - Verify the Supabase version endpoint matches the currently published Render website version.
   - Confirm WebView reload applies current website content while preserving user form state.
   - Recheck Render/GitHub/Vercel deployment consistency and free-tier constraints; no paid deployment or service.

9. **Device-only validation (must be reported separately from CI)**
   - Test on a physical Android device: clean install, upgrade, offline/online transitions, process kill/restart, form recovery, camera/gallery, external links and IR remote availability.
   - Record device/API level and outcomes. CI success is not a substitute for these tests.

## Queue rules

- Work in small, reviewable commits; each commit must trigger the repository's Android CI.
- Inspect every failure and fix it before treating a later commit as validated.
- A green CI run validates only the jobs actually executed; it does not prove physical-device behavior.
- Keep the final APK unpublished until all release-blocking checks are complete and the user approves release.
