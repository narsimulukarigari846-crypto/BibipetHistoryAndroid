# Android Audit Queue — Bibipet History

Status: audit in progress. Do not publish a final APK until every release-blocking item is reviewed and CI is green.

## Release-blocking audit queue

1. **WebView JavaScript bridge origin isolation**
   - Audit whether the legacy `addJavascriptInterface` bridge is exposed to subframes or untrusted content.
   - Replace it with an origin-scoped bridge where supported, or remove/restrict native bridge exposure without breaking the remote-control feature.
   - Add tests or an explicit compatibility-safe fallback.

2. **Navigation and external intents** — source audit + CI policy/tests complete; device verification remains blocked.
   - Official HTTPS origin is enforced for WebView navigation, redirect fallback, Apply and pending-recovery URLs; untrusted frames are blocked.
   - Ordinary HTTP(S), `mailto:` and `tel:` top-level links are handed to external apps; `intent:`, JavaScript, file, content, data, blob, user-info URLs, nonstandard ports and mail-header line breaks are blocked.
   - JVM regression tests cover allowed and blocked schemes. CI #115–#117 passed tests and APK build.
   - **Still device-required:** OAuth/login hand-off and callback, external app availability, `target=_blank`, downloads, camera/gallery chooser, redirect behavior and lifecycle interruption. Do not mark these as physically tested.

3. **Background version-check reliability** — source audit complete; CI verification and device scheduling checks tracked separately.
   - WorkManager uses unique periodic work (`BibipetHistoryUpdate`), 12-hour interval, `UPDATE` policy and connected-network constraint.
   - HTTP client has 10s connect, 15s read and 25s call timeouts; unsuccessful HTTP, invalid JSON and exceptions set `last_check_ok=false` and return `Result.retry()`.
   - Explicit exponential retry backoff is 30 seconds (WorkManager applies its platform maximum); successful checks persist latest version, timestamp and success state. Background worker only detects versions; it does not claim WebView content was applied.
   - Manual Sync/Apply remain separate; pending recovery is not overwritten by the worker.
   - **Still device-required:** Doze, battery restrictions, force-stop, offline/online transitions, reboot persistence and actual periodic execution timing.

4. **Recovery transaction and lifecycle** — source review and WebView lifecycle hardening in progress; full acceptance remains blocked.
   - Existing recovery flow uses durable SharedPreferences commits for pending state and completion cleanup; stale restore callbacks are invalidated by a per-WebView run ID and URL matching; transient restore errors are bounded-retried.
   - Added WebView back/forward state save/restore through Activity instance state and explicit WebView disposal on AndroidView release / Activity destruction. CI #123 passed Unit Tests and APK Build.
   - **Limitations:** WebView `saveState/restoreState` does not guarantee preservation of live DOM form values. The app's explicit Apply snapshot path remains the reliable form-state recovery mechanism; rotation/process-death behavior still needs physical-device verification.
   - **Still required:** process kill/restart at each recovery transaction boundary, rotation during edit/restore, duplicate callback and delayed retry behavior, SharedPreferences commit failure simulation, and primary/backup conflict/cleanup interruption tests.

5. **Snapshot JavaScript validation** — bounded schema checks added; runtime/security audit remains in progress.
   - Save and restore validators now reject payloads over 2 MiB, more than 5,000 fields, and duplicate field indices; both paths validate the same core field types and snapshot metadata. Password and file inputs remain excluded.
   - Existing backup/primary validation and partial-restore cleanup rules remain in place. CI #125 passed Kotlin Unit Tests and APK Build; these jobs do not execute the embedded JavaScript in a real WebView.
   - **Remaining risks/tests:** duplicate DOM IDs/names and dynamic form identity, radio/checkbox groups, multi-select, contenteditable behavior and HTML sanitization, malformed localStorage, quota failures, and partial restore must be tested with a browser/WebView harness. The current published `index.html` has no static `contenteditable` elements, but the generic restore code still supports contenteditable HTML and must be reviewed before release.

6. **Network and HTTP behavior** — bounded response handling and HTTP failure classification added; source/CI checks passed, live network/device validation remains.
   - Shared OkHttp client uses 10s connect, 15s read and 25s call timeouts; automatic HTTP and HTTPS redirects are disabled for the version endpoint.
   - Version responses must be successful JSON from the exact pinned Supabase HTTPS host/path, without user-info or nonstandard ports. Responses are capped at 64 KiB even when Content-Length is missing or inaccurate; malformed, oversized, non-JSON and untrusted responses are rejected.
   - Worker and both foreground version checks now use the same bounded parser. HTTP 408, 429 and 5xx are retried; redirects and other 4xx responses are treated as permanent failures. Invalid JSON/network exceptions remain retryable. Request uses `Cache-Control: no-cache`; no OkHttp disk cache is configured.
   - Regression tests cover trusted endpoint, TLS/host/port/path restrictions, HTTP status handling, content type, redirect response and oversized payload. CI #127–#131 passed Unit Tests and APK Build.
   - **Still required:** controlled offline/online and captive portal testing, real Supabase endpoint headers/cache behavior, transient outage/recovery, retry scheduling under WorkManager constraints, and verifying website deployment/version changes against the live endpoint.

7. **Release and APK integrity** — CI artifact provenance improved; public release intentionally disabled; signed-release acceptance remains blocked.
   - CI pins Gradle 8.9 and Java 17 and builds with Android SDK 35 / build-tools 35.0.0. Repository currently has no Gradle Wrapper files; CI installs the pinned Gradle distribution directly. Package is `in.bibipet.history`, versionCode 3 / versionName 1.0.2, minSdk 26 / targetSdk 35.
   - Current CI output is `assembleDebug` (debug-key signed), not a production-signed release APK. It is uploaded only as a private, 7-day CI artifact. Public GitHub Release publishing has been removed from the workflow, including the former commit-message auto-publish path. Build job has read-only repository permission; no release write token is granted.
   - CI #133–#134 passed Unit Tests, APK build and private artifact upload. #134 verified the current workflow contains only the build-and-test job; no public release job ran.
   - **Release blockers:** no production signing config/key or signing-key custody/rotation procedure; no release build type/variant, checksum/signature verification, reproducible artifact attestation, wrapper distribution checksum, dependency lock/SBOM or pinned action commit SHAs. Do not publish or distribute this debug APK as final.
   - The current artifact is a CI test build only. A production-signed APK requires a separate approved signing setup and explicit release approval after the audit is complete.

8. **Website–Android version/content synchronization** — critical parity defects identified; one hosting deployment caught up; end-to-end synchronization remains BLOCKED.
   - GitHub `main` is version 57 at commit `d5488ed161c567f0d05cb19879c13c68522c6208`. Vercel Production is READY on the exact same commit.
   - Render was behind at version 56 / commit `302956c7828cd7dc1094dced864edcd41509652e`; the parity workflow #24 failed at the Render commit check. Triggered a free static-site redeploy; Render now reports a `live` deployment on exact GitHub commit `d5488ed161c567f0d05cb19879c13c68522c6208`. The next scheduled parity run / live `version.json` check is still required to confirm the published JSON version is 57.
   - **Website version UI defect:** current `index.html` still hardcodes `CURRENT="49"` and displays `LIVE · v49`, while GitHub `version.json` is 57. This can cause the live page to report a false update available. Version-history automation currently updates `version.json` but does not update these two `index.html` values.
   - **Supabase/Android version defect:** deployed Edge Function is active at version 157 but returns a fixed semantic `SITE_VERSION="20261230-video-songs-only-v2"`; the embedded page script contains another older `SITE_VERSION="20261228-heritage-poster-horse-audio-v3-youtube-search"`. The function's `SOURCE_URL` points to a Vercel deployment created 2026-12-27, older than current Production commit from 2026-12-30. Thus the app/API version and current website version 57 are not a single source of truth, and the page-content source may be stale.
   - **Next required:** define one deployment-aware version source; update version-history automation to keep the visible badge/checker in sync; make Android version endpoint reflect the exact Render content version; update/verify Edge Function page source; then pass the scheduled `Sync To All` checks for exact Render commit, Vercel version, Render version and Supabase version. No paid services introduced.

9. **Device-only validation (must be reported separately from CI)**
   - Test on a physical Android device: clean install, upgrade, offline/online transitions, process kill/restart, form recovery, camera/gallery, external links and IR remote availability.
   - Record device/API level and outcomes. CI success is not a substitute for these tests.

## Queue rules

- Work in small, reviewable commits; each commit must trigger the repository's Android CI.
- Inspect every failure and fix it before treating a later commit as validated.
- A green CI run validates only the jobs actually executed; it does not prove physical-device behavior.
- Keep the final APK unpublished until all release-blocking checks are complete and the user approves release.


## Additional comprehensive audit queue

10. **Android manifest and permission minimization** — manifest source review and hardening applied; physical chooser/device tests remain.
    - Manifest requests only INTERNET, ACCESS_NETWORK_STATE and TRANSMIT_IR; consumer IR hardware is optional. Camera/gallery use external picker/camera intents and temporary FileProvider URI grants, so no broad storage or CAMERA runtime permission is declared.
    - Only MainActivity is exported, with the launcher MAIN/LAUNCHER filter. FileProvider is explicitly non-exported and grants temporary URI permissions.
    - FileProvider exposes only app cache `images/` (not filesDir, external storage or the whole cache). Camera chooser grants read/write URI access to the selected camera intent.
    - Changed `android:allowBackup` from true to false to avoid copying app-private sync/recovery preferences across backup/restore; set `android:usesCleartextTraffic=false` explicitly. HTTPS-only WebView and version API policies remain in code.
    - CI #137 passed Unit Tests, APK build and private artifact upload.
    - **Still required:** verify manifest merger output, Android 12+ backup/device-transfer behavior, camera/gallery permission and URI grants on physical devices, cancellation/repeated chooser lifecycle, and confirm no future library adds permissions or exported components. No physical-device test claimed.

11. **Data privacy and local storage** — source hardening and explicit user clear control CI-verified; retention semantics documented; runtime/storage isolation checks remain release blockers.
    - App SharedPreferences store sync/recovery metadata (installed version, pending URL/version/flag, last check timestamp/result). Password and file input values are excluded from Apply snapshots. No auth tokens or password values were found in Android source preferences/logging, and no analytics calls were found in app source.
    - Apply snapshots are stored in the official website origin's WebView localStorage and contain non-password/non-file form values, field IDs/names, checkbox state and scroll position. Primary/backup are removed after a verified successful restore; conflict, partial or failed restore deliberately retains them to avoid silent data loss.
    - **Retention policy:** recovery snapshots remain only until verified successful restore or explicit user action through **Recovery Clear**. There is no time-based expiry, because silently expiring an unfinished recovery could destroy user-entered form data. The clear action is irreversible and is confirmed in an AlertDialog.
    - **Clear control commit `3ac1f0334d07a9e6d90cf3604dc9f572ce3463a6`:** added Recovery Clear; it is restricted to the official HTTPS origin, removes only `__bibipet_sync_snapshot`, `__bibipet_sync_snapshot_backup`, `__bibipet_sync_restore_complete` and Android pending-recovery metadata, and verifies localStorage removals. It explicitly leaves visitor details and unrelated website data untouched. **CI #171 SUCCESS** — run ID `52876529413`; complete job, unit tests, debug APK build and private artifact upload passed.
    - **Callback race hardening commit `203c74f6af4b4ec3b71f2d76f8ad2592f102812b`:** cancels pending/delayed restore callbacks and invalidates the active restore run before clearing data, preventing a stale restore callback from acting on the cleared snapshot. CI #172 SUCCESS.
    - **Contenteditable hardening commit `aadafe2f63b465305cc999364929315caf361ede`:** save and restore use `textContent`, not executable `innerHTML`. CI #169 passed.
    - **Backup policy:** `android:allowBackup=false` prevents Android app backup from copying private app data; pending recovery is not expected to migrate via Android backup.
    - **Still required:** verify WebView localStorage deletion on Android app-data clear/uninstall, confirm no account-switch/logout can reuse a previous account's snapshot (no account-bound snapshot identity is implemented in the wrapper), and execute browser/WebView storage quota, clear-failure and restore-conflict tests. No physical-device or multi-account runtime tests claimed.

12. **Web content trust and browser hardening** — explicit WebView local-file restrictions added; CI passed; runtime redirect/subresource/device validation remains.
    - JavaScript and DOM storage remain enabled because the official site and Apply/restore require them. Safe Browsing is enabled; mixed content is NEVER_ALLOW; JavaScript auto-popup and multiple windows are disabled.
    - Explicitly disabled `allowFileAccess`, `allowFileAccessFromFileURLs` and `allowUniversalAccessFromFileURLs`. Kept `allowContentAccess=true` for user-selected `content://` images through the file chooser; FileProvider remains cache/images-only.
    - WebView top-level navigation and native bridge are restricted to the exact official HTTPS origin; external HTTP(S), mailto and tel links are handed to external apps under the safe-navigation policy; dangerous schemes and untrusted subframes are blocked. TLS errors cancel.
    - CI #140 passed Unit Tests, APK build and private artifact upload.
    - **Still required:** test actual redirects and subresources, target=_blank and popup attempts, content URI upload after file-access restriction, certificate error handling, captive portal, WebView versions and any CDN/third-party origins the current site needs. CI does not prove browser runtime behavior.

13. **File chooser, camera and downloads**
    - Test cancel, repeated chooser launches, lifecycle interruption, permission denial and callback cleanup.
    - Validate MIME types, multiple selection, large files, URI readability and temporary file cleanup.
    - Audit downloads for untrusted file types and safe destination handling.

14. **App lifecycle, memory and performance**
    - Check Activity recreation, background/foreground transitions, process death, WebView disposal and callback/listener cleanup.
    - Look for leaks, duplicate workers, runaway retries, unbounded queues and large snapshot memory use.
    - Check startup time, WebView load behavior, scrolling and low-memory handling.

15. **Accessibility, localization and UI states**
    - Verify Telugu and English text, font scaling, TalkBack labels, touch target sizes, contrast and keyboard navigation.
    - Ensure loading, offline, retrying, pending recovery, conflict and failure states are understandable and actionable.
    - Check narrow screens, landscape, display cutouts and system font-size changes.

16. **Compatibility matrix**
    - Establish minimum/target SDK and test the supported Android API range, including older WebView versions.
    - Verify behavior when Android System WebView or Chrome is disabled/outdated.
    - Check device rotation, low storage, battery restrictions and background execution limits.

17. **Dependency and build supply-chain audit** — version inventory/source review complete; CI action pinning applied; Gradle wrapper, dependency locking and vulnerability scan remain open.
    - Android Gradle Plugin `8.7.0`; Kotlin Android/Compose plugins `2.0.21`; CI Gradle distribution `8.9`; Java `17`; compile/target SDK `35`, min SDK `26`.
    - Direct libraries are declared with explicit versions: Compose BOM `2024.12.01`, Activity Compose `1.10.0`, Core KTX `1.15.0`, Lifecycle `2.8.7`, WorkManager `2.10.0`, WebKit `1.12.1`, OkHttp `4.12.0`, Coroutines `1.9.0`, JUnit `4.13.2`, org.json `20240303`. Transitive resolution is not locked and no dependency verification metadata/SBOM is present.
    - **CI action pinning commit `0d1fcb7af57b86d3efa23b4babf0ddbb9d2264f2`:** replaced mutable major-version tags with full commit SHAs for checkout, setup-java, setup-android, Gradle setup-gradle (v4.4.3), and upload-artifact. The SHA values were resolved from the corresponding upstream v4 tags; **CI #174 SUCCESS** to verify the pinned workflow still runs.
    - **Remaining blockers:** repository has no Gradle Wrapper or distribution checksum; CI installs Gradle 8.9 via setup-gradle. No dependency lockfiles, Gradle dependency-verification metadata, license/SBOM report, or automated vulnerability scan. Need verify direct and transitive dependency advisories and reproducible build inputs before release. No secrets are configured in this build workflow; permissions remain `contents: read`.
    - **CI-only scope:** pinning prevents mutable action-tag drift but does not by itself prove upstream action code is vulnerability-free or guarantee reproducible APK bytes.

18. **Automated test quality** — JVM regression coverage exists for sync parsing, navigation/bridge policies and callback lifecycle policy; Android lint added to CI; instrumentation/E2E and JavaScript runtime coverage remain release blockers.
    - Current unit-test suite contains `UpdateSyncTest.kt` and `WebViewCallbackPolicyTest.kt`; no `app/src/androidTest` instrumentation suite is present.
    - Existing tests cover trusted/untrusted origins, external navigation schemes, version response parsing/status/size limits, restore completion policy, retry limits and stale WebView callback policy.
    - **CI change commit `f95314d7db0ede623138a8432b4f3b806082e158`:** added a dedicated `gradle lintDebug` step between JVM tests and APK build. **CI #176 SUCCESS**; inspect lint output and fix any source or manifest findings before marking it passed.
    - **Remaining blockers:** no instrumented WebView tests, no browser execution of embedded snapshot JavaScript, no physical-device/E2E tests, no coverage report or mutation testing, and no verified tests for storage clear failures, snapshot conflict/recovery interruption or account switching. Keep these as unverified until suitable test harness/device coverage exists.

19. **Crash, diagnostics and observability** — privacy-safe user-facing error messages hardened; crash capture/export and device validation remain open.
    - **Source hardening commit `a1481558f63f1bc9d0bb9eefb988053f5fa494cd`:** replaced raw exception-message interpolation in both Sync failure UI paths with a generic actionable network/retry message. This avoids displaying exception strings that could contain sensitive URL/query or backend details. CI verification is pending.
    - The app currently has no third-party analytics or paid crash-monitoring integration. Keep this privacy-minimal default; do not introduce remote telemetry without explicit user consent and a clear disclosure.
    - **Remaining blockers:** no structured, user-exportable diagnostic report; no crash/ANR capture; no physical-device fault-injection or lifecycle crash tests. If diagnostics are added, collect only app version, Android/WebView versions, coarse error category and timestamps; exclude form contents, tokens, full URLs/query strings and personal identifiers.

20. **Remote-control / IR feature audit**
    - Verify supported device/brand claims match actual implemented code profiles.
    - Ensure unsupported devices receive a clear limitation message and no false success.
    - Test the native bridge boundary and actual IR hardware output on a compatible physical device; CI cannot validate emitted infrared signals.

21. **Website endpoint and cache correctness**
    - Verify version endpoint response schema, content type, cache headers, HTTPS, error responses and behavior during deployment.
    - Confirm app does not interpret stale, malformed or partial responses as a newer installed version.
    - Test website deployment during an in-progress recovery without losing the user's saved state.

22. **Release governance and rollback**
    - Define release versioning, changelog, artifact checksum, signing-key handling and rollback procedure.
    - Verify the previous stable APK remains identifiable and recoverable.
    - Publish only from the audited commit after explicit user approval; do not expose signing secrets.

23. **Final end-to-end acceptance**
    - Run a clean-install and upgrade test, complete recovery test, background/manual sync test and offline/resume test.
    - Verify all CI jobs and APK artifact metadata against the exact release commit.
    - Maintain a clear list of passed, failed, blocked and device-only checks; do not label blocked checks as passed.

## Additional queue rules

- Record any test that cannot run in CI as blocked/device-required, not passed.
- Do not introduce paid services, deployment tiers or usage charges without explicit approval.

24. **CI workflow completeness, coverage and reproducibility** — inventory updated through CI #151; substantial coverage gaps remain release-blocking.
    - GitHub Actions REST API checked on 2026-12-31: **148 run records** currently exist through run number #159. Latest run **#159 Success**, run ID **52872827408**, commit **5cc5210eb9a5ce8794fc7bdd9014f0389b76a7fc**. URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52872827408. The #159 `build-and-test` job and all steps (including unit tests, debug APK build and private artifact upload) completed successfully.
    - #145 job inspected: all steps Success — Checkout, Java 17, Android SDK setup/package install, Gradle 8.9, official icon fetch, `gradle testDebugUnitTest`, `gradle assembleDebug`, and private 7-day CI APK artifact upload. This is CI validation only, not physical-device or production-signed release validation.
    - Current full two-page Actions API inventory after #159: **143 records = 125 Success, 18 Failure, 0 In Progress, 0 Queued, 0 Cancelled, 0 other**. Run-number gaps in the #1–#158 sequence remain #1–#10, #13, #14, #24, #26, #30 and #47 (16 absent records); absence does not prove deletion or outcome. Historical failures: #75, #76, #87–#97, #108, #111, #112, #114 and #122. Keep failure history intact; later successes do not erase original failures.
    - Run numbers absent from the current API inventory (1–151): **#1–#10, #13, #14, #24, #26, #30 and #47** (16 missing records). These are absent from the API response; deletion is only one possible explanation and cannot be proven from this inventory alone. Do not mark them as failed or successful.
    - Exactly one workflow file exists: `.github/workflows/main.yml`. It triggers on pushes to `main` with selected path filters and manual dispatch only; no `pull_request`, scheduled, tag/release or reusable workflow trigger is configured. Path filters include `app/**`, `gradle/**`, root `*.gradle.kts`, `gradle.properties`, this workflow and this queue.
    - Missing CI checks: Android Lint; Kotlin/static analysis; dependency vulnerability and license scan; dependency lock/SBOM; instrumentation or emulator UI tests; merged-manifest assertions; release variant and signing verification; APK checksum/signature provenance; test report retention; automated website/API parity check; PR validation.
    - No explicit job timeout, workflow concurrency/cancel policy, CI failure notification or scheduled health/parity run is configured. The workflow has a single build-and-test job.
    - Actions use mutable major tags (`actions/checkout@v4`, `actions/setup-java@v4`, `android-actions/setup-android@v4`, `gradle/actions/setup-gradle@v4`, `actions/upload-artifact@v4`). The icon is fetched from the mutable website `main` branch with no pinned commit or checksum. These reduce reproducibility and supply-chain assurance.
    - **Required before release:** decide PR validation and branch protection/required checks; add free-tier lint/static/dependency/license/security checks; add emulator/instrumentation only if free runner capacity permits; pin actions to reviewed full commit SHAs; pin/checksum the icon input or store it in the Android repository; add job timeout/concurrency, test reports and failure notification; add scheduled endpoint/version parity monitoring; verify path filters include every build input. No paid runners/services.


25. **CI branch protection, pull-request validation and trigger coverage** — newly identified governance gap; must be checked before release.
    - Current workflow runs on selected-path pushes to `main` and supports manual dispatch. It does not run automatically for pull requests or feature branches, so a proposed change can reach review without the same automated build/test gate.
    - No repository branch-protection/ruleset evidence has yet been collected to prove that successful Android CI is required before merging to `main`. Treat this as unverified, not as proof that branch protection is disabled.
    - Audit every Android build input and generated input against the workflow path filters, including future `buildSrc/**`, `build-logic/**`, scripts, local composite builds, workflow helper files and any generated source/resource directories. Ensure changes to these inputs cannot silently bypass CI.
    - Required: inspect repository rulesets/branch protection; add PR validation with safe read-only permissions; define required status checks and merge policy; test path-filter behavior with representative changes; ensure manual dispatch runs against the intended ref and cannot publish a public APK.
    - Use only free GitHub features and existing runners; do not enable paid products or billing.
    - Status: **Release-blocking / repository-settings verification required**. Do not claim branch protection is absent until settings are actually inspected.


### CI #146 and #147 verification (2026-12-31)
- **#146 Success** — run ID `52853602698`, commit `c8b8da6ad04ca4d67cf64f3e222465554c5cc3da`.
- **#147 Success** — run ID `52853776698`, commit `408001054d9f9a654850edd8ef309eb9bdef8c2d`.
- Both runs were independently inspected through the GitHub Actions API. The `build-and-test` job completed successfully in each.
- In both runs, Java 17 setup, Android SDK setup, Gradle setup, official app icon fetch, `gradle testDebugUnitTest`, `gradle assembleDebug`, private CI APK artifact upload, and all post-job cleanup steps completed successfully.
- #146 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52853602698
- #147 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52853776698
- These results establish CI/build/test success only; they do not establish physical-device, release-signing, Play Store or production acceptance.


### File chooser and camera lifecycle audit — 2026-12-31
- Reviewed MainActivity chooser handling, camera temp-file creation, FileProvider scope and activity destruction.
- Added cleanup in MainActivity.onDestroy(): complete any outstanding WebView chooser callback with null, delete an unfinished temporary camera capture, and clear its URI/file references before releasing the WebView.
- Code commit: 59555c9e5ece2001b99f388f12dad764fe49f092.
- The existing chooser supports image MIME type, multiple gallery selection, camera output through a cache-only FileProvider URI, and deletes cancelled camera files. Old camera files are also pruned after 24 hours on the next chooser launch.
- Still blocked/device-required: rotation/process death while chooser is open, camera/gallery cancellation and repeated launches, actual URI grants/readability, multi-select behavior, large images, MIME filtering, and WebView callback delivery after lifecycle recreation. Activity recreation may invalidate the original WebView callback; do not claim this flow is fully solved without device testing.
- Downloads are not implemented as a dedicated download flow; verify the site does not expose downloads requiring native handling before release.
- CI for the cleanup commit has been triggered by the app source push; record its result only after inspecting the Actions run.

- Additional source finding: WebChromeClient currently ignores FileChooserParams and always launches an image-only chooser (image/*). This is consistent with the current photo-upload path but is not a generic file chooser; confirm all site upload controls are image-only. A dedicated DownloadListener/download destination policy is not present, so any website download flow remains unsupported and must be checked before release.


### CI #148–#151 verification (2026-12-31)
- **#148 Success** — run ID 52854177892, commit f26af304efecd729695198d8808e3f1e61c8d6f1.
- **#149 Success** — run ID 52854294957, commit 59555c9e5ece2001b99f388f12dad764fe49f092.
- **#150 Success** — run ID 52854314164, commit ff778a03fa9b56d5ca1cd79857d23aa8d0edf0e1.
- **#151 Success** — run ID 52854342604, commit 2afde10a145e5b5d993ecc382f1a0113cdef528c.
- Inspected all four Actions jobs. Each completed the Java/Android SDK/Gradle setup, official icon fetch, Unit Tests, Debug APK build, private 7-day CI artifact upload and cleanup successfully.
- Inventory refreshed across both Actions API pages: 135 records; 117 Success, 18 Failure, zero active runs; 16 run numbers remain absent from the API listing. Absence does not prove deletion or outcome.
- CI success is not physical-device validation or production release acceptance.


### App lifecycle, memory and performance audit — 2026-12-31
- Reviewed Activity/WebView lifecycle, Compose AndroidView ownership, WebView destruction, delayed recovery callbacks, and current build configuration.
- Added Activity foreground/background handling: call WebView.onResume() from Activity.onResume() and WebView.onPause() from Activity.onPause(), so WebView rendering/timers pause when the app leaves the foreground and resume when it returns.
- Code commit: c2fb91fccf75c2b9be56fca9f3f23a23fc320e93.
- Existing release path stops loading and destroys the WebView when AndroidView releases it and on Activity destruction; callback cleanup is handled in Activity destruction.
- **Still blocked/device-required:** background/foreground transitions during network loads, rotation and process death, low-memory pressure, repeated navigation and long sessions, renderer process termination/recovery, large media pages, battery/CPU behavior, and memory profiling on supported physical devices.
- Source review gap identified and addressed in source commit #155: an onRenderProcessGone handler removes/destroys the dead WebView, preserves durable recovery preferences and asks Compose to create a fresh WebView. CI #155 is still in progress at the latest inventory snapshot; physical renderer-crash/recreation testing remains blocked/device-required. A separate delayed-recovery-runnable cleanup gap on AndroidView/Activity release remains open.
- No performance or memory benchmark is claimed from CI; the CI build/test workflow does not run Android instrumentation or physical-device profiling.


### CI inventory refresh — 2026-12-31 (latest Actions API check)
- Queried both GitHub Actions API pages. The API currently reports **140 workflow-run records** through run number #156.
- Current observed totals after completion: **123 Success, 18 Failure, 0 In Progress, 0 Queued**. **#155 SUCCESS** (run ID `52870836660`, commit `866e08c4e7c62eddff7281e6f7e3ed8dffcce260`, “Recover WebView after renderer process termination”); **#156 SUCCESS** (run ID `52871043345`, commit `c569ba5a9d22bb7407cb448782a7f699187e9855`, “Refresh CI inventory and expand WebView lifecycle audit”); **#157 SUCCESS** (run ID `52871067143`, commit `de03295ae1489a6a8ea8e6d3826e86f93c9fc32b`, “Correct complete Actions inventory snapshot”). All three have a completed `build-and-test` job and no failed steps.
- Latest completed runs verified in this refresh:
  - **#152 Success** — run ID `52870215918`, commit `381cd7ad836872ee65a62544980d64bc4c2b1be0`.
  - **#153 Success** — run ID `52870261512`, commit `c2fb91fccf75c2b9be56fca9f3f23a23fc320e93`.
  - **#154 Success** — run ID `52870272709`, commit `28b30a62b784c5981ce4bea1d45eae0ca48bb0ae`.
  - Each of #152–#154 has one completed `build-and-test` job with no failed steps. #153 pauses/resumes WebView with Activity lifecycle; #154 records the lifecycle/performance audit.
  - #152 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52870215918
  - #153 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52870261512
  - #154 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52870272709
- **Run numbers absent from the current API listing (1–156):** #1–#10, #13, #14, #24, #26, #30 and #47 (16 missing records). Absence from the API listing does not prove deletion or reveal outcome. Do not classify these as failures or successes.
- Historical failures remain **18** and must remain in the audit record; later green runs do not erase the historical results.
- The #155 source change adds a WebView renderer-process-gone handler that destroys the dead WebView, increments a Compose generation to recreate it, preserves durable recovery preferences, and cancels its tracked delayed restore callback on renderer death/navigation. This is source-level handling only until CI finishes and physical-device crash/recreation testing is completed.
- A further source-level lifecycle gap was identified: Activity/AndroidView release destroys the WebView, but the delayed recovery runnable is currently tracked inside the anonymous WebViewClient and is not explicitly cancelled from the shared `releaseWebView()` path. Track and resolve this before closing lifecycle audit item 14. Also verify asynchronous `evaluateJavascript` callbacks arriving after WebView release/Activity recreation.
- Current run inventory is a snapshot through #157. This queue update will trigger another CI run; refresh the inventory again after that run completes.


26. **WebView delayed callback and asynchronous result cleanup** — newly identified lifecycle sub-audit; release-blocking until fixed and verified.
    - The WebViewClient tracks a delayed restore Runnable and cancels it on page navigation and renderer termination.
    - The shared Activity `releaseWebView()` path stops loading and destroys the WebView but does not currently have access to/cancel the WebViewClient's tracked delayed restore Runnable.
    - Review all `evaluateJavascript` callbacks and Activity/Compose state writes for callbacks that may arrive after WebView release, Activity destruction or generation replacement.
    - Source hardening committed: `384fc0d59437950184902df00aff80b90440061e` adds an idempotent Compose-owned cancellation hook for the WebViewClient's delayed restore Runnable and invokes it from AndroidView `onRelease` before releasing the WebView.
    - Async-result guard committed: `773139a69821e3433e2744ab3bb8f2ee11491ce0` adds `shouldAcceptWebViewCallback` and checks current WebView identity plus Activity destruction state before processing both Apply-save and restore `evaluateJavascript` results.
    - Regression test committed: `748fbee38e5d509efa8e64b153c9744a24e302ff` adds JVM coverage for current/stale WebView and live/destroyed Activity combinations.
    - These commits triggered Android CI #161–#163. All three completed Failure; detailed compile diagnostics are recorded below. Do not mark source hardening CI-verified.
    - Device-required: rotate, background/foreground, kill/restart and induce renderer termination while restore callbacks are pending. Verify no stale UI writes, duplicate restore, leaked Activity/WebView or loss of pending recovery. The JVM policy test does not exercise actual Android WebView callbacks.
    - Status: **Source hardening committed / CI failed / fix required / physical-device validation still blocked**.


### Verified CI #155–#157 completion
- **#155 SUCCESS** — https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52870836660
- **#156 SUCCESS** — https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52871043345
- **#157 SUCCESS** — https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52871067143
- Each run has one completed `build-and-test` job and zero failed steps. This validates the CI unit-test and debug-APK build workflow only; physical-device testing remains outstanding.


### Verified CI #158 and complete inventory refresh
- Queried both pages of the GitHub Actions REST API (`per_page=100`, pages 1 and 2); all **142 returned run records** were included in the inventory calculation.
- Current totals: **124 Success, 18 Failure, 0 In Progress, 0 Queued, 0 Cancelled, 0 other**. No workflow run is currently active or waiting in the returned inventory.
- **#158 SUCCESS** — run ID `52872372694`, commit `e2e7151a87a5610564315b697cdbadb6df2ec6b8`, title “Record verified CI #155 through #157 success”. Its sole `build-and-test` job completed successfully; all listed steps passed, including Android unit tests, installable debug APK build, private CI artifact upload and post-job cleanup.
- #155, #156 and #157 also remain successful. Historical 18 failures remain recorded; they are not erased by later green runs.
- Run-number gaps through #158: #1–#10, #13, #14, #24, #26, #30 and #47 (16 absent records). API absence alone cannot establish whether those runs were deleted or what their outcomes were.
- CI #158 is a debug CI build/test artifact only. No production-signed release or physical-device validation is established.
- This queue update itself may trigger another run; refresh the Actions API after it appears and record its actual outcome rather than assuming success.


### Verified CI #159 — 2026-12-31
- **#159 SUCCESS** — run ID `52872827408`, commit `5cc5210eb9a5ce8794fc7bdd9014f0389b76a7fc`.
- Inspected the completed `build-and-test` job and all steps: Java 17, Android SDK, SDK package install, Gradle, official icon fetch, `testDebugUnitTest`, `assembleDebug`, private 7-day CI artifact upload and post-job cleanup. Every step completed successfully.
- Full Actions API inventory now reports **143 records: 126 Success, 22 Failure, 0 active, 0 queued, 0 cancelled**. Historical failures remain in the record.
- #159 URL: https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52872827408
- This verifies CI tests and a debug APK build only, not physical-device testing or production signing.


### Verified CI #160 and WebView callback hardening — 2026-12-31
- **#160 SUCCESS** — run ID `52873104387`, commit `66405179b45b5e5abf39a065bde4e9e4e457b3f7`; https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873104387
- Inspected the complete `build-and-test` job: Java 17, Android SDK/package installation, Gradle, official icon fetch, Android unit tests, installable debug APK build, private CI artifact upload and cleanup all succeeded.
- Latest Actions API refresh after the three item-26 source/test commits reports **146 records: 126 Success, 18 Failure, 2 Queued, 0 In Progress, 0 Cancelled**. #161 (run ID `52873654817`, source cancellation hook) and #162 (run ID `52873659633`, stale-callback policy/test) were queued at the time of inspection. Recheck both before recording final outcomes.
- #160 success is CI-only validation; it does not establish device lifecycle behavior.

### Remaining CI review queue — refreshed 2026-12-31
- Queried both pages of the GitHub Actions API. Current inventory: **148 workflow-run records** through #164; **126 Success, 22 Failure, 0 In Progress, 0 Queued, 0 Cancelled**. All returned records are completed.
- Latest verified success: **#160 SUCCESS**, run ID 52873104387, commit 66405179b45b5e5abf39a065bde4e9e4e457b3f7.
- **New failures requiring review/fix:**
- **#161 FAILURE** — run ID 52873654817, commit 384fc0d59437950184902df00aff80b90440061e: Kotlin compile failed. MainActivity.kt:310 and :510 could not resolve shouldAcceptWebViewCallback because the policy helper was committed afterward; :381 cannot infer lambda parameter type and reports unresolved view. Unit-test step failed; APK build/upload skipped. https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873654817
- **#162 FAILURE** — run ID 52873659633, commit 773139a69821e3433e2744ab3bb8f2ee11491ce0: Kotlin compile failed at MainActivity.kt:381 (cannot infer parameter type; unresolved view). Unit-test step failed; APK build/upload skipped. https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873659633
- **#163 FAILURE** — run ID 52873663980, commit 748fbee38e5d509efa8e64b153c9744a24e302ff: same :381 compile error. Unit-test step failed; APK build/upload skipped. https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873663980
- **#164 FAILURE** — run ID 52873694233, commit d576f17d3c697944324e834e43106f75b78dde57: same :381 compile error; queue documentation commit did not validate the source changes. Unit-test step failed; APK build/upload skipped. https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873694233
- The failure is not a test assertion: the Run Android unit tests step fails during Kotlin compilation. All setup steps succeed, and APK build plus artifact upload are skipped. The concrete unresolved view reference is in the WebViewClient init cancellation closure; it must capture/use the correct WebView instance explicitly or move cancellation ownership to a scope that has that instance. The policy-helper ordering explains the additional #161 unresolved helper errors; #162 onward include the helper but still fail at the closure.
- Existing historical failure IDs remain preserved: #75, #76, #87–#97, #108, #111, #112, #114 and #122. New #161–#164 raise the failure total from 18 to 22. Later successes do not erase failure history.
- API run-number gaps remain #1–#10, #13, #14, #24, #26, #30 and #47 (16 absent records); absence does not prove deletion or outcome. These are not active/pending runs.
- **User review focus:** inspect #161–#164 and the line-381 callback-cancellation implementation before treating item 26 as passed. The queue also retains separate physical-device-required validations and other release blockers. No final APK is approved or published.


### Verified CI #165–#166 — callback cancellation fix (2026-12-31)
- **#165 FAILURE** — run ID `52873978876`, commit `13f160f0ec75d1e8f8071da2ad7ae49ae0001c23`; https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52873978876
- Inspected the completed `build-and-test` job log. Kotlin compilation failed at `MainActivity.kt:381:57` (cannot infer callback parameter type) and `:381:61` (unresolved reference `view`). Unit-test step failed before tests could run; APK build and artifact upload were skipped.
- **#166 SUCCESS** — run ID `52874029313`, commit `7c04ad5d7b976432b808cc6d7bd5fc27d13d8526`; https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52874029313
- Inspected the completed `build-and-test` job: Java 17 setup, Android SDK configuration/package install, Gradle, official icon fetch, Android unit tests, installable debug APK build, private CI artifact upload and cleanup all succeeded.
- The #166 source fix resolves the Kotlin compile issue sufficiently for the full CI job to pass. Treat the callback cancellation implementation as **CI-verified**, not physically device-verified.
- Item 26 remains **source hardening + JVM/CI verified / physical-device validation blocked**. Rotation, process death, background/foreground and renderer-termination tests with callbacks pending still require real-device validation.
- CI inventory through #166: **150 returned workflow-run records: 127 Success, 23 Failure, 0 In Progress, 0 Queued, 0 Cancelled**. Historical failures remain in the inventory and are not erased by later successes. This count is a snapshot of the API records retrieved at this time.
- No final APK is approved or published; #166's APK is a private CI artifact only.


### Verified CI #167 SUCCESS — 2026-12-31
- **#167 SUCCESS** — run ID `52874450497`, commit `812341a7053401e6cbb0ade2e6d9f6d8b36a637c`; https://github.com/narsimulukarigari846-crypto/BibipetHistoryAndroid/actions/runs/52874450497
- Inspected the completed `build-and-test` job. Java 17, Android SDK configuration/package installation, Gradle, official icon fetch, Android unit tests, installable debug APK build, private CI artifact upload and cleanup all succeeded.
- CI inventory through #167: **151 returned workflow-run records: 128 Success, 23 Failure, 0 In Progress, 0 Queued, 0 Cancelled**. Historical failures remain in the record; later successes do not erase them.
- #166 remains SUCCESS (run ID `52874029313`). #165 remains FAILURE (run ID `52873978876`).
- #167 validates CI tests and debug APK build only; it is not a production release and does not replace physical-device testing.
- No final APK is approved or published.


### CI status after #167 and privacy hardening
- **#166 SUCCESS** — run ID `52874029313`; **#167 SUCCESS** — run ID `52874450497`. Both were inspected; their complete build-and-test jobs passed.
- The latest verified inventory through #167 was 151 records: 128 Success, 23 Failure, no active/queued runs.
- New privacy hardening commit `aadafe2f63b465305cc999364929315caf361ede` changes contenteditable snapshot handling from `innerHTML` to text-only `textContent`. Its CI run must be inspected before marking the change CI-verified.
- Remaining item 11 blockers: user-visible clear-recovery-data control and an explicit retention policy, plus localStorage deletion/uninstall and account-isolation behavior verification. Device/browser validation remains required.


### CI status after #168–#172 — 2026-12-31
- **#168 SUCCESS** — run ID `52876074008`; **#169 SUCCESS** — run ID `52876189313`; **#170 SUCCESS** — run ID `52876201648`. All three runs were inspected as completed successes; the #169 contenteditable text-only change is CI-verified.
- **#171 IN PROGRESS** — run ID `52876529413`, commit `3ac1f0334d07a9e6d90cf3604dc9f572ce3463a6` (Recovery Clear UI and localStorage cleanup).
- **#172 pending inspection** — source commit `203c74f6af4b4ec3b71f2d76f8ad2592f102812b` cancels delayed restore callbacks before user-requested clear; verify its Actions run and complete job before marking CI-verified.
- Physical Android phone tests remain pending and are not represented as CI-passed. No final APK release is approved or published.


### Supply-chain CI action pinning — 2026-12-31
- Commit `0d1fcb7af57b86d3efa23b4babf0ddbb9d2264f2` pins all five third-party workflow actions to full upstream commit SHAs. **CI #174 SUCCESS**; pinned workflow executed successfully.


### Automated test quality work — 2026-12-31
- Added `gradle lintDebug` to the CI workflow in commit `f95314d7db0ede623138a8432b4f3b806082e158`. **CI #176 SUCCESS**; unit tests, lint, debug APK build and artifact upload all passed.
- Existing test coverage remains JVM-only; no physical-device or WebView JavaScript runtime coverage is claimed.

- **#171 SUCCESS** — run ID `52876529413`; complete build-and-test job, Android unit tests, debug APK build and private CI artifact upload passed. Recovery Clear UI is CI-verified only; WebView storage deletion and lifecycle behavior still need runtime/device validation.

### CI verification #172–#178 — 2026-12-31
- **#172 SUCCESS** — run ID `52876626575`; callback race hardening build and tests passed.
- **#173 SUCCESS** — run ID `52876653003`; audit documentation update build and tests passed.
- **#174 SUCCESS** — run ID `52876727582`; SHA-pinned workflow build and tests passed.
- **#175 SUCCESS** — run ID `52876741005`; supply-chain audit documentation build and tests passed.
- **#176 SUCCESS** — run ID `52876776184`; unit tests, Android lint, APK build and artifact upload passed.
- **#177 SUCCESS** — run ID `52876788670`; test-quality documentation build and lint passed.
- **#178 SUCCESS** — run ID `52876815504`; CI status documentation build and lint passed.
- All seven complete jobs were independently inspected. This is CI evidence only, not physical-device validation.

### Privacy-safe error messaging — 2026-12-31
- Commit `a1481558f63f1bc9d0bb9eefb988053f5fa494cd` removes raw exception messages from the two Sync failure UI paths. CI verification is pending; no personal data or URL query values should be surfaced through these generic error strings.


### Physical Android test #1 — first launch and interaction findings (2026-12-31)
- User confirmed the app is installed and opened it on a physical Android phone. The website rendered, but this test is **NOT PASS** because the user reported: navigation/menu buttons unresponsive; name/photo capture flow not behaving as expected; photo upload not working; app exit/back behavior not working; welcome horse animation travels out of alignment with the rounded loader card; and the native app theme needs refinement.
- Android source commit `688064634c2425bccb11bc8c4bb0d4cb9e48ecab`: Back now navigates WebView history when available and otherwise finishes the Activity; file chooser now uses the website's `FileChooserParams` selection mode and image intent while retaining the camera option; native toolbar/status styling changed to a heritage forest-green, parchment and antique-gold palette. **CI #182 is pending inspection** — run ID `52878060698`.
- Website source commit `aea8488ec430e629ee0ad8518c66a366b595f714`: mobile menu now updates its expanded state, closes on link/Escape/desktop resize, and has touch-sized controls; welcome horse animation now calculates travel distance from the actual runway width rather than a fixed card-width estimate. This is a source change only; verify the live Render deployment before treating it as available on the phone.
- **Retest required after the Android CI build is available:** menu open/close and every nav link; name+photo flow; gallery single/multiple selection and camera capture; photo upload success/failure feedback; Back navigation and exit from the home page; welcome horse alignment at narrow and wide screen sizes; toolbar readability and theme. Also inspect WebView console/network failures if any control still does not respond.
- The current physical test remains **FAILED / fixes pending retest**. CI cannot prove touch, camera, gallery, upload or animation behavior on the handset. No final APK is approved or published.


### Physical Android test #1 — user-reported failures and follow-up fixes (2026-12-31)
- User tested the installed app on a physical Android phone: the website rendered, but menu buttons did not respond; visitor name/photo capture and upload flow behaved incorrectly; a popup remained open; the welcome horse animation was offset from the rounded loader area; visual theme needed improvement; and a visible Back option was requested to return to the previous page/location.
- Android commit `fdeea813364af0c4d12b35282d64c9aeecdaab38` adds a visible `← Back` toolbar control using WebView history when available and Activity finish only when no prior page exists. Android CI #184 (run ID `52878295675`) was in progress at the time of this note; inspect the complete job before marking it CI-verified.
- Website commit `4466565fec8cd8eb43c4904a46be69aa54e94f1b` adds an explicit visitor-modal close button, backdrop/Escape dismissal, a history entry so Android Back closes the modal before leaving the page, combined name/photo submission feedback, and selected-photo details. It also centers the welcome horse animation in a rounded runway.
- Website commit `3a1a701fce39e90aa9325a72933939c49a2e0153` refines mobile navigation, buttons, cards, spacing and the forest/parchment/gold theme.
- Website workflows for commit `4466565...` were not yet all complete. The live-services parity workflow failed because Render's latest deployment remained at `d5488ed161c567f0d05cb19879c13c68522c6208`, not the new GitHub source commit. Therefore these website source fixes must **not** be described as live on Render until deployment parity is independently confirmed. Vercel/Render/Supabase parity remains a separate deployment blocker.
- Physical retest is still required for menu touch response, every menu link, name/photo upload including camera/gallery and failed upload, modal dismissal via ✕/outside tap/Android Back, horse alignment at different screen widths, theme readability, and visible Back returning to the previous page/scroll position. Do not mark Physical test #1 passed based on source edits or CI.

### Physical Android test #2 — menu and visitor photo picker hardening (2026-12-31)
- User reports on the installed app: menu icon does not open the menu/options; menu items do not navigate reliably; visitor name/photo prompt is not presented as the website modal; selecting the photo input shows a nonfunctional file field instead of opening the Android picker.
- Android commit `2e3885232d081a92976afcf3d4f3923a982fc656`:
  - Adds safe `ContextWrapper` traversal to resolve the hosting `MainActivity` from Compose's wrapped context. This fixes the risk that the WebChromeClient file chooser callback could fail because `context as? MainActivity` returned null.
  - Routes WebView file chooser requests through the resolved Activity and returns a clean null selection if the Activity is unavailable.
  - Keeps the native gallery/document picker and camera chooser, and explicitly requests supported image MIME types.
  - Injects an Android-only fallback menu controller after official page loads. It opens a scrollable overlay menu above page content, updates accessibility state, closes on link selection/Escape, and leaves normal website behavior unchanged outside the app.
- Android CI run `52885930876` was queued at the time this note was written; inspect complete unit-test, lint, APK-build and artifact steps before marking CI verified.
- This source change does not establish that every menu link targets an existing page or that the Android system picker works on the handset. Verify each nav item and photo selection/upload on the physical device.
- The website visitor modal is already a combined name + photo form with gallery/camera buttons and delayed first-visit prompt. The native file chooser integration was the likely Android-specific blocker; confirm the full flow after the updated app is installed.
- Physical retest remains mandatory. Do not mark this test passed from CI alone; no final APK publication is approved.
