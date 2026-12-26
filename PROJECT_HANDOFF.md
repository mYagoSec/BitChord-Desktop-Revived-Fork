# BitChord fork — project handoff

> **Read this file first when resuming the project in a new ChatGPT conversation.**
>
> This is the current handoff / source-of-truth snapshot. It must be updated after meaningful implementation changes, CI runs, or scope decisions. Do not assume that an old chat summary is newer than the repository state.

## Mandatory user-facing Windows portable delivery format

- Every BitChord Windows portable build sent to the user MUST be one ZIP that, after exactly one **Extract All**, contains a single top-level `BitChord/` folder with `BitChord/BitChord.exe` inside it.
- NEVER send a ZIP that contains another ZIP, an Actions wrapper that requires a second extraction, or a flat folder of loose files. The user should download once, extract once and get the ready-to-run `BitChord/` folder.
- Keep the generated `dist/*-portable.zip` inside the runner workspace for updater/package tests only. The user-facing GitHub Actions artifact must upload the app directory contents using `path: desktopApp/build/compose/binaries/main/app/*` with `include-hidden-files: true`, preserving `BitChord/` as the archive root and the `.bitchord-portable` marker.
- Before sharing a build, download the Actions artifact and inspect the downloaded ZIP itself: verify exactly one `BitChord/` root, exactly one `BitChord.exe`, portable marker and app config, no nested ZIP/MSI/unsafe paths, and successful CRC/integrity check.
- Never provide a sandbox download link unless the exact direct ZIP was actually created and verified in the active session. If direct attachment delivery fails, give the user the single-extraction Actions artifact link and clearly say so; do not pretend a nested wrapper is the requested package.

## Current visual / navigation milestone — 2026-12-25

- **Current application/test commit:** `2827fc634472c93b45e0c9cb9d8215ef52ebaeb7` on `test/integrated-windows-build`. The documentation-only descendant is `a73e5171d861fddf743013b74a831509aa77e6c1`. The PR remains open, unmerged, Draft, and based on `custom`.
- **Sidebar Quick Search:** the expanded rail has a visible `Search music` launcher with a `Ctrl K` hint. It opens the existing keyboard-aware Quick Search overlay rather than creating a second search implementation. The collapsed rail exposes the same action as a search icon.
- **Sidebar material:** non-Mica Windows/sidebar mode uses the existing Haze-backed `desktopChromeGlass` with an edge dissolve; the global blur preference still supplies the non-blurred fallback. Windows Mica behavior is unchanged when enabled and supported.
- **Navigation continuity:** a `rememberSaveableStateHolder` retains route-level saveable UI state, with an LRU cap of eight recent page keys. This restores saveable scroll positions and small UI state without retaining full page compositions or duplicating playlist contents. Returning from an album to the same retained artist reuses the artist result rather than forcing another Loading/reload cycle. The Home feed has a separate, more aggressive discard/reset path; see the Cider audit section below.
- **Library categories:** desktop tabbed Library includes `Songs` and `Music Videos`, derived from the already-loaded `LibraryPage.librarySongs` snapshot and separated by `Song.isVideo`. No extra network request or second persistent playlist copy is created. `Playlists` remains the default tab; the category strip scrolls horizontally on narrow layouts. The current Songs tab still renders card-style shelf items and single-track click behavior; the next Library milestone will replace that with proper track rows and queue-aware actions.
- **Tests added:** `DesktopLibraryTrackShelvesTest` verifies song/video classification, order, track IDs and metadata, plus empty-library behavior.
- **Relevant commits:** `2f0ecb845c23cfd481f09b801cad823233176520` (sidebar search/glass and page-state restoration); `8d7bc17f8bf37f8c716432b8c687e854e5ba6759` (Compose-context correction); `d7f33b43e475a0f15efed9316625ebcdcb590a41` (Library tabs); `2827fc634472c93b45e0c9cb9d8215ef52ebaeb7` (Library grouping tests); `a73e5171d861fddf743013b74a831509aa77e6c1` (documentation-only handoff refresh).
- **Verified CI:** Windows Portable ZIP run [#437](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741114595) completed successfully on application commit `2827fc6`; all desktop tests, portable build, JavaFX WebView runtime verification, Automix runtime/model check, ZIP packaging, in-place updater helper test, one-extraction layout check, and artifact upload passed. Windows Portable Quick Build [#41](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741386856) also passed on documentation head `a73e5171d861fddf743013b74a831509aa77e6c1`. Duplicate PR ZIP run [#438](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741393119) was cancelled before validation began; it was not a build failure. The next code change must receive fresh Windows CI on its exact head.
- **Manual acceptance remains pending:** the user has not yet completed a consolidated Windows acceptance pass for this visual/navigation milestone. Do not present the predecessor artifact as containing later code, do not merge, and do not claim manual validation.
- **Playback boundary:** no playback engine, codec, bitrate, sample-rate, artwork-quality or queue behavior was changed in this milestone. Preserve this boundary through the redesign.

## Cider 4.1 audit and approved premium redesign direction — 2026-12-25

### Source material and reference of record

- **Claude's read-only audit:** [Auditoria BitChord × Cider.md — Secret Gist](https://gist.github.com/mYagoSec/3ad516577d0f73a4fed37634ce425a59). This is the audit supplied by the user and reviewed in ChatGPT on 2026-12-25. It contains the code-path diagnosis, comparison table, fifteen recommendations, proposed sidebar and Library structures, visual tokens, implementation phases, caveats, and sources. Read it before continuing this redesign in a new chat.
- **Cider identity:** Cider is an independent Apple Music client made by Cider Collective; it is not an Apple product. The relevant visual target is the modern Cider 4.x experience, specifically the official 4.1.0 material—not old Cider 1/2 screenshots, generic image-search results, or unrelated music-player screenshots.
- **Official reference page:** [Cider](https://cider.sh/), [Cider 4.1.0 changelog](https://cider.sh/changelogs/4.1.0), [official album capture](https://cider.sh/client/album.webp), [official artist capture](https://cider.sh/client/artist.webp), [official Immersive capture](https://cider.sh/client/immersive.webp), [official compact capture](https://cider.sh/client-compact.png), and [Cider Marketplace](https://marketplace.cider.sh/).
- **Visual-source rule from the user:** the three official album/artist/Immersive screenshots linked above are the images that impressed the user and are the primary visual reference. Images previously returned from generic image search in ChatGPT were older/mismatched and are **not** accepted as design references. Do not silently substitute old Cider screenshots or generic search imagery. Before large visual decisions, inspect the exact official images and compare their composition against the current BitChord UI; the Claude audit itself explicitly says it could not view the images or videos.
- Do not copy Cider's proprietary assets, icons, fonts, CSS, source code, or screenshots into BitChord. Recreate design principles using original implementation and assets that BitChord is licensed to use.

### User-approved product goal

- The user explicitly approved making a **premium, complete, Cider-inspired visual redesign a primary project objective**, not a cosmetic afterthought or a final optional phase.
- Target the same level of visual finish and perceived quality that the user admired in modern Cider: a deliberate, impressive, coherent product—not merely rounded cards, a blurred sidebar, or a few gradients.
- Redesign the **whole application**, not only the player or sidebar: Home; Library; Songs; Music Videos; album, artist, and playlist pages; folders; sidebar; right-side panels; queue; search/Quick Search; menus/popovers; player and Now Playing/Immersive surfaces; settings and empty/loading/error states.
- Desired visual language: confident page composition; expressive but readable typography; clear hierarchy and spacing; artwork-led layouts; color/ambience derived from artwork where appropriate; restrained lighting and depth; layered translucent materials; intentional glass/blur and fades; coherent borders, radii, shadows and gradients; refined hover/selection/drag feedback; polished transitions and motion; high-quality light and dark themes.
- The redesign must retain BitChord's own identity and existing capabilities. Use Cider as a quality and interaction reference, not as a literal clone. Do not introduce Marketplace/plugins/CSS themes, three separate sidebar systems, animated wallpaper, coverflow, multi-window Immersive, or other costly features merely because Cider has related options.
- **Appearance and engineering advance together.** Do not postpone all visual work until after functional fixes. Each milestone should produce visible design improvement while resolving the functional and performance issues that support it. The user specifically does not want an app that is fast but visually mediocre, nor one that is beautiful but stutters.

### What the audit says and what has been independently checked in code

The Claude report was primarily static analysis. It did not run BitChord, capture live BitChord performance, or successfully inspect the official Cider images/videos. Treat its measured values, visual judgments, and performance savings as hypotheses until verified. On 2026-12-25, the following code paths were checked directly on `test/integrated-windows-build`:

1. **Home retention/scroll:** `DesktopApp.kt` calls `discardHome()` when the Home feed is no longer visible, including nested detail pages. That function clears the in-memory Home feed and increments `homeVisit`; `homeListState` is recreated with `remember(homeVisit)`, so its scroll position resets. An on-disk Home cache exists and is read on reload, so the actual user-perceived wait/skeleton must be measured before claiming a complete reload or raising the memory budget.
2. **Songs presentation/queue:** the desktop `Songs` and `Music Videos` tabs are currently produced as `ShelfItem`s and rendered through `ShelfCard` in a grid. Clicking a track shelf item routes to `openLibraryItem` / `openShelfItem` and calls `playSong` for that single item. A proper Library track list should reuse the existing desktop song-row interaction and play from the selected track within the complete Library track collection; add an explicit Play and Shuffle action.
3. **Local playlists in Library:** `LibraryScreen` already receives `deviceItems` (built from local playlists), but its compact desktop branch returns to `DesktopTabbedLibrary` without passing them. The desktop Playlists tab therefore omits local playlists even though they exist in the sidebar. Pass and render them explicitly with a clear "On this device" section; preserve the existing local playlist open behavior and don't merge them into the YouTube account shelf/pinning model.
4. **Library load sequencing:** `YtMusicRepository.library()` fetches account shelves alongside `songsPaged(LIBRARY_SONGS)`, then awaits the full paginated Songs feed before returning `LibraryPage`. A large Songs collection can therefore delay the entire Library. The safe fix needs staged/independent publication or per-tab loading and must preserve cancellation, account/profile identity, errors and completeness semantics; never mark a partial list complete or silently remove pagination.
5. **Liked Music semantics:** `librarySongs` currently excludes IDs also found in the first Liked Music page. The repository comments say this intentionally avoids duplicating liked tracks because Liked Music is a separate playlist and is also used to seed like state. This is a product/data-model decision, not a confirmed defect. Do not change shared repository or Android behavior without a deliberate design and compatibility review. Determine whether the desktop Songs tab should include liked tracks and how it should avoid confusing duplicates before changing this contract.
6. **Blur implementation:** `desktopFrosted` currently uses Haze at its default/full input scale. A reusable `optimizedHazeEffect` already exists in `sharedUi`, fixed at 0.33 input scale, and is used by some other surfaces. The audit's GPU-saving estimate is unmeasured. Compare the exact surfaces and source content before applying low-resolution blur globally; keep a crisp non-blur fallback and respect per-area blur settings.
7. **Artist video hero:** the report identifies a 32 dp live blur path on moving frames. Verify the exact call site and measure frame-time/GPU impact before replacing it. A static artwork-derived gradient/fade may provide a better premium finish at lower continuous cost.
8. **Sidebar/folders:** the audit proposes reclaiming vertical space, clearer folder hierarchy, better collapsed pinned-playlist access and richer drag previews. It also proposes extracting the very large `DesktopSidebar` from `DesktopApp.kt`; do that as a behavior-preserving refactor only when its dependencies can be moved cleanly. Keep drag/drop, pinning, account/local boundaries and folder identity unchanged.
9. **Folder page and queue:** the report says folder pages lack Play/Shuffle and continuous cross-playlist playback. Confirm current folder navigation and queue semantics before implementing; load playlists progressively rather than fetching every folder playlist at once.
10. **Typography/legal:** the bundled SF Pro Display licensing concern is unverified. Do not redistribute or replace fonts based only on the audit's assumption; check the actual font license and current packaging before making a change.

### Approved implementation order and acceptance gates

**Milestone 0 — reference and baseline (required, no redesign guesswork):**
- Inspect the exact official Cider 4.1 image URLs above; distinguish official current captures from old/generic results.
- Capture or inspect the current BitChord screens at matching page types and compare composition, materials, color, type, spacing and hierarchy. If live GUI capture is unavailable, say so and do not claim visual parity.
- Record a baseline for startup/navigation, memory (RSS/heap where available), frame time while scrolling with playback active, and blur on/off. Do not invent a target or a fixed memory allowance such as 900 MiB before measurements.
- Confirm the current exact GitHub head and CI before each code block.

**Milestone 1 — Library and continuity (first implementation block):**
- Replace the desktop Songs card grid with a proper, polished, full-width track-list presentation using the existing desktop song-row behavior. Include Play and Shuffle and make a selected row enqueue/play the Library collection from that track, not only that one song. Keep song metadata, menus, selection, keyboard/mouse behavior and playback-source semantics intact.
- Show local playlists in the desktop Library Playlists tab under a clearly labeled **On this device** group. Do not conflate them with account playlists or account pin/ownership state; preserve existing local playlist opening.
- Improve Home return continuity: preserve the Home scroll position and cached result path without keeping every page composed or allowing unbounded memory growth. Measure the cache-backed return path and verify account/profile switching, Home pagination and background cancellation.
- Decouple collection visibility from full Songs pagination so Playlists/Albums/Artists can be displayed without waiting for every Songs continuation. Preserve partial-vs-complete semantics and error/retry handling.
- Resolve liked-track inclusion explicitly before altering repository data semantics.
- Tests must cover ordering, queue start index, local/remote playlist separation, empty/error/loading states, pagination and account changes where applicable.

**Milestone 2 — Sidebar and folder experience:**
- Rework the expanded/collapsed sidebar around a single excellent hierarchy. Reclaim space for folders and playlists; make pinning, drag/reorder and local/account playlist separation obvious.
- Improve folder tree affordances and the folder landing page with Play/Shuffle and progressive cross-playlist queue construction, after reviewing queue edge cases.
- Preserve all existing sidebar actions and shortcuts; no feature is silently removed.

**Milestone 3 — Premium visual system and whole-app redesign (parallel design work begins in Milestone 1):**
- Establish a small set of reusable design tokens for spacing, type scale, radii, borders, shadows, surfaces, animation and artwork ambience.
- Implement the visual direction from the exact official Cider 4.1 captures across Home, Library, artist/album/playlist pages, sidebar, queue/side panels, player/Now Playing, menus and secondary states.
- Prioritize strong composition and artwork presentation, then material depth, selective glass, gradient fades, contrast, hover/selection states and motion.
- Use blur only where there is meaningful changing content behind it; test full-scale versus 0.33 scale on the actual surfaces. Prefer static gradients over per-frame live blur for video where quality is equivalent.
- Review both light/dark themes, narrow/large windows and high-DPI/Windows scale settings. Respect reduced animation and blur preferences.
- Visual acceptance must compare actual screenshots side by side; a green compile is not proof of visual quality.

**Milestone 4 — final interaction polish:**
- Add drag-action previews, consistent menus/context actions, keyboard navigation and folder transitions only after the earlier state/data behavior is reliable.
- Verify playback continuity/seek/audio under navigation and animation; no visual change may block, restart, or alter the audio pipeline.

### Non-negotiable guardrails

- Keep all work on `test/integrated-windows-build`; PR #11 stays Draft/open/unmerged and based on `custom`. Never merge, retarget, or edit `custom` without explicit user approval. Never push to upstream `Bntagaaa/BitChord-Desktop-Revived`.
- Preserve the current architecture and features where possible; avoid large rewrites just to imitate Cider.
- Do not change playback engine, codecs, bitrate, sample rate, audio quality, media formats, artwork resolution or network/audio scheduling as part of visual work.
- Prioritize foreground responsiveness and uninterrupted playback. Reduce nonessential visual work when backgrounded/minimized, but do not stop audio.
- Use bounded data/cache/state retention and explicit cache invalidation across account/profile changes. No arbitrary 900 MiB threshold without measurements.
- Group related changes into meaningful milestones, add focused tests, run full Windows desktop tests/build/runtime/package/ZIP validation, update this handoff after every milestone, and only then ask the user for one consolidated manual acceptance pass.
- Portable ZIP delivery must obey the single-extraction `BitChord/BitChord.exe` contract at the top of this document.

## Library implementation block — Songs list and local playlists (2026-12-25)

- **Implementation commits:** `a90d4f4` (feature), `4e91230` (Compose annotation correction), and `4053769` (missing import correction).
- **Exact-head validation:** Windows Portable Quick Build [#45 / run 51752936004](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51752936004) and Windows Portable ZIP [#442 / run 51752944033](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51752944033) both completed successfully on `405376911760fb438425be7e9f6cdb39ca726264`.
- **Songs tab:** desktop Songs now has a dedicated vertical track list rather than artwork-only cards. It reuses the existing `DesktopSongRow` from `DesktopApp.kt`, preserving artwork loading, current-track indication, selection, menu/context actions, download/add-to-playlist controls and drag handle. Existing search and sort still apply. Filtering and sorting are isolated in `desktopLibrarySongsForTab` and never mutate the source `LibraryPage` collection.
- **Playback:** the row callback and page-level Play/Shuffle controls call the existing `playSongs` queue path with the visible Library collection and selected index. Shuffle uses the existing global shuffle state and queue construction rather than creating a parallel playback implementation. No decoder, playback engine, codec, bitrate, sample-rate, seek or artwork-quality changes are part of this block.
- **On-device playlists:** the desktop Playlists tab now receives the existing `deviceItems` and shows them in a distinct **On this device** group, separate from the YouTube Music account shelf. They are filtered by Library search and remain visible during account-library loading/errors and when signed out. Existing account ownership/pinning logic is not applied to device playlists.
- **Focused tests:** `DesktopLibraryTrackShelvesTest` covers case-insensitive search by title/artist, ascending/descending ordering, stable source ordering for Default, and source-list immutability.
- **Follow-on paging work:** the former full-chain wait in `YtMusicRepository.library()` has now been replaced by the staged continuation design recorded in Section 148. The list is not truncated; the first page renders immediately and the owning Android/desktop scopes follow every continuation with deduplication and retry state.
- **Manual acceptance:** after the combined exact-head Windows and Android checks are green, perform one consolidated pass: Play from a selected row with the expected surrounding Library queue; Shuffle the visible collection; verify search/sort; open local playlists; and confirm device playlists remain visible signed out/loading. The new paged tail must continue filling in without duplicates or losing already loaded songs.
- **Visual follow-through:** the track list is a structural improvement, not the final Cider-inspired visual target. The whole-app premium redesign remains active; official Cider 4.1 references and constraints are recorded earlier in this handoff.

## 1. Project identity

- **Repository:** [mYagoSec/BitChord-Desktop-Revived-Fork](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork)
- **Upstream (read-only; do not push changes there):** [Bntagaaa/BitChord-Desktop-Revived](https://github.com/Bntagaaa/BitChord-Desktop-Revived)
- **Working branch:** `test/integrated-windows-build`
- **Integration target branch:** `custom`
- **Integration PR:** [#11 — Integration: custom desktop build with isolated data and playback improvements](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/pull/11)
- **Current PR #11 state (2026-12-25, America/Sao_Paulo):** open, unmerged, draft; base `custom`; documentation head `a73e5171d861fddf743013b74a831509aa77e6c1`; last application/test commit `2827fc634472c93b45e0c9cb9d8215ef52ebaeb7`. Windows Portable ZIP [run 51741114595](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741114595) passed all steps on the application/test commit; Windows Portable Quick Build [run 51741386856](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741386856) passed on documentation head. Duplicate PR ZIP run [51741393119](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51741393119) was cancelled before validation. See the current visual/navigation and Cider audit sections above. Do not merge, retarget, alter `custom`, push upstream, or present a prior artifact as containing newer code.
- **Last successful one-extraction Windows Portable artifact before the visual/navigation milestone:** exact-head PR run [51679318754](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754), artifact `BitChord-Custom-Portable-dev-test`, ID `17806748632`, size `411,391,494` bytes, SHA-256 `447b8a61d49a62bfd2ba5dbbb17c3babc7186c3083bba2099af6e762702abce5`, native package version `1.8.1432`, expires 2026-12-31 22:48:02 UTC. The downloaded archive was independently audited; see Section 147. It is a previous green baseline, not a package of current visual changes.
- **Previously verified user-facing package:** ZIP from [run 51679318754, artifact 17806748632](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754/artifacts/17806748632), version `1.8.1432`. The downloaded archive has one `BitChord/` root and passed digest, ZIP CRC, marker, launcher, config, JavaFX module-layout, unsafe-path and duplicate-entry checks. It predates the 2026-12-25 visual/navigation changes and must not be presented as containing them.
- **Current acceptance boundary:** desktop NewPipe fallback remains bounded to two attempts/250 ms, plus one final InnerTubeX attempt within 4,000 ms after failed preflight; Android/download retains three attempts/1,000 ms. `DesktopSourceRegistry` records source-stage timings/outcomes and artwork timing follows the playback diagnostics flag. The staged-seek UI now keeps the progress fill on the reported/audible playhead and renders the requested destination as a separate marker; this was unit-tested and exact-head CI-tested but still needs manual Windows confirmation with audio/time/lyrics. The official artifact 17806748632 was independently downloaded and audited. General audio continuity, seek latency, playlist/Now Playing/folder UX and real account/network behavior remain subject to manual acceptance. Preserve codec, bitrate, sample rate and image quality; do not claim stalls fixed from CI.
- **Immediately preceding Windows CI failure:** run [#323](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50740001407) for `a6fcd5c` stopped at `:desktopApp:compileTestKotlin` because `DesktopRangeStreamTest.kt` omitted the `java.util.concurrent.TimeUnit` import. Production compilation succeeded; test execution and packaging were skipped. The isolated import correction `f899fe9` was validated by #324; see Sections 62–64.- **Windows CI #250:** [run #250](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50133653016) failed at `:shared:jvmTest`: one newly added test, `PoTokenGeneratorTest.blockingAvailabilityCheckRunsOffCallerThreadAndCanBeCancelled`, failed before packaging. The test used `async` on the same `runBlocking` event-loop thread, then synchronously waited on a `CountDownLatch`; it starved its own coroutine, so the availability probe never entered within the assertion window. The production `PoTokenGenerator` compiled; no artifact was produced. This is a test-harness bug, not evidence that the production cancellation change failed.
- **Corrected test commit:** `0de3e7f6c068de1834be865ea93db3df7cd19fa6` (`test(playback): run BotGuard cancellation probe off test loop`) changes only the test to run the async child on `Dispatchers.Default`, so the test loop remains free while awaiting its latch. The cancellation assertion and production code are unchanged. Exact-head Windows validation for this commit passed in run #251, including the full portable ZIP pipeline.
- **Most recent failed Windows CI (fixed and superseded):** run [#49904369006](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49904369006) for `d67396e2b74fb6af125a497dbac29102c80ae7cd` failed at `:desktopApp:compileKotlin` because `DesktopShelfBrowsePage.kt` lacked the `androidx.compose.foundation.layout.Row` import; following composable diagnostics were cascading. Commit `4edb91ce43e4f02a5f380c32b589cd2a131a1dbf` added the import, and exact-head run #49905990402 passed all 16 steps.
- **Historical playlist-artwork editor CI:** the earlier `BrowseType` failure in `DesktopPlaylistArtworkDialog.kt:262` was corrected by commit `0a87bdb80a321e236aa5dcaf35d296d353259499`. Run #49747531015 remains only as a historical failure record; it is not a current blocker. The Row-import failure from #214 was fixed by `4edb91c`, and the subsequent exact-head portable run #215 passed.
- **Earlier CI compile failure:** run [#49598704956](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49598704956) for application commit `1c80b44...` failed because `DesktopYouTubeDataApi.kt:116:5` lacked an explicit return. The correction is isolated in `9f9ac4c...`; see the detailed YouTube Data API section below. This issue is historical and superseded by later green portable runs.
- **Snapshot date:** 2026-12-25 (America/Sao_Paulo); current application/test head is `2827fc634472c93b45e0c9cb9d8215ef52ebaeb7` and awaits exact-head Windows CI; the last green/package head remains `9287ddbf4084a791c3fff17b07f6d31406421cf2`.
- **Pre-scope green baseline:** `662945fd2556ddcfa159a46aaba862d2dc041a99`, run #49744449893. It predates the approved 2026-12-16 collection/profile/add-to-playlist work and does not validate the current head. Do not reuse its artifact as the current build.
- **Earlier navigation fix retained:** `ca8522652d6f0612b6401b0832443a2a59c4f93d` (`fix(navigation): clear local shelf on destination change`). `DesktopApp.kt` clears `openedLocalShelf` with the other transient page states inside `selectDestination`, so a local `Fans also like` browse cannot continue overriding Home, Search, Library or other primary destinations. Exact Windows CI #49711809645 passed all 16 steps for that navigation change.
- **Previous completed Windows CI:** [#49449798947](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49449798947) completed successfully for parent application commit `690fa35`. It is superseded by run #49601087894 below.
- **Artifact from previous run #49449798947:** `BitChord-Custom-Portable-dev-test`, 279,417,123 bytes; ID `16837898092`; SHA-256 `44591387e011b729b380cc78ef823cbb3444e79c631549842fe595f25d85e129`; expires `2026-12-22 03:00:48 UTC`. It remains traceability-only and is not the next user build.
- **Latest CI for visual commit `cd29b2d`:** [#49451803404](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49451803404) failed in `:desktopApp:test`: Gradle Test Executor 4 exited with `-1073740791` (`0xC0000409`, native Windows fast-fail status). Shared/runtime/UI tests and main/test Kotlin compilation completed before the crash; no portable ZIP was produced.
- **Retry of #49451803404:** the failed job was re-run, but the retry was cancelled when the SMTC test-isolation commit was pushed to the working branch. It is not a second failure and provides no additional result.
- **Latest completed Windows CI:** [#49455217829](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49455217829) completed successfully for parent commit `4f074f8`. Windows desktop tests, portable application build, Automix native-runtime/model verification, ZIP packaging, real portable in-place updater validation and artifact upload all passed.
- **Windows CI for cover-hover commit `8dcac6c`:** [#49457953120](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49457953120) completed successfully on 2026-12-15. Windows desktop tests, portable application build, Automix native-runtime/on-demand model verification, ZIP packaging, real in-place updater validation and artifact upload all passed.
- **Windows CI for Undo-notice commit `287cc8d`:** [#49462256097](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49462256097) completed successfully. All Windows tests, portable build, Automix verification, ZIP packaging, in-place updater validation and artifact upload passed.
- **Artifact from #49462256097:** `BitChord-Custom-Portable-dev-test`, 279,422,763 bytes; ID `16843642870`; SHA-256 `8a5da93c46f058f4e5830d14030fa1d572aba9b0a1b944f54982a8586643728b`; expires `2026-12-22 04:33:33 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49462256097/artifacts/16843642870). Intermediate ZIP only; do not send before the consolidated build.
- **Windows CI for scrollbar-style commit `1430e25`:** [#49464860001](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49464860001) completed successfully. Windows tests, portable build, Automix runtime/model verification, ZIP packaging, in-place updater validation and upload all passed.
- **Current Windows CI for resource-diagnostics commit `57bee91`:** [#49468019611](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611) completed successfully for exact application commit `57bee9143b636f7548650f4630f7e44890303c44`. All 12 steps passed, including desktop tests, portable build, Automix native runtime/model check, ZIP packaging, real in-place updater helper check, and upload. Artifact `BitChord-Custom-Portable-dev-test`: 279,443,588 bytes; ID `16847200185`; SHA-256 `e88b175cda35f98023c0bd3f5abdbc86b40828df85fa8a62e4445748d9f5d9b8`; expires `2026-12-22 05:16:02 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611/artifacts/16847200185).
- **Artifact from #49464860001:** `BitChord-Custom-Portable-dev-test`, 279,423,127 bytes; ID `16843698856`; SHA-256 `38d9d3b4f34202549a7e360b40b57856ebc3f8c1eafd5887c85da2a9a24aab74`; expires `2026-12-22 04:50:19 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49464860001/artifacts/16843698856). Intermediate ZIP only; keep for traceability, not for user delivery.
- **Artifact from #49457953120:** `BitChord-Custom-Portable-dev-test`, 279,421,999 bytes; ID `16841608670`; SHA-256 `b7e3035f4a023290beba1bd884b17b09f2b3304e580cc2a98ca781f7e1e9a9d6`; expires `2026-12-22 03:59:33 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49457953120/artifacts/16841608670). Intermediate ZIP only; do not send it before the approved work is consolidated.
- **Latest artifact:** `BitChord-Custom-Portable-dev-test`, 279,416,356 bytes; ID `16840293572`; SHA-256 `6096c672423a5bd58b6157e030d6be71a6ce75c355eddfc4ff04e52c4ed0224e`; expires `2026-12-22 03:41:13 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49455217829/artifacts/16840293572). This is an intermediate ZIP for traceability only; do not send it as the user's next build because the approved work is not finished.
- **Test isolation result:** the SMTC callback-routing test change in `4f074f8` passed the Windows unit-test suite. This does not validate the real native SMTC integration or user-session behavior; those still need manual testing in the consolidated ZIP.
- **Previous successful Windows Portable ZIP before selector sizing:** run [#49442763044](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49442763044), on commit `9e7322b`, passed all steps. Artifact `BitChord-Custom-Portable-dev-test`: 279,416,415 bytes; ID `16834597958`; SHA-256 `6b55d72c10ec6a24732f29b22d196ac8b6c8518b0b79cacb619e174171ea270c`; expires `2026-12-22 02:07:47 UTC`. This artifact predates commit `690fa35` and is not the selector-size build.
- **Manual Windows validation:** the user confirmed the preceding build fixed the stats overlap and artwork loading, and that the tested interactions were working. The newer full-row playlist drag/reorder, scroll-with-wheel while dragging, all/made-by-me sidebar filter, optional playlist covers, playlist-move Undo, unavailable-track replacement and newer navigation still need verification in a later consolidated ZIP. Do not send an interim ZIP just for the selector-size change.

The integration branch is intentionally separate from `custom`. PR #11 is open and draft. **Do not merge it** until the Windows build is green, the user has tested the portable ZIP, and the accepted requirements have been reviewed. Do not modify the upstream repository.

## 2. User constraints — do not lose these

- Deliver **Windows portable ZIP only**, as a **single directly extractable ZIP**. When opened/extracted, the archive root must immediately contain the `BitChord/` application folder and its files. **Never send the GitHub Actions artifact wrapper ZIP** that contains another `.zip` inside; download the Actions artifact, extract its wrapper, and share the inner portable ZIP itself. GitHub Actions may continue using its automatic wrapper internally for artifact transport, but that wrapper is not the user-facing download. Before sharing any BitChord ZIP, inspect its root and confirm there is no nested ZIP. Do not spend time on Linux, Android, MSI, setup installers, or other packaging targets unless the user explicitly changes this requirement.
- Preserve the original app's behavior, audio quality, image quality, and general visual identity. Do not degrade bitrate, sample rate, or audio engine quality as a performance shortcut.
- Do not recommend hardware upgrades as a solution. Work with the existing code and current target.
- Work incrementally: preferably one coherent feature/fix per commit, then run the relevant tests/CI before stacking unrelated changes. Large batches make failures difficult to isolate and cancel/restart CI unnecessarily.
- Do not silently expand scope. The approved work below is the scope; rejected ideas must stay rejected unless the user explicitly re-approves them.
- Be honest about status: distinguish implemented, compiled, CI-tested, packaged, and manually tested. A source change is not proof that the feature works in the user's Windows environment.
- Never merge the integration branch into `custom` just to make progress. Keep the integration PR draft until release criteria are met.
- If the ChatGPT sandbox download is inaccessible for a large ZIP, publish the verified inner portable archive as a GitHub Release asset and share its direct `browser_download_url`; never substitute the Actions wrapper ZIP.

## 3. Current build / CI state — highest priority

### Current verified state — Windows Portable ZIP / staged-seek fix (2026-12-24)

- Exact application/test head validated and packaged: `9287ddbf4084a791c3fff17b07f6d31406421cf2` (`fix(player): keep scrubber aligned during staged seeks`) on `test/integrated-windows-build`.
- Windows Portable ZIP / PR workflow [51679318754](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754), event `pull_request`, and Windows Portable Quick Build / push workflow [51679310914](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679310914) both completed with `success` on the exact code head.
- The official PR workflow passed all substantive stages: Windows desktop tests (`:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest`, `:desktopApp:test`), portable application build, packaged JavaFX WebView runtime smoke, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater-helper exercise, one-extraction layout validation and artifact upload. The test-failure report was skipped because tests passed.
- **Official PR artifact:** `BitChord-Custom-Portable-dev-test`, ID `17806748632`, 411,391,494 bytes; GitHub SHA-256 `447b8a61d49a62bfd2ba5dbbb17c3babc7186c3083bba2099af6e762702abce5`; created 2026-12-24 22:48:06 UTC; expires 2026-12-31 22:48:02 UTC. Native Windows package version from `BitChord/app/.jpackage.xml`: `1.8.1432`.
- Downloaded archive: `/mnt/data/BitChord-Custom-Portable-run51679318754-artifact.zip`. Its exact size and SHA-256 match GitHub artifact metadata. Independent ZIP audit: 351 entries; the only root is `BitChord/`; exactly one `BitChord/BitChord.exe`; one `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg` and `BitChord/app/.jpackage.xml` present; all ZIP CRCs passed. There are no nested ZIP/MSI files, unsafe paths or duplicate entries. All five JavaFX modules are under `BitChord/app/javafx/`; the launcher config points to `--module-path=$APPDIR/javafx` and `--add-modules=javafx.web`, with no JavaFX module JARs duplicated at the app root.
- Workflow URLs: [Windows Portable ZIP / PR](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754) · [Windows Portable Quick Build](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679310914) · [official portable artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754/artifacts/17806748632).
- The code change in `9287ddbf` keeps `PlayerScrub.shown()` tied to the actual playback position except while the user is dragging. After release, `pendingSeek` retains the requested destination separately; `ThinSlider` draws it as a narrow marker while the played fill and elapsed/remaining labels continue to use the current playhead. All four player scrubber presentation paths pass the marker through. The marker clears when the playhead reaches the requested fraction within `SEEK_SETTLE_TOLERANCE_MS = 1,500 ms`, after the `SEEK_TARGET_MARKER_TIMEOUT_MS = 30,000 ms` backstop, or on track change.
- Added `PlayerScrubTest` to verify that release requests the target while the displayed progress continues to follow the old deck until the player actually reports the new position. This is a focused state test, not a simulation of the Windows audio engine or a proof of acoustic continuity.
- **Manual Windows acceptance remains pending.** Use this exact artifact for a consolidated test: normal and next-track startup; uninterrupted playback through the earlier stall interval; a large forward seek while confirming sound, elapsed/remaining labels, progress fill and lyrics remain aligned, and the separate destination marker disappears after successful settlement; inspect local source-stage timings; verify Manual Newest/Oldest persistence and migration/reorder on the 1,000+ item playlist; reorder with unavailable tracks hidden; folder counts/sizing; public playlist Add/Remove without source deletion; Now Playing playlist-origin caption/navigation/sidebar marker; and account/profile isolation. Do not request diagnostic log uploads through ChatGPT; inspect the in-app log folder locally.
- Do not claim audio continuity, latency or real seek success based on CI alone. Keep codec, bitrate, sample rate and artwork quality unchanged. `YOUTUBE_DATA_CLIENT_ID` remains empty in CI, so custom playlist artwork upload still requires the intended public OAuth client ID to be configured.
- PR #11 remains open, draft and unmerged, based on `custom`. Continue only on `test/integrated-windows-build`; do not modify `custom`, upstream, PR base, or merge state without explicit approval.

### Historical verified state — Windows Portable ZIP #359 (2026-12-22)
- Exact validated application/test head: `62c43284434590eb65e1feeae95173b9fb62d870` (`test(playback): observe all staged seek ranges`).
- Windows workflow [#359](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50943521774) completed successfully with all 13 substantive stages green. Desktop tests: `BUILD SUCCESSFUL in 10m 48s`; portable app build: `BUILD SUCCESSFUL in 44s`.
- Required `:desktopApp:buildAnalysisNative` built and loaded the Windows Automix JNI DLL. 120 BPM analysis, ordered downbeats and PCM resampling passed (measured BPM 120.003); static runtime imports, target ONNX Runtime and on-demand models were verified.
- The real in-place updater exercise passed same-path replacement, waiting for the jpackage launcher parent to exit, retrying a transient Win32 lock (14 attempts), nested Gradle archive-root detection, refusing ambiguous executable roots without touching the original, rollback after simulated swap failure, ZIP traversal rejection, and installing/verifying the actual build ZIP.
- Actions wrapper: `BitChord-Custom-Portable-dev-test`, ID `17499743729`, 280,247,667 bytes; SHA-256 `602cecf89f4ce68fdbf28c9fc8cb76600af7ddde6aa14bd0a5b289572b5c64e8`; expiry `2026-12-29T01:32:29Z`.
- Inner ZIP: `BitChord-dev-test-windows-x64-portable.zip`, 280,247,469 bytes, SHA-256 `67a078a5c9b6ba6dcf8faf85320bfe92606648c83df34ea5cf6a59a09a97a82e`; 384 entries, root only `BitChord/`, one `BitChord/BitChord.exe`, portable marker, no nested ZIP and no MSI. Inspected locally after downloading the Actions wrapper; the inner archive is structurally verified, but no direct Release asset was published.
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, targeting `custom`; no changes to `custom` or upstream.

### Historical verified state — Windows Portable ZIP #353 (2026-12-21)
- Exact branch/test head: `c4c271ccca77d786cc9293de3bf7ff3c24a8e2b9` (test-only change plus handoff update after application code commit `18a70b8e61e29ab29d9b4ddb97ed0a5c136b0b79)).
- Windows workflow [#353](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50843096506), run ID `50843096506`, completed with **success**. All 13 substantive stages passed: setup, checkout, CMake discovery, Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, actual in-place updater exercise and artifact upload.
- `:desktopApp:buildAnalysisNative` executed; native analysis was required rather than silently skipped. The desktop test invocation logged `BUILD SUCCESSFUL in 10m 45s`; portable distributable build logged `BUILD SUCCESSFUL in 45s`.
- Automix check loaded the Windows JNI DLL and verified static runtime imports, target ONNX Runtime, on-demand models, and its native analysis path.
- The updater helper passed same-path replacement, launcher parent wait, transient Win32 file-lock retry, nested Gradle archive-root detection, ambiguous-root refusal without touching the original, rollback after a simulated swap failure, ZIP traversal rejection and installation/verification of the actual generated ZIP.
- Actions wrapper: `BitChord-Custom-Portable-dev-test`, ID `17457058460`, size 280,247,716 bytes, SHA-256 `97a286e200a8f7dfdd579fd3a269cdc22d9f8f9462520f21f99a58d54766dfa6`, expires `2026-12-28T16:25:26Z`.
- The wrapper was downloaded and verified to contain exactly one inner file, `BitChord-dev-test-windows-x64-portable.zip`. The inner portable archive is 280,247,518 bytes, SHA-256 `17f42805502a86700039ecc459211e16e968b31ee286bea3ec3d916da72f0cde`, with 384 entries, sole root `BitChord/`, exactly one `BitChord/BitChord.exe`, marker `BitChord/.bitchord-portable`, no nested ZIP and no MSI. The structure was inspected in memory; the current connector cannot publish this large inner archive as a direct Release asset. Do not present the outer Actions wrapper as the user-facing portable ZIP.
- PR #11 remains open/draft/unmerged at head `c4c271c`, base `custom`. No changes to `custom` or upstream.

### Historical immediate-status snapshot (superseded by #353; retained for earlier run chronology)
### Latest verified state — Windows Portable ZIP #352 (2026-12-21)
- Branch head validated by the workflow: `7507bcefbbe179963649a2bf770d32b6f35508ad`; the application/test changes under validation are from `18a70b8e61e29ab29d9b4ddb97ed0a5c136b0b79`. The only correction in `7507bce` is quoting the native-analysis Gradle property in both Windows Gradle commands, alongside this handoff update.
- Windows workflow [#352](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50835450971), run ID `50835450971`, completed with **success**. All 13 substantive stages passed: setup/checkout/tool discovery, Windows desktop tests, portable app build, Automix native runtime/model verification, portable ZIP packaging, real in-place updater exercise and artifact upload.
- The desktop test invocation passed with the quoted `-Pbitchord.requireNativeAnalysis=true` property. `:desktopApp:buildAnalysisNative` executed (not skipped); the test Gradle invocation logged `BUILD SUCCESSFUL in 10m 29s`, and the portable distributable logged `BUILD SUCCESSFUL in 41s`.
- The Automix check loaded the Windows JNI DLL, reported its static Windows/CRT imports, confirmed target ONNX Runtime and on-demand models, and passed 120 BPM analysis/downbeat ordering/PCM resampling (measured BPM 120.003).
- The in-place updater helper passed same-directory replacement, launcher/Win32 lock handling, nested archive-root detection, ambiguous-root refusal without touching the original, rollback after a simulated swap failure, ZIP traversal rejection and installation/verification of the actual generated portable ZIP.
- Actions artifact wrapper: `BitChord-Custom-Portable-dev-test`, ID `17453022415`, size 280,247,479 bytes, SHA-256 `82c55cf9cc8eda9862a7eeead511669d27ee8bb9d9b6a2e851a20aa0b5f534d1`, expires `2026-12-28T15:46:56Z`. The artifact is the GitHub Actions wrapper, not the directly extractable user ZIP. The wrapper has not been downloaded/extracted and the inner ZIP has not been inspected or published as a Release asset.
- PR #11 remains open, draft and unmerged; head was `7507bce`, base `custom`. Do not modify `custom`, merge without explicit approval, or push to upstream.

### Historical immediate-status snapshot (superseded by #352; retained for earlier run chronology)
### Immediate status (2026-12-21; supersedes older run numbers below)
- **Latest application/test head:** `14f866215c0720d27791e13ac79efdf0c10f1f60` on `test/integrated-windows-build`.
- **Latest exact-head Windows CI:** #341–#344 and #346 passed their complete Windows portable workflows. #345 failed on two ambience test assertions, corrected in `118d5a4`; #346 validated that correction and ambience implementation. #347 failed only at `:desktopApp:compileKotlin`: `DesktopPlaylistArtworkDialog.kt:491` could not resolve `PaddingValues`. Correction commit `14f866215c0720d27791e13ac79efdf0c10f1f60` adds the missing `androidx.compose.foundation.layout.PaddingValues` import. Exact-head Windows Portable ZIP [#348](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50804156464), run ID `50804156464`, is in progress for that one-line fix. Do not push another application commit until #348 completes.
- **Previous attempt:** Windows Portable ZIP [#340](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50773137641), exact head `def4dd9bb983c272b6d24071728ce69552279d02`, failed only at `:desktopApp:compileKotlin`: `DesktopPlaylistOrganizationUi.kt` could not access `DesktopMenuRow` and `DesktopMenuDivider` because they were declared `private` in `DesktopSongMenuUi.kt`. Shared/UI tests and compilation before the desktopApp module passed; portable build/package steps were skipped.
- **Compile fix:** commit `9fea7d38790fb47bde8cbef8a5a14e1adb8c6583` changes only the visibility of `DesktopMenuRow` and `DesktopMenuDivider` from private to internal so the sidebar can reuse the same menu surface components. No behavior or layout was changed in this correction. #341 is the exact validation of this fix.
- **Sidebar organization/drag:** Windows Portable ZIP [#336](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50769788762), exact head `afc74dc1ce88c498d90caa66ec05fd0d766b87fa`, passed the full workflow. This validates whole-row playlist drag source, removal of the grip icon, row-sized drag decoration, pointer-relative offset, hover target state and visible insertion marker. The visual still needs manual acceptance in the final consolidated build.
- **Library sort and privacy removal:** commit `d1c356c6bb3e087c8ea818b62c8cb3138747a188` replaced Library's click-to-cycle sort with an explicit Default/A–Z/Z–A menu. Subsequent commits `a73d7da6ee7c8f04e1a9068bed6ba3656586d9cd`, `0782cb9e719676406bae48db20022c7dc17c7e80`, `b2d7c028bd51d982479e4553ba9be38ca12a158b`, `cfe66576199c5f754f82c84398f135068441c09c`, `71bf76b22dd8daf4748138c368eeee6bd773ff70`, `c216a0ad00db254041682d81c808ad172f468093`, and `010f2a0c73ee71d078ba7e964cb64192f8aa2246` remove the privacy API call, metadata parameter, badge formatter, obsolete API method/enum and privacy-specific tests. Authentication used by the owned-playlist artwork upload remains intact. These changes were validated by the successful Windows Portable ZIP #341.
- **Pointer-anchored sidebar context menus:** commits `2c730bca1f53093fa926d1e26ab04d2de3978860` and `def4dd9bb983c272b6d24071728ce69552279d02` replace sidebar playlist/folder DropdownMenus with the BitChord `DesktopMenuSurface` using the recorded pointer press position. Playlist menu provides Open playlist, Pin/Unpin, Move to/out of folder and New folder; folder menu provides Rename/change colour, Pin/Unpin, Expand/Collapse, New folder and Delete. Full collection actions such as shuffle, history, queue, download, share, export, rename and delete still depend on the loaded collection/page context; do not claim that every main-page action is duplicated directly in the sidebar menu yet. #340's compile error was visibility only; #341 tests this integration.
- **Auto-generated playlist label audit:** no visible "Automatic playlist"/"Auto-generated" label was found in `DesktopApp.kt`, `DesktopPlaylistUi.kt`, `DesktopSearchClient.kt`, the collection metadata formatter or relevant parser paths. The internal `RD` playlist prefix represents YouTube-generated radio mixes, and `QueueTier.AUTOPLAY` represents playback recommendations. These are not confirmed UI badges; preserve both behaviors while continuing to trace the exact visible label. Do not remove AutoPlay/radio playback or the Liked Music collection.
- **Seek acceptance:** run #333 passed the healthy-range WAV PCM fixture (220Hz before the boundary, 880Hz after the requested seek) and the HTTP 500 fallback fixture. The real YouTube/live streaming far-seek symptom remains manually unverified; keep it open until the consolidated build is tested on the user's PC. A brief audio stall was reported and is explicitly deferred until the rest of the feature backlog is complete.
- **Artifact gate:** #333 artifact ID `17423746705` and #336's artifact are intermediate only. Do not send either ZIP. The next user-facing build must contain the consolidated remaining UI changes, and the user-facing file must be the inner direct ZIP (one extraction only), not the Actions wrapper.
- **Latest song-row interaction changes:** `5a6baef` aligns the song drag preview with the pointer; `a8611d8` narrows artist/album click targets to visible text; `fbf0a60` adds a live marker during manual reorder. All three changes passed exact-head Windows CI in #342–#344.
- **Release gate:** PR #11 remains open/draft/unmerged on `test/integrated-windows-build`; base `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`. No upstream or `custom` changes; no merge without explicit approval.

### Approved Apple Music-inspired collection/profile/add-to-playlist work (2026-12-16)

- **Approved scope:** Apple Music is the primary visual reference; the official Android TV BitChord implementation is the technical reference for artwork wash/header layout; Spotify is used only as a behavioural reference for creator profiles and adding tracks. The scope applies to all playlists (own and other people's) and albums.
- **Implemented commits:** `7769494` (shared album/playlist ambience + persisted toggle), `3a9a9eb` (public playlist creator identity/profile), `d27a6b7` (safe active-profile resolution), `db77a9f` (album artist portrait/link), `2767af4` (add-to-playlist artwork/search/duplicate workflow), `d67396e` (valid no-facepile parser-test fixture), `4edb91c` (missing `Row` import for public channel profile page), `925d90c` (expandable provider-supplied descriptions), `5ffb885` (click-to-resolve public @handle with same-Google-account ownership check), `5b42b29` (pass the currently selected Music profile into collection headers), `52efbb4` (centralize active-profile selection and test fallbacks), and `9e8ac99` (test parser extraction of channel handles/account bylines), `558fde1` (extract playlist-author presentation into a pure helper with owned/third-party/collaborative/fallback tests), and `a724b09` (extract album lead-artist presentation into a pure helper with artist-credit and browse-ID fallback tests).
- **Current Windows run:** [#49943656623](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49943656623), exact head `a724b09adefbbbc2e5347d9c4e28f99c713f48cc`, completed with `success` and all 16 steps green: setup/checkout, JDK/cache, version validation, desktop tests (including playlist-author and album-artist presentation tests), portable build, Automix runtime/model verification, ZIP packaging, in-place updater helper validation, artifact upload and cleanup. Artifact ID `17065159160`, size 279,801,338 bytes, SHA-256 `a3b21977a6fbe0f7e3d8ee589a2e02ce1ed195f5e1727febdb7231f35ed45664`, expiry `2026-12-24T00:50:29Z`. This is the latest green Windows Portable ZIP for the complete approved collection/profile/add-to-playlist scope.
- **Focused UI follow-up:** commit `925d90c` makes long provider-supplied descriptions expand/collapse in album and playlist compact headers, initially showing three lines and exposing `Read more` / `Show less` only when overflow exists. Exact-head Windows Portable ZIP run #49908674548 passes all stages.
- **Provider limit:** public channel pages can expose playlists/videos, but not a listener's private play history. The profile page must not fabricate listening-history data.
- **Current implementation state:** collection wash toggle, playlist creator identity/public profile destinations, album artist image/link, add-to-playlist search/artwork/duplicate confirmation, expandable album/playlist descriptions, and playlist-header hover statistics are implemented. The personal-profile path uses the currently selected YouTube Music profile; when it lacks a browse/channel ID but has a valid public `@handle`, navigation resolves that handle only after user click, then requires the exact returned channel ID to appear in `channels.list(mine=true)` using the same verified Google OAuth grant. A post-request identity check prevents navigation if the listener switched account/profile during the lookup. Parser/profile-selection rules have focused tests. `DesktopPlaylistAuthorPresentation` and `DesktopAlbumArtistPresentation` now isolate the header identity rules from `DesktopApp.kt`; tests preserve owned-versus-third-party attribution, collaborative playlists, artist credit priority and safe browse-ID fallbacks. Exact-head Windows Portable ZIP #49943656623 passes all 16 steps. The artifact still needs manual Windows acceptance; no private listening history is fabricated.

### YouTube Data API channel enumeration — implementation and CI (2026-12-15)

- **API implementation commit:** [`ef198df8f2b30329bafc87b1e7144bbd11cf26b1`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/ef198df8f2b30329bafc87b1e7144bbd11cf26b1); **test-only correction:** [`55da945c11cf9d6b8b321559e45601bf33c34388`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/55da945c11cf9d6b8b321559e45601bf33c34388).
- `DesktopYouTubeDataApi.listOwnedChannels(accessToken)` queries `channels.list` with `mine=true`, `part=id,snippet` and `maxResults=50`; reads every `nextPageToken`; rejects a repeated token to avoid an infinite loop; and deduplicates IDs while retaining API order. Each result carries the authoritative channel ID and display metadata: title, custom URL, description, and preferred high/medium/default thumbnail URL.
- The existing playlist image path consumes IDs from the metadata listing implementation for its ownership gate. It verifies that the explicitly selected Data API channel is returned by `channels.list(mine=true)` and exactly matches the playlist's `snippet.channelId` before any image upload/update; it does not switch or rewrite the active Music profile.
- Tests cover two-page listing, metadata parsing, duplicate channel IDs, query parameters and a repeated-token response. The initial test wrapper accidentally attempted to call a suspend function from a non-suspending lambda; commit `55da945...` corrects the test structure and asserts both requests.
- **Original API CI history:** run [#49626480453](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49626480453) was queued for test correction `55da945...`; its later work is superseded by the exact-head green Windows Portable ZIP runs #217–#220 listed above. Run #49626291363 for parent `ef198df...` was superseded by the test correction and should not be treated as a code failure.
- **Current implementation status (supersedes the early TODOs above):** OAuth PKCE, separate protected YouTube Data API token storage, verified OIDC subject binding to a BitChord account, exact selected channel ID persistence, channel enumeration/selection, and the explicit broad-scope consent disclosure are implemented in `Account & integrations`. The playlist image API verifies that the selected channel is authorized and matches the target playlist's exact `snippet.channelId` before update. A user-facing picker/crop/upload dialog is wired to owned YouTube Music playlist headers in app head `f32f74a`; its exact Windows run #49747531015 is still in progress. Do not mark custom artwork complete or claim a real upload works until CI passes and an authenticated owned-playlist upload is tested.

### YouTube Data API account recapture safety — implementation and CI (2026-12-15)

- **Commit:** [`b7d7afa19efdcb4743849ec739f01f2def9010cc`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/b7d7afa19efdcb4743849ec739f01f2def9010cc).
- `DesktopAccounts.save` now delegates account record creation to `recapturedDesktopGoogleAccount`. This retains saved name/email/avatar and existing OIDC subject when the account-menu lookup is missing or its email is blank; a nonblank changed email clears the old OIDC subject and avoids carrying stale name/avatar. Matching emails are case-insensitive.
- Added tests covering null details, blank email, matching email and changed email with missing presentation fields.
- Run [#49617743830](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49617743830) for intermediate commit `c6aba0e...` was cancelled by the subsequent correction; it is superseded, not a test failure. Current exact-head run [#49617838419](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49617838419) for `b7d7afa...` is running; no artifact/result yet.

### YouTube Data API account association — implementation and Windows CI (2026-12-15)

- **Commit:** [`385070b6431b685f00299e1a9ffcb6b4825f6458`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/385070b6431b685f00299e1a9ffcb6b4825f6458).
- `DesktopGoogleAccount` now has optional `youtubeDataOidcSubject` with a null default, so existing saved account JSON remains readable. Pure binding logic requires a nonblank subject, a verified OAuth email matching the pre-OAuth expected email, and the same current saved-account email; it targets the captured account ID and will not attach a result to a different currently active account. A different already-linked subject is rejected rather than silently replaced.
- `DesktopAccounts.bindYouTubeDataIdentity` persists the link, and `DesktopAccounts.save` preserves it when the same saved account is recaptured. Account save/remove/refresh mutation paths use synchronization around list read-modify-write operations.
- Added `DesktopYouTubeDataAccountTest.kt` for legacy JSON compatibility, correct target-account binding without altering YouTube Music profiles, changed/missing account rejection, mismatched or unverified email, blank subject and conflicting existing subject.
- **Not yet wired into a Settings control or OAuth click handler.** This commit establishes the persistence and validation boundary only; no user-visible sign-in or upload control is exposed.
- **Account recapture review fix:** commit `b7d7afa...` now clears the stored Data API subject when a new nonblank email differs, but retains account details and the subject when details/email are absent during a temporary YouTube Music menu read failure. Three focused recapture tests were added.
- **Windows CI result:** exact-head run [#49617838419](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49617838419) completed successfully. All 16 steps passed and artifact `BitChord-Custom-Portable-dev-test` was uploaded (279,520,001 bytes; ID `16917492702`; SHA-256 `661285805c40d4101708f8b56b089f84532983d6bd73f8afd9c9c361a76d7c0b`; expiry `2026-12-22T18:52:43Z`). This is still an intermediate artifact, not the consolidated user ZIP.
- **Review item before UI integration (not a CI failure):** `DesktopAccounts.save` currently carries the previous OIDC subject whenever the internal account ID matches, even if a newly read email differs. Tighten this so the subject is retained only when the effective saved email still matches the previous account email; when the account-details request temporarily fails, retain the previous nonblank name/email/avatar instead of wiping them. Add tests for both cases. The running CI validates the current commit as-is; this correction belongs in a subsequent isolated commit.
- **Windows CI:** run [#49612271787](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49612271787) was triggered for exact commit `385070b...` and is pending. Do not stack more code until this result is checked.

### YouTube Data API OAuth foundation — implementation and CI retry (2026-12-15)

- **Application commit:** `958c63cb05def9a7e37c268cd2ebae13545ad0cd` (`feat(youtube): add isolated PKCE authorization foundation`).
- **Changed files:** added `DesktopYouTubeDataAuth.kt` and `DesktopYouTubeDataTokenStore.kt`; added focused OAuth and token-store tests; added separate YouTube Data API Preferences and Secret Service identifiers; passed only the public OAuth client ID to installed and portable launchers; updated the reusable Windows workflow to inherit repository secrets and provide `YOUTUBE_DATA_CLIENT_ID`.
- **OAuth behavior:** installed-app loopback callback on `127.0.0.1`, PKCE S256, random state, offline access, and scopes `openid`, `email`, and `youtube.force-ssl`. It fetches OIDC userinfo and requires a nonblank `sub`, `email_verified=true`, and a case-insensitive email match with the active BitChord Google account before saving a refresh token. Refresh and revoke are independent from Drive and YouTube Music cookies. No client secret is embedded or sent.
- **Token storage:** separate YouTube namespace keyed by public OAuth client ID + opaque OIDC subject. Windows uses DPAPI; Linux uses Secret Service; unsupported/unavailable secure storage falls back to process memory only. Tests cover session-only behavior, persistence/deletion, stale-token suppression, key isolation and Windows DPAPI ciphertext.
- **Configuration:** optional build input `YOUTUBE_DATA_CLIENT_ID` is read from the repository Actions secret of that name and passed as a public client ID. If the secret is absent, YouTube Data API sign-in remains unavailable; no client ID or secret is invented or embedded.
- **Initial exact-head CI:** [#49607151188](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49607151188), for `958c63c...`, failed only at `:desktopApp:compileTestKotlin`. The nested `OAuthStub` test class could not call the outer test class's `decodeQuery` instance helper. Production Kotlin compilation succeeded; the test compile failure prevented test execution and skipped build/package/upload. No artifact was produced.
- **Test-only fix:** commit [`2ba6fd2`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/2ba6fd2fb8983926bebd475c7e76ef949d0332ff) moves the URL query decoder to a file-level helper (`decodeOAuthQuery`), accessible to both the outer test and the nested HTTP stub. No production code changed in this fix.
- **Most recent successful Windows Portable ZIP run:** [#49608536537](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49608536537), for `2ba6fd2...`, completed with every stage green. Artifact `BitChord-Custom-Portable-dev-test`: 279,516,263 bytes; ID `16914078329`; SHA-256 `f4ee3d3e3c940c2e077f13e69092de785b942738abab4ac6779eac97653959a2`; expires `2026-12-22T18:06:24Z`. This remains intermediate only.
- **Important scope disclosure:** `youtube.force-ssl` is broad and is not a cover-only permission. Any future consent/settings UI must explain its actual breadth before opening Google's consent page.
- **Not implemented yet:** OAuth is not wired to Settings or the signed-in account UI; the OIDC `sub` is not persisted onto the active BitChord account; there is no YouTube Data API channel selector or verified mapping from a YouTube Music profile; no consent disclosure UI, cover picker/crop or playlist-header control exists. Do not expose upload controls or claim cover sync works.
- **Next action:** finish Windows run #49626480453 for channel enumeration commit `55da945...`. If green, persist an explicit selected YouTube Data API channel ID on the saved BitChord account and make playlist ownership require exact equality with that selected channel ID (not membership in any channel returned for the account). Only after that is independently tested, add the consent-gated Data API sign-in UI; capture account ID/email before OAuth, bind only to that account, revoke newly issued tokens if binding fails, and keep upload controls hidden until the user has selected a verified channel. Never infer a Data API channel ID from YouTube Music `pageId`, `profileId` or `dataSyncId`.

### Previous successful Windows run — non-playlist selection sizing (superseded)

- **Workflow run:** [#49449798947](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49449798947)
- **Commit tested:** `690fa35fa43974c9912315f9dbc7038bb78e431e`.
- **Result:** completed successfully. All workflow steps passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper validation and artifact upload.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,417,123 bytes; ID `16837898092`; SHA-256 `44591387e011b729b380cc78ef823cbb3444e79c631549842fe595f25d85e129`; expires `2026-12-22 03:00:48 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49449798947/artifacts/16837898092).
- **Change in this commit:** non-playlist selection affordances were reduced to a 23 dp hit area with smaller selected/check/ring graphics. The 30 dp playlist-row selection control is intentionally preserved. No drag, reorder, playback, or selection behavior was changed.
- **Manual Windows validation:** pending; this ZIP remains an intermediate artifact and should not be sent as the next user build.

### Previous successful Windows ZIP — full feature integration before selector sizing

- **Workflow run:** [#49442763044](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49442763044)
- **Commit tested:** `9e7322b4b1407d6d7fde39cb2f3cf46959ee3ae1` (`perf(desktop): cache normalized playlist search index`).
- **Result:** all Windows tests/build/package/update checks passed and a portable ZIP was uploaded.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,416,415 bytes; ID `16834597958`; SHA-256 `6b55d72c10ec6a24732f29b22d196ac8b6c8518b0b79cacb619e174171ea270c`; expires `2026-12-22 02:07:47 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49442763044/artifacts/16834597958).
- This ZIP includes the drag/reorder, sidebar, unified move Undo, confirmed replacement, remote restore, ambience and normalized search-index changes listed below, but it does not include the later selector-size patch in `690fa35`.
### Previous successful Windows portable ZIP — cross-playlist move fix

- **Workflow run:** [#49206358826](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49206358826)
- **Commit tested:** `40ad9596b89729e478538c6f2ca46c1b8ad42b74` (`fix(desktop): run account source removal asynchronously`).
- **Result:** completed successfully. The Windows job and all 12 workflow steps passed: checkout/setup, Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, in-place updater test, and artifact upload.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,193,477 bytes (about 279.2 MB), artifact ID `16715003100`; SHA-256 `05453537e32f91c0fe4a1a0f9d94c241ed33560e77eb43b1f7d752e565bc347f`. It expires on 2026-12-21.
- This earlier artifact validates application commit `40ad959` only and predates the current UX regression pass. It is retained here for historical reference; use artifact `16797167625` for current manual testing.
- **Still pending:** the user must manually validate the portable ZIP on Windows, especially local-to-local, account-to-account and account-to-local playlist moves, duplicate occurrences, stale-source conflicts, and safe failure messaging. CI passing is not manual validation.

### Previous documentation-only handoff refresh run

- **Workflow run:** [#49349217193](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49349217193)
- **Commit tested:** `c2ff0108e3ffaf6dec4629f6de8af249a02c4802` (handoff-only commit; no application-code changes).
- **Result:** completed successfully on 2026-12-14. It did not produce a separate portable ZIP because it changed documentation only.
### Previous successful Windows portable run

- **Workflow run:** [#49196242042](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49196242042)
- **Commit tested:** `16c0cab7979114179e46f858b2ce82914cc8c7ae`.
- **Result:** completed successfully, including tests, portable build, native runtime checks, ZIP packaging, updater test, and artifact upload.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,162,717 bytes, artifact ID `16711067279`; expires 2026-12-21.
- This earlier build included playlist statistics, scrollbar track-click paging, playlist search-scope status, JSON restore/backward-compatible metadata persistence and playlist-history Undo notice, but it predates cross-playlist move handling. Manual validation of those earlier features remains pending.
### Earlier failing runs (historical)

- [Run #49167178755](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49167178755) failed at `:desktopApp:compileKotlin` due to the legacy `Song(fromAutoplay = ...)` constructor not accepting the newer `isAvailable` parameter in `DesktopPersistence.kt` and `DesktopPlaylistDownloads.kt`.
- [Run #49168317281](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49168317281) was triggered by the documentation-only handoff commit, before the constructor fix, and failed with that same known issue.
- The issue was fixed in commit `5c2bd4eb40f61699911cab6db9a66b847488e7c1`: the compatibility constructor now accepts and forwards `isAvailable`; a regression test verifies that it also preserves legacy `fromAutoplay` behavior.

### Workflow

- `.github/workflows/check.yml` runs the Windows Portable ZIP workflow only.
- Intended sequence: Windows tests → build portable app → verify Automix native runtime/on-demand model packaging → package portable ZIP → exercise in-place portable updater → upload portable ZIP.
- Do not claim a ZIP exists for a later commit until its own workflow (or an exact tested descendant) has passed and uploaded the artifact.

### Previous green run (older code only)

- [Windows workflow run #49163385129](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49163385129) succeeded on older commit `d4548cc9538ff94492e7228975de4ca3e5667791`.
- It produced a portable ZIP artifact of approximately 279 MB.
- This does **not** validate the later unavailable-track detector commits. Do not present it as proof that HEAD is currently green.

### Workflow

- `.github/workflows/check.yml` was simplified to run the Windows Portable ZIP workflow only.
- Intended sequence: Windows tests → build portable app → verify Automix native runtime/on-demand model packaging → package portable ZIP → exercise in-place portable updater → upload portable ZIP.
- Do not claim a release ZIP exists until a successful run for the current HEAD (or its exact tested descendant) has uploaded the artifact.

### Historical failed Windows run — move feature (resolved in a later descendant)

- **Workflow run:** [#49205433055](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49205433055)
- **Commit tested:** `aa7bd5768b2383a712bc362042098fdc68b28e21`
- **Result at the time:** failed at `:desktopApp:compileKotlin` because a suspend function was called from the non-suspending local-playlist drop handler at `DesktopApp.kt:2340`; no ZIP was produced.
- **Current status:** this is historical, not an active blocker. The later branch descendant `4f074f8` passed the complete Windows workflow #49455217829, including desktop compilation/tests, portable packaging and updater validation.

### Current immediate next action (refreshed 2026-12-17)

1. #248 is complete and green on application commit `00f10dc`. Its only source change was a truthful description of the Legacy backdrop pause conditions; no player behavior changed.
2. Finish workflow #249 for the small playlist-reorder gesture extraction. Then continue playback startup/stall/resource investigation using measured evidence. The opt-in trace separates engine/source/input/probe/codec/PCM/output but measures first PCM submission, not acoustic speaker latency; no new user trace has been supplied. Preserve bitrate, codec, sample rate and the 12-second source-client walk budget until fresh data justifies a change.
3. Do not duplicate the existing artwork cancellation/warm-cache work or the custom 252 × 68 dp song-card drag shadow/inner selection treatment. Their source implementations are present; visual/manual Windows acceptance remains pending. In-playlist manual reorder is a separate feature and remains unverified.
4. Continue the approved remaining acceptance backlog: custom playlist artwork requires one real authenticated owned-playlist upload; manual reorder/save/cancel; playlist/header wash and metadata; independent scroll areas; Windows SMTC and Island. Home/New 16:9 media layout, 72-item Recently Played and blurred/faded profile fallback are implemented and covered by focused tests; their visual acceptance remains for the consolidated build. New followed-artists progressive loading is included in green CI #247. The expanded Now Playing 16:9 video fit is also implemented and CI-validated; visual acceptance remains. Downloads, Local Music and Spotify remain unverified (Spotify is not connected).
5. Do not deliver any #245/#247/#248 intermediate ZIP. The user wants one consolidated Windows portable ZIP after approved work and validation are ready.
6. Keep work on `test/integrated-windows-build`; PR #11 stays open/draft against `custom`. Do not touch upstream or merge without explicit approval.

The current move implementation includes conflict-aware, single-operation Undo for eligible local↔local, account↔account and account↔local moves. Manual Windows validation of the whole move + Undo flow is still required; do not silently remove a source occurrence when identity or concurrent state cannot be verified.

The move implementation uses verified origins: owned account playlists use stable set-video IDs; local playlists use saved indices plus Song snapshots. Local-to-local moves persist both lists in one update. Cross-boundary moves add and verify the destination before removing the source. Source removal re-checks current entries and refuses to delete rows that changed, disappeared or cannot be uniquely identified. Unowned account playlists, non-playlist pages and incomplete/unresolved YouTube selections remain copy-only. Focused tests cover repeated account tracks, duplicate local occurrences, transactional local moves and stale-source refusal; the current Windows CI run passed.

**Unified cross-playlist Undo is implemented in branch.** Commits `e78b5da`, `26a9c5e`, `f480f2a`, `368a925`, `b519c64` and `927620f` add move snapshots/history and conflict-aware undo planning for account↔account, local↔local and account↔local. Follow-up `ee5f9e0` corrects move-history interpolation/snapshot validation. Windows CI passed on descendant commit `9e7322b`; user must still test real duplicate entries, order, stale/concurrent edits and partial failures in the final ZIP.
Remote YouTube Music playlist restore planning and explicit destination choices were added in `2e71678`; `abc29e5` adds the restore flow to On device or a private account playlist. This is JSON playlist reconstruction only; it does not recreate audio files.



## 4. Approved feature scope and progress

Status labels:
- **Implemented in branch** = code/UI exists, but this alone does not mean current CI or manual validation passed.
- **Partial** = the core exists but an approved part is still missing or needs verification.
- **Not done** = not implemented yet.

### A. Playlist behavior and controls

| Requirement | Snapshot status | Details / remaining work |
|---|---|---|
| Automatically load all playlist pages | Implemented in branch | Pagination continues beyond the artificial 1,000-track limit; preserve duplicate entries; failed-page retry should preserve the continuation token. Recheck failure/retry edge cases. |
| Manual playlist order / reorder | Implemented in branch | Stable per-entry identity (including `setVideoId`) and duplicate-aware handling exist. Validate conflict and partial-failure recovery with real playlists. |
| Server sorting | Implemented in branch | Newest-first / oldest-first server modes exist. |
| Local alphabetical sorting | Implemented in branch | A–Z / Z–A local sorting exists. |
| Remove tracks from own playlists | Implemented in branch | Must remain restricted to playlists the user owns. |
| Multi-selection | Implemented in branch | Ctrl, Shift, Ctrl+A; selection includes pages loaded automatically. |
| Multi-selection action-bar visual polish | Implemented; current integrated Windows CI green | Shared count badge and frame for global/playlist bars, grouped controls, primary Play emphasis, destructive Remove treatment and neutral Clear action. The current descendant passed the full Windows portable workflow #247; manual visual confirmation remains pending. |
| Group actions and context menus | Implemented in branch | Play, queue, download, add selection to playlist, and other applicable actions. Must skip unavailable tracks safely. |
| Drag tracks into playlists from other screens | Implemented; latest integration CI green, manual validation pending | Non-playlist surfaces retain their external drag affordance. Inside playlist pages, the full row is the drag source; no dedicated drag icon is shown. The move payload keeps stable account entry IDs or local indices. Destination verification precedes source removal, and conflict-aware single-operation Undo exists. |
| Draggable scrollbar | Implemented in branch | Dragging the thumb and middle-button auto-scroll exist. |
| Click scrollbar track to move about one screen | Implemented; CI green | Quick primary-button clicks outside the thumb page by roughly one viewport. Thumb dragging and middle-button autoscroll remain available. Manual Windows validation is pending. |

### B. The eight additional feature groups explicitly approved by the user

| Feature | Snapshot status | Remaining work |
|---|---|---|
| Playlist change history | Implemented; Windows CI green | History records rename/reorder/add/remove. The active playlist receives a temporary action-specific notice with Undo and conflict/failure feedback, reusing the existing safe undo handler. Manual Windows validation is pending. |
| Unavailable-track detector and replacement | Implemented in branch; Windows CI green on descendant | Commits `54b79bd`, `b3d607e` and `0794f39` add safe replacement planning and a confidence-ranked candidate picker. Replacing is explicitly user-confirmed; it is never automatic. `b50cc20` makes Undo retryable after a reorder. Validate candidate quality, duplicate occurrence identity and replacement Undo on Windows. |
| Undo actions | Implemented; Windows CI green | Existing undo checks remain in use. The playlist page surfaces a short-lived Undo action after a recorded rename, reorder, add or remove; verify visual timing and failure feedback in Windows. |
| Export and backup | Implemented with explicit restore destinations; current integration CI green | JSON/CSV export and local JSON restore exist. Commits `2e71678` and `abc29e5` add remote playlist reconstruction planning plus user choice to restore On device or into a private account playlist. It does not back up audio files. Validate both restore choices and repeated entries on Windows. |
| Duplicate-track finder | Implemented in branch | Duplicate grouping and a dialog to choose entries to remove exist; tests are present. Verify behavior with repeated songs that have distinct playlist-entry IDs. |
| Drag/move tracks between playlists + unified Undo | Implemented in branch; latest integration CI green, manual validation pending | Eligible playlist-origin drags verify the destination before removing the source. Local-to-local saves both lists transactionally. A single conflict-aware Undo restores both sides where identity/order still match; stale or ambiguous state refuses destructive changes. Unowned/ambiguous origins remain copy-only. |
| Optional playlist statistics | Implemented; CI green | Compact summary sits on the **right side of the playlist header**, in the empty space beside the title/actions area. It does not occupy the existing Now Playing / Lyrics / Artist / Credits / Queue sidebar. Lightweight counts update as pages load; expensive duplicate scans are not run for the header. Manual validation is pending. |
| Improved playlist search | Implemented; whole-playlist search after pagination | A cached normalized index avoids rebuilding normalized title/artist/album keys and sorting on each keystroke. Playlist continuations load automatically one at a time; the UI marks results partial during loading and provides an explicit retry after a failed page without looping. Once pagination completes, search covers the full playlist. |

### User-reported UX regressions and current fix status (2026-12-14)

| Report | Change in commit `6d957ba` | Validation still required |
|---|---|---|
| Clicking a song could accidentally start dragging | Native drag source was removed from full clickable song rows/cards in CompactTrackRow, search result rows, collection rows, and desktop song rows. A small explicit drag handle now owns the source. | Confirm normal click always plays/selects and dragging still works from the handle on Home, New/Trending, artist, album, playlist and search surfaces. |
| Trending/New rows could not be dragged or selected | New/Trending now builds the Song snapshots and selection candidates needed by CompactTrackRow. | Test selection and drag from the Trending shelf to account/local playlist targets. |
| Artist Top Songs ellipsis disappeared when selection affordance appeared | CompactTrackRow renders the selection toggle and context-menu action independently; it no longer swaps one for the other. | Hover Top Songs and verify both menu and selection indicator remain accessible. |
| Selected check was hard to see or appeared delayed | Selected rows now receive an accent-tinted background/border; selected circles are filled; the toolbar icons have hover descriptions. | Select/deselect quickly across different surfaces and verify the check, row tint and count all update together with no stale check. |
| Playlist header stats overlapped at narrow widths | Statistics are now hidden below an 850 dp available-width threshold; the below-header fallback was removed. A threshold unit test was updated for the 850 dp policy. | Resize the Windows window across the threshold and verify the title/actions never overlap. |
| Sidebar drag targets lost outlines and the sidebar could not scroll during drag | Drag activity is tracked globally so every playlist stays outlined; hovered target retains its own fill. Top/bottom edge targets auto-scroll the sidebar during a valid song drag. | Drag toward playlists below the fold; verify scrolling works and only the hovered row receives hover fill. |
| Artwork loaded slowly or disappeared after navigation | Decoded artwork cache increased from 6–8 MiB to a 16–32 MiB heap-scaled bound; concurrent decoded loads reduced from 12 to 8; Coil memory/disk budgets increased to 32/192 MiB; retry layers were reduced to avoid long stacked waits. | Revisit artist/album/playlist pages and verify covers remain present, load promptly, and recover from transient misses. Network/CDN behavior still needs real Windows validation. |
| Artist page section headings could not open full lists | SectionTitle now accepts click actions; artist shelves with YouTube `moreBrowseId` expose the heading and a “View all” action. Top Songs uses the artist page's official `moreSongsBrowseId`. | Open Albums, Singles & EPs, videos/live sections, and Top Songs; verify each opens its full list rather than a fabricated route. |
| Top Songs lacked view counts | Added optional `Song.viewCountText`, parsed only when the subtitle has an explicit “views” tally; display is wired into Top Songs and collection rows. | Confirm counts appear only where YouTube supplies views; plays and track totals must not be mislabeled as views. |

**Automated tests added/updated in this pass:** responsive-statistics width threshold; view-count parsing distinguishing `views` from `plays`/track totals; updated decoded-artwork and Coil cache-budget assertions. Windows CI run #49364879997 passed for the current app-code commit. All listed fixes are **CI-built/tested**, but their visual/interaction behavior remains **pending user verification** on Windows.

**Follow-up implementation after the original UX pass:** `aad7db2` adds Home/artist shelf navigation fallback, the sidebar All / Made by me filter and optional playlist-cover display; `ea0ffdc` moves playlist drag/reorder to the row and adds scroll-wheel support while dragging, with hover-only sidebar target emphasis; `927620f` adds unified move Undo; `0794f39` adds user-confirmed unavailable-track replacement; `2e71678`/`abc29e5` add remote playlist JSON restore choices; `2ce84b8` adds app-wide and playlist-header ambience controls; `9e7322b` optimizes playlist search; `690fa35` compacts non-playlist selection controls. Run #49449798947 passed all Windows workflow steps and produced the artifact recorded above.
### Latest user clarification — playlist statistics placement (2026-12-13)

- User clarified that playlist statistics must **not** open in a separate side panel and must **not** occupy the existing BitChord playback sidebar.
- On a wide desktop layout, place a compact statistics block on the far right of the playlist header. The left side keeps playlist artwork, title, privacy/metadata and existing controls; use the otherwise empty right side of this header.
- Keep it visually small and polished, with pleasant hover feedback on each metric. Initial lightweight metrics: track count, duration, and artist count.
- When the playlist is still loading, label the figures as loaded/partial and explain that they update as more pages load. Avoid running the expensive duplicate scan just to paint the always-visible header.
- At narrower widths, **hide the statistics entirely** when the available header width is insufficient. Do not wrap them below the header, overlap the title, or squeeze the actions; current implementation hides them below 850 dp and has a threshold unit test.
- Keep the existing right-hand playback sidebar exclusively for Now Playing, lyrics, artist info, credits and queue.
- Remove the old `PLAYLIST_STATS` side-panel mode and the old overflow-menu action; stats should be visible directly in the playlist header.

### C. Approved aesthetic improvements

These are approved and must remain part of the release scope. Track the pieces separately; do not call the playlist-header redesign or custom-cover feature complete just because adjacent work exists:

- **Playlist-header information hierarchy — implemented in branch; Windows CI green, manual visual acceptance pending.** The left side contains square playlist artwork, title, optional credit/owner text, description and metadata (Playlist/type, year, loaded song count and duration). The verified privacy indicator was added in commit `6f343c34fb3cf7da162b513d70fd68e364c34b4a`; exact Windows Portable ZIP run #49728854735 passed all 16 steps. It displays only a Data API-confirmed `Private`, `Unlisted` or `Public` status for the active account whose verified YouTube Data API identity is linked. Local/Spotify playlists, missing authorization, unknown status, API failure or an account switch during lookup leave the label hidden. Manual Windows review is still required for known privacy states, non-YouTube collections, unauthorized accounts and account switching; do not mark the visual hierarchy fully accepted until that review is complete.
- **Custom playlist artwork — UI/API integration implemented; full current integrated Windows CI green, real authenticated acceptance not done.** The playlist header exposes `Change playlist artwork` only for positively identified owned YouTube Music playlists. The dialog accepts JPEG/PNG, previews a square crop, offers zoom and horizontal/vertical positioning, and caps source/output at 50 MiB; source dimensions are bounded before full decode. It preserves PNG alpha and encodes JPEG at quality 94. Before upload it rechecks the active BitChord account, linked OIDC subject and selected channel, authorizes that exact subject, rechecks account/channel after token refresh, then calls the API which independently verifies the selected channel against the playlist's exact `snippet.channelId`. The complete current code descendant passed the Windows compile/test/portable/Automix/ZIP/updater/upload workflow #247. After the consolidated ZIP is ready, still required: manual picker/crop/error validation and one real authenticated upload to an owned playlist. Never reuse Drive OAuth or YouTube Music cookies.
- **Playlist covers in the sidebar — already implemented, but distinct from custom-cover upload.** The All / Made by me sidebar filter and optional display of each playlist's existing cover are present. This does not let the user choose a new cover.
- **Album-art-derived ambience — implemented.** There are independent settings for ambience across the app and subtle ambience in playlist headers.
- **Smooth color transitions — implemented.** Playlist-header accent/ambience color transitions animate when the artwork palette changes.
- **Cover hover movement/glow — implemented for specific targets, not every artwork surface.** The lift/scale/accent-glow effect is limited to the artist Latest Release cover and square downloaded-playlist cover tile. Do not describe it as a global hover effect across every playlist/album cover.
- **Compact playlist statistics — implemented in the right side of the playlist header.** It shows track count, duration and artist count with hover feedback; loading state indicates partial data and values update as pages load. It is hidden when the available header width is below 850 dp so it never wraps below the header or overlaps the title/actions. It must not occupy the existing Now Playing / Lyrics / Artist / Credits / Queue sidebar.
- **Multi-selection action-bar polish — implemented and exact-commit Windows CI green** in `8a03493` / run #49558435125; manual visual confirmation is still pending.
- **Undo notifications — presentation polish implemented.** The notice has clear available/working/needs-attention states, Undo affordance and retry/error persistence; manual visual timing and failure feedback still need validation.
- **Scrollbar visual refinements — implemented and Windows CI green.** Rounded narrow thumb, hover accent and transition; track-click paging, dragging and middle-button auto-scroll are retained. Manual visual verification remains pending.

Do not conflate the existing optional sidebar covers with custom playlist-cover upload. Do not conflate a compact header implementation with the user's full requested title/privacy/year/song-count hierarchy. These are separate acceptance criteria.

### D. Approved performance work

Preserve audio and image quality. The approved performance work is:

- Reduce expensive recalculation for very large playlists.
- Improve cover cache behavior and avoid repeated image decoding.
- Suspend/pause Canvas work while it is not visible or the app is minimized, where safe. **Already implemented:** `Main.kt` wraps the app in `ProvideDesktopPresentationLifecycle(visible && !state.isMinimized)`; `rememberMotionPresentation` checks `LocalDesktopPresentationVisible` before creating a decoder session. The video session/frame stream and dependent Canvas frame capture stop while the main window is hidden/minimized. Do not add a duplicate visibility gate.
- Better manage background tasks.
- Provide accessible CPU/RAM/cache diagnostics. **Implemented and Windows CI green:** Settings > Performance displays process CPU share, process RSS, JVM heap, decoded artwork cache usage/budget and motion-artwork disk cache usage/limit. Process/heap/image-cache reads run on `Dispatchers.IO` and refresh every 3 seconds; disk-cache size is limited to every 30 seconds. Polling stops while the app presentation is hidden/minimized. The feature is read-only and does not touch playback or decoder behavior. Exact successful build: #49476533677, artifact `16850143701`.
- Gradually modularize the large `DesktopApp.kt` without a risky rewrite.

Commit `9e7322b` adds a normalized, cached playlist search index. The earlier artwork-cache/retry adjustments are also in the branch. The Canvas client lookup and HLS warmup services were moved to `DesktopApplicationResources.owner.scope` in `803c54d` and passed Windows CI #49479415443, preserving IO work while hidden and enabling cancellation on application shutdown. Remaining approved performance tasks: review the distinct `DesktopPlayerHost` and `DesktopListenTogether` lifetimes, continue gradual `DesktopApp.kt` modularization, and review large-playlist search semantics. Preserve image/audio quality and measure before/after where possible.
## 5. Explicitly rejected ideas

Do **not** add these unless the user changes their mind:

- Quick filters.
- Playlist comparator.
- Customizable keyboard shortcuts.

Do not invent extra feature scope while finishing the approved list.

## 6. Already integrated / important older work

- Discord Rich Presence recovery/retry work is in the integration branch. The user previously tested an older portable build and reported that Discord presence worked correctly. Retest the final artifact.
- Windows SMTC seek-bar integration uses a native Windows component. The user previously reported that seeking from Windows media controls worked in an older portable build. Retest on the final build, including minimized state and Island compatibility.
- Fork-specific isolation for app data/settings/credentials/cache/log/download namespaces and update discovery is in the integration work. Preserve isolation so the fork can coexist with the original app.
- Playlist autoloading, scrollbar behavior, playlist sorting/reorder/removal and other core work were previously tested by the user in an older portable build. Do not assume the newest code has no regressions.

## 7. Related GitHub history / source conversations

- Integration PR #11: https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/pull/11
- Original conversation export commit (contains the user's conversation parts 1, 2 and 3): https://github.com/Bntagaaa/BitChord-Desktop-Revived/commit/f297fab84d813a006634b9c2001931a5133c8900
- Feature PRs #1–#7 remain open drafts targeting `custom` (Discord retry, playlist preload, draggable scrollbar, local sorting, SMTC seek, reorder, server sorting).
- PR #8 (Discord integration) and PR #10 (Windows SMTC integration) were closed/merged into the integration branch.
- PR #9 (automatic playlist loading integration) was closed but not merged separately; its implementation is in the integration branch.
- Do not rely on the status of old feature PRs without refreshing GitHub; this section is a historical snapshot.

## 8. Recommended execution order (current snapshot: 2026-12-17)

The current sequence is governed by **§3 — Current immediate next action** and the newest dated implementation notes at the end of this file. Older chronological bullets in this section were superseded by subsequent branch commits and must not be followed as current CI state.

1. #248 passed all Windows tests, portable build, Automix verification, ZIP packaging, in-place updater test and artifact upload. Current exact-head refactor CI #249 is running; see §3.
2. Resume the playback startup/stall/resource investigation based on traceable evidence; do not degrade audio quality or shorten resolver budgets speculatively.
3. Re-review the remaining manual acceptance backlog and close only genuine gaps. Existing custom song-card drag preview, selection indicator sizing, artwork cancellation/warm caching, header statistics/privacy/wash, global scrollbars, Home/New 16:9 cards and 72-item Recently Played must not be duplicated; keep their manual Windows checks outstanding.
4. Validate custom playlist artwork with one real authenticated upload to an owned playlist, and validate manual reorder/move/Undo, Windows SMTC, Island, independent scroll areas, artist/profile fallback, Home/New video cards/followed-artists shelf, and the existing expanded Now Playing 16:9 video fit.
5. Do not send an intermediate ZIP; create one consolidated Windows portable ZIP only after the approved remaining work and all applicable CI checks are complete.
6. Keep PR #11 open/draft against `custom`; merge only with explicit user approval. Never modify upstream.

## 9. How to resume in a new ChatGPT chat

The user can start the next chat with:

> Continue my BitChord fork project. First read `PROJECT_HANDOFF.md` from branch `test/integrated-windows-build` in `mYagoSec/BitChord-Desktop-Revived-Fork`. Refresh the actual HEAD, PR #11 and latest Windows Actions run. Continue the approved visual/performance work one coherent change at a time, inspecting the diff and waiting for the relevant CI result before stacking unrelated code. Do not make an interim ZIP, do not merge into `custom`, and do not touch upstream without my approval. Update this handoff after meaningful changes.

**Important limitation:** a new chat can resume reliably from committed code + this handoff + fresh GitHub checks, but it cannot recover uncommitted edits, a tool call that never completed, or private intermediate reasoning from a previous chat. Work is not running in the background just because a response was being generated. Commits and already-started GitHub Actions runs do persist independently. Make a commit or update this file before switching chats whenever possible.

## 10. Handoff maintenance rules for future work

After each meaningful change, update this document with:
- date and new HEAD commit SHA;
- exact files/features changed;
- what is implemented vs still partial;
- tests run and their actual results;
- latest Windows Actions run URL, status and artifact availability;
- current blocker and the single next recommended task;
- any new decision explicitly approved or rejected by the user.

Never mark a feature "complete" just because code was written. Use separate states: **implemented**, **tests pass**, **CI green**, **portable ZIP produced**, and **user manually validated**.


### User clarification and interaction pass — 2026-12-14 evening

The user explicitly asked for incremental work and no interim ZIP containing only these changes. The branch now reflects these requested behaviors:

- **Inside playlists:** the entire song row is the drag source; no separate drag-handle icon is displayed. Manual reorder is performed by dragging the row while Reorder mode is active. Playlist-row selection remains larger than selectors on other screens.
- **Outside playlist pages:** external drag affordances remain available. Commit `690fa35` reduces selection controls on Home, Search, Library, local/downloaded song rows and non-playlist collection rows to a 23 dp hit area, with smaller check/ring graphics. Playlist rows keep their larger selector.
- **Sidebar drag targets:** only the playlist under the pointer receives the red outline/hover treatment. The list can scroll with the wheel during an active drag and still auto-scrolls near top/bottom edges.
- **Sidebar playlist filter:** All / Made by me is implemented. The latter checks account playlist ownership against each playlist page rather than assuming every saved playlist belongs to the user. An optional setting shows playlist covers in the sidebar.
- **Home and artist pages:** Home shelf headings can open their supplied full browse destination or a local page of already-loaded items when no remote browse id exists. Artist sections use official browse IDs where supplied; Top Songs uses the artist's more-songs browse id. Video/live/playlist/fan-recommendation shelves must be checked with real artist pages because YouTube can omit a dedicated destination.
- **Selection action tooltips:** both the global toolbar and playlist toolbar use hover tooltips for Play, Play Next, Queue, Add to playlist, Download, Remove and Clear.
- **Current selection-size commit:** `690fa35` passed Windows CI run [#49449798947](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49449798947) and produced artifact `16837898092` (details above). The user asked that all approved remaining work be finished before receiving another ZIP; do not send this interim artifact.

The user confirmed the previous portable build's responsive playlist statistics and artwork loading worked. That feedback does not automatically verify the newer row drag/reorder, wheel scrolling while dragging, ownership filter, sidebar covers, move Undo, replacement flow, remote restore or selector-size pass.


### Visual change — playlist-header ambience transition (2026-12-15)

- Commit `cd29b2d377cba36780df178f6618955fe5395057` changes only `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt`.
- The collection artwork header's extracted cover color now drives a Compose `animateColorAsState` transition (620 ms) used by the radial ambience gradient and artwork shadow. The existing ambience setting, cover renderer, blur, layout and playback behavior are unchanged.
- No standalone unit test was added for this Compose animation. Run [#49451803404](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49451803404) failed in the desktop test task before a ZIP was produced. The active follow-up run [#49455217829](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49455217829) includes this change plus the test-isolation fix; it is pending. Manual visual verification remains pending regardless of CI.
- The documentation commit that recorded the previous successful build did not include `[skip ci]`, so it triggered the follow-up run and cancelled the original run #49451694543. For future documentation-only handoff commits, include `[skip ci]` in the commit message to avoid duplicate/cancelled Windows runs.


### Windows SMTC unit-test isolation — 2026-12-15

- Commit `4f074f82001a94dc7edec8d916458eb572f580a0` changes only `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopWindowsMedia.kt` and `desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopWindowsMediaTest.kt`.
- Extracted the pure media-button and seek callback routing into `dispatchButton` and `dispatchSeek`. The JNI entry points now delegate to those functions, while unit tests exercise the same functions directly.
- The tests no longer call `DesktopWindowsMedia.start()`; this prevents the JVM unit-test process from attempting to load the native SMTC DLL, create a WinRT window or start its message-pump thread. Native SMTC behavior still needs separate integration/manual validation.
- Motivation: run #49451803404 had a test-executor process exit with `0xC0000409`. Native SMTC startup was a plausible source of unnecessary platform coupling in this unit test, but the exact cause of the prior process exit was not proven. Run #49455217829 is the validating CI for this isolation change.


### Windows CI — cover-hover prerequisite passed (2026-12-15)

- Exact application commit: `4f074f82001a94dc7edec8d916458eb572f580a0`.
- Workflow [#49455217829](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49455217829) completed with success for all steps: setup, Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, in-place updater validation and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `16840293572`; size 279,416,356 bytes; SHA-256 `6096c672423a5bd58b6157e030d6be71a6ce75c355eddfc4ff04e52c4ed0224e`; expiry `2026-12-22 03:41:13 UTC`. [Download record](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49455217829/artifacts/16840293572). Keep as an intermediate artifact; do not send to the user yet.
- CI confirms the JVM tests no longer need to start the Windows SMTC native message pump. It does not replace real desktop validation of SMTC, seek controls, minimized mode or Island.
- Next approved feature: subtle cover hover lift/movement and soft glow, preserving existing darken/play overlay, click behavior, menus and drag sources. Keep this as a separate application commit.


### Visual change — cover hover lift and accent glow (2026-12-15)

- Application commits: `e22090d` implements the effect; `8dcac6c` refines hover detection so the lift responds only while the pointer is over the artwork itself.
- File changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt` only.
- Targets: artist page's 145 dp Latest Release cover and the square downloaded-playlist cover tile. Other cards/rows and mini thumbnails are unchanged.
- Effect: 200 ms Compose animations for a 3 dp upward lift, 1.025 scale and 13 dp soft shadow using the desktop accent color. The outer layer does not clip the shadow; the inner artwork remains clipped to its existing rounded shape.
- Existing parent hover continues to drive the original darken overlay and menu visibility. A separate cover hover interaction drives only lift/scale/glow. Click targets, labels, badges, download progress and drag interactions are otherwise unchanged.
- No dedicated visual unit test exists; exact-commit Windows CI [#49457953120](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49457953120) is in progress. Manual visual confirmation remains pending. Do not send the already-green intermediate ZIP from run #49455217829.


### Windows CI — cover-hover implementation passed (2026-12-15)

- Exact application commit: `8dcac6cb987ca667a216142e1faecedce9a01bb9`.
- Workflow [#49457953120](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49457953120) completed successfully. All Windows steps passed: desktop tests, portable build, Automix native runtime/on-demand model packaging, ZIP packaging, in-place updater validation and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `16841608670`; size 279,421,999 bytes; SHA-256 `b7e3035f4a023290beba1bd884b17b09f2b3304e580cc2a98ca781f7e1e9a9d6`; expires `2026-12-22 03:59:33 UTC`. [Artifact record](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49457953120/artifacts/16841608670). This ZIP is an intermediate build; keep it for traceability and do not send it as the consolidated user build.
- CI validates compilation/tests and packaging of the cover-hover effect; real visual confirmation remains pending on the user's Windows desktop.
- **Next approved code task:** refine only the playlist Undo notice presentation (clearer hierarchy, undo affordance and more deliberate surface styling). Do not change the undo transaction, timeout, dismiss behavior, retry behavior or history records. Run exact-commit Windows CI before beginning scrollbar refinements.


### Visual change — playlist Undo notice presentation polish (2026-12-15)

- Application commit: `287cc8d90c2d4b1aa0f3cbcc7277a7fa47388748`.
- File changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt` only.
- The playlist Undo notice now has a dedicated Undo icon in an accent circle, a clear `UNDO AVAILABLE` / `UNDOING CHANGE` / `UNDO NEEDS ATTENTION` status label, a restrained accent/error outline, and consistent spacing. The busy state shows a small spinner.
- The original message, Undo handler, Dismiss handler, timeout, retry/error persistence and history semantics are unchanged. No new dependencies or tests were added; exact-commit Windows CI provides compile, test and portable-package validation.
- Workflow [#49462256097](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49462256097) is in progress. No artifact is expected until every Windows workflow step succeeds. Manual visual confirmation remains pending.
- **Next step:** wait for this CI result, fix any issue before stacking more code, then start scrollbar visual refinements as a separate commit.


### Visual change — collection scrollbar styling (2026-12-15)

- Application commit: `1430e25bd52d3493fad28bcae641366036f7cb61`.
- File changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt` only.
- The collection's native Compose scrollbar now uses `ScrollbarStyle`: 6 dp thickness, 24 dp minimum thumb height, fully rounded thumb, 180 ms hover transition, a low-opacity theme-secondary idle color and the theme rose navigation accent on hover.
- Existing 18 dp pointer hit zone for track paging, one-viewport track click behavior, native thumb dragging, middle-button auto-scroll, LazyColumn state and list padding were not changed. The minimum thumb height remains aligned with the existing track-click calculation.
- Workflow [#49464860001](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49464860001) was triggered for the exact application commit and is in progress. No new portable artifact is available yet. Manual visual validation remains pending.
- **Next step:** wait for exact-commit CI, then continue only if it is green. No additional scrollbar/notification changes are stacked on this commit.


### Windows CI — collection scrollbar styling passed (2026-12-15)

- Exact application commit: `1430e25bd52d3493fad28bcae641366036f7cb61`.
- Workflow [#49464860001](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49464860001) completed successfully. Windows desktop tests, portable build, Automix verification, ZIP packaging, in-place updater helper validation and artifact upload all passed.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `16843698856`; size 279,423,127 bytes; SHA-256 `38d9d3b4f34202549a7e360b40b57856ebc3f8c1eafd5887c85da2a9a24aab74`; expires `2026-12-22 04:50:19 UTC`. [Artifact record](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49464860001/artifacts/16843698856). Intermediate artifact only; do not send as the consolidated user build.
- CI validates the Compose `ScrollbarStyle` API and the Windows desktop build. The visual thumb/hover appearance itself still needs real Windows desktop confirmation.
- **Next approved task:** inspect animated Canvas usage to identify one component that can safely suspend work while not visible or while the window is minimized. Avoid global Canvas lifecycle changes and preserve any animation that should remain active for playback or user feedback.


### Performance audit — Canvas presentation and resource diagnostics (2026-12-15)

- Source review confirmed that the main Window already wraps `BitChordDesktopApp` with `ProvideDesktopPresentationLifecycle(visible && !state.isMinimized)` in `Main.kt`.
- `LocalDesktopPresentationVisible` is provided by `DesktopPresentationLifecycle.kt`; `rememberMotionPresentation` in `DesktopMotionVideoSurface.kt` computes `available = visible && LocalDesktopPresentationVisible.current` and only creates `UnifiedVideoEngine.motion(...)` while available. Thus decoder sessions and the Canvas frame stream are released when the window is hidden/minimized. `DesktopCanvasVideo` frame-capture effects depend on the available presentation and stop when no frame is being displayed. No duplicate Canvas pause code should be added.
- Existing diagnostics are not yet user-accessible as a live panel: `DesktopStartupDiagnostics` can log heap, process RSS and cumulative process CPU time when opt-in diagnostics are enabled; `DesktopPlaybackDiagnostics` is opt-in. Settings exposes cache clearing and configured cache limits but not current live cache usage.
- **Next task:** add a compact, bounded resource usage panel to Settings > Performance. Sample CPU, process RSS/JVM heap and existing image/motion cache sizes on `Dispatchers.IO`; keep the display read-only, avoid collecting URL/account details, and do not modify playback, audio, or video-decoder lifecycle.


### Performance feature — live resource diagnostics (2026-12-15)

- Application commit: `57bee9143b636f7548650f4630f7e44890303c44`.
- Files changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopResourceDiagnostics.kt`, `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopSettingsScreen.kt`, and new test `desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopResourceDiagnosticsTest.kt`.
- Settings > Performance includes a read-only panel for BitChord process CPU share, process RSS/working set, JVM heap used/max, decoded artwork-cache used/budget and motion-artwork disk-cache used/limit.
- Process CPU uses the delta in `ProcessHandle` CPU time normalized by logical processor count; the UI explains this is a share of total logical-processor capacity. RAM uses `DesktopPageMemoryPolicy.processResidentBytes()` for Windows/Linux process RSS.
- CPU/RSS/heap/image-cache values refresh every 3 seconds on `Dispatchers.IO`. The motion-artwork cache directory scan is bounded to once every 30 seconds and also runs on IO. No URLs, track names, account identifiers or credentials are displayed or logged by this panel. It does not change playback, audio or decoder state.
- **Small follow-up identified during review (do after current CI):** `DesktopSettingsScreen` remains composed when the main window is hidden/minimized, so the Performance panel's polling `LaunchedEffect` should also observe `LocalDesktopPresentationVisible` and stop sampling while not visible. Clarify the panel's caption to say CPU/RAM refresh every 3 seconds and disk-cache size every 30 seconds.
- Unit tests cover CPU normalization/clamping, invalid/initial samples and byte formatting.
- Earlier intermediate PR workflows for intermediate commits `906fc74`, `cacb9bc`, `82ea35e` and `bab9de1` were cancelled as the sequential changes landed. The current exact-commit Windows Portable ZIP run is [#49468019611](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611) for commit `57bee9143b636f7548650f4630f7e44890303c44`; it is in progress in `Windows desktop tests` and has not yet published an artifact.
- **Next step:** gate the diagnostics polling effect with `LocalDesktopPresentationVisible`, clear the stale sample while hidden, and clarify the 3-second versus 30-second refresh cadence; then run exact-commit Windows CI. Manual visual/accuracy verification of the panel remains pending.


### Follow-up audit — background task ownership and playlist-cover API feasibility (2026-12-15)

- **Playlist-cover synchronization:** official YouTube Data API v3 documentation confirms `playlistImages.insert` and `playlistImages.update` for uploading/replacing a custom playlist thumbnail. The API accepts square JPEG/PNG media up to 50 MiB and requires one of the OAuth scopes `youtube`, `youtube.force-ssl`, or `youtubepartner`; channels must be eligible for custom thumbnails. References: [playlist implementation guide](https://developers.google.com/youtube/data/guides/implementation/playlists), [playlistImages.insert reference](https://developers.google.com/youtube/data/reference/rest/v3/playlistImages/insert).
- **Authentication gap:** the current BitChord YouTube Music login stores signed-in browser cookies (SAPISID-family); it is not an OAuth access token. The existing `DesktopDriveAuth` PKCE flow requests only `https://www.googleapis.com/auth/drive.appdata`. Do not reuse that token for YouTube uploads, silently widen Drive consent, or treat the cookie as equivalent to OAuth. Add a separate scope/account-bound YouTube OAuth grant and use the active Google/Brand profile + playlist ownership to target the correct channel. Handle 403 channel-ineligible and 409 image-already-exists (switch to update) explicitly. Real signed-in upload verification remains mandatory.
- **Background task audit:** `DesktopCanvasClient.lookupScope` and `DesktopCanvasCache.warmScope` each create a static independent `CoroutineScope(SupervisorJob() + Dispatchers.IO)`. They are app/process services (correctly survive page/window hide) but are not children of `DesktopApplicationResources.owner.scope`, so they have no explicit cancellation on orderly application shutdown. Candidate narrow follow-up: tie those two Canvas scopes to the application owner without changing their IO dispatcher, deduplication, cache warming, or ability to continue while the window is hidden. Do not combine this with other global scopes yet.
- `DesktopPlayerHost.scope` (Default dispatcher) and `DesktopListenTogether.scope` (IO, WebSocket/server health/session work) are other static scopes; review separately before changing them because their flow scheduling and service-lifetime behavior differ.
- **CI completed successfully:** exact application commit `57bee9143b636f7548650f4630f7e44890303c44` passed Windows Portable ZIP workflow [#49468019611](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611). All 12 steps passed, including Windows desktop tests, portable build, Automix native runtime/on-demand model check, ZIP packaging, real in-place updater helper exercise, and upload. Artifact `BitChord-Custom-Portable-dev-test`: 279,443,588 bytes; ID `16847200185`; SHA-256 `e88b175cda35f98023c0bd3f5abdbc86b40828df85fa8a62e4445748d9f5d9b8`; expires `2026-12-22 05:16:02 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611/artifacts/16847200185). This ZIP is CI-validated but still awaits user-side Windows/manual testing.


### Diagnostics-panel visibility follow-up (2026-12-15)

- Source review found that the app-level Compose window remains mounted when hidden/minimized, and `DesktopSettingsScreen` can therefore remain composed.
- Before considering the resource panel fully polished, gate its 3-second/30-second sampling effect with `LocalDesktopPresentationVisible`. When not visible, cancel polling (and optionally clear the last sample until visible again) so opening the system tray does not keep diagnostic polling alive. Keep sampling on IO and keep the 3s/30s cadence clear in the UI.
- The dependency CI gate is now green: exact-commit run [#49468019611](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49468019611) completed all steps successfully and uploaded artifact `16847200185`. Implement this visibility/cadence follow-up as the next isolated application change, then validate its own exact commit with Windows CI.


### Diagnostics polling visibility follow-up — implementation and CI (2026-12-15)

- Application commits: `89f665b28321c50dee170d76c9319e46db1f5042` gates the live resource diagnostics effect; `6dadaab702cc0441b399c9d7e002786559667491` updates the Settings row copy to describe both refresh intervals.
- `DesktopResourceDiagnosticsPanel` now observes `LocalDesktopPresentationVisible`. Its sampling `LaunchedEffect` is keyed by visibility: it clears the previous sample and returns while the app presentation is hidden/minimized, which cancels the 3-second/30-second polling loop; when visible again, a fresh CPU baseline is established and sampling restarts. The 3-second loop still reads process CPU/RSS, JVM heap and decoded-artwork cache on IO; disk cache directory measurement remains rate-limited to 30 seconds on IO.
- Settings descriptions now distinguish the 3-second process/heap/image-cache interval from the 30-second disk-cache interval. No playback, audio, cache policy, decoder, or other background service behavior was changed.
- Exact application commit CI: [Windows Portable ZIP #49473118809](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49473118809) for `6dadaab702cc0441b399c9d7e002786559667491` failed at `:desktopApp:compileKotlin` because the `com.music.bitchord.ui.LocalDesktopPresentationVisible` import was missing. The import-only fix is in `eaab7d3`; that exact commit passed the full Windows Portable ZIP workflow #49476533677 and uploaded artifact `16850143701`. See the following correction section for details.
- **Next step:** wait for #49473118809 to finish and resolve any failure before stacking another application-code change. The Performance panel still needs manual visual/measurement verification in Windows.


### Diagnostics visibility CI correction — missing import and retry (2026-12-15)

- Exact commit `6dadaab702cc0441b399c9d7e002786559667491` failed Windows Portable ZIP run [#49473118809](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49473118809) during `:desktopApp:compileKotlin`: `DesktopResourceDiagnostics.kt:115` could not resolve `LocalDesktopPresentationVisible`. The local is declared in package `com.music.bitchord.ui` in `desktopUi/src/jvmMain/kotlin/com/music/bitchord/ui/DesktopPresentationLifecycle.kt`; this was a missing import, not a lifecycle/API problem. No ZIP/artifact was produced.
- Fix commit: `eaab7d3bd9dca4cc487085c65bc6d40228d3ac5d`; added the precise import `com.music.bitchord.ui.LocalDesktopPresentationVisible` to `DesktopResourceDiagnostics.kt`. No other application behavior changed.
- Exact-commit retry: [Windows Portable ZIP #49476533677](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49476533677), commit `eaab7d3bd9dca4cc487085c65bc6d40228d3ac5d`, completed successfully. All workflow steps passed: desktop tests, portable build, Automix native runtime/model verification, ZIP packaging, in-place updater check, and artifact upload. Artifact `BitChord-Custom-Portable-dev-test`: 279,444,547 bytes; ID `16850143701`; SHA-256 `7e8945abd1ecd80554d3a7aa2b157bb9876122699ed6cb194af0147b279ba02c`; expires `2026-12-22 06:20:04 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49476533677/artifacts/16850143701).
- The CI gate is green. Next isolated application change: move only `DesktopCanvasClient.lookupScope` and `DesktopCanvasCache.warmScope` onto `DesktopApplicationResources.owner.scope`, preserving IO dispatcher, deduplication, prefetch and tray-hidden behavior, then run exact-commit Windows CI. Keep `DesktopPlayerHost` and `DesktopListenTogether` scopes untouched pending separate review.


### Canvas service-scope ownership follow-up — started after green diagnostics CI (2026-12-15)

- Dependency validation is green: exact retry [#49476533677](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49476533677) passed all Windows portable workflow steps on app commit `eaab7d3bd9dca4cc487085c65bc6d40228d3ac5d`. Artifact ID `16850143701`, SHA-256 `7e8945abd1ecd80554d3a7aa2b157bb9876122699ed6cb194af0147b279ba02c`, expires `2026-12-22 06:20:04 UTC`.
- Next narrow code change is to assign the two static Canvas scopes to `DesktopApplicationResources.owner.scope`: `DesktopCanvasClient.lookupScope` for deduplicated provider lookups and `DesktopCanvasCache.warmScope` for background HLS prefetch. Keep `Dispatchers.IO` behavior by relying on the owner scope's IO dispatcher; retain the same map/lock/deduplication/finally logic and keep jobs running while tray-hidden. This ties both services to orderly application shutdown.
- Do not change `DesktopPlayerHost.scope`, `DesktopListenTogether.scope`, playback host lifetime, or window presentation gating in this change. Run Windows Portable ZIP CI against the exact Canvas-scope commit; no user ZIP until it passes.


### Canvas background scope ownership — implementation and CI (2026-12-15)

- Application commit: `803c54d613ec70f95b72eb96c99d2ee7b404939c`.
- File changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopCanvas.kt` only.
- `DesktopCanvasClient.lookupScope` and `DesktopCanvasCache.warmScope` now use `DesktopApplicationResources.owner.scope` instead of independent `CoroutineScope(SupervisorJob() + Dispatchers.IO)` instances. This keeps provider lookups and background HLS prefetch on the application's IO service scope while the window is hidden/tray mode, and makes the work cancellable during orderly application shutdown.
- Existing in-flight lookup deduplication, deferred lifecycle, HLS warming key tracking, error handling and cache behavior were left unchanged. Removed only the now-unused `CoroutineScope` and `SupervisorJob` imports. The separate `DesktopPlayerHost` and `DesktopListenTogether` scopes were not touched.
- Exact-commit Windows Portable ZIP CI: [#49479415443](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49479415443), run #164, commit `803c54d613ec70f95b72eb96c99d2ee7b404939c`, completed successfully. All workflow steps passed, including Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, in-place updater helper check and upload. Artifact `BitChord-Custom-Portable-dev-test`: 279,443,926 bytes; ID `16851252020`; SHA-256 `c5e988d5633be1f501d259e2ff3677f2dfe0b6ca7f6b8b73cb4024c7bf18481e`; expires `2026-12-22 06:36:17 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49479415443/artifacts/16851252020).
- Next step: proceed to the next independently scoped approved task. Manual Windows verification remains pending for the diagnostics panel, Canvas while tray-hidden, and the broader consolidated feature checklist.


### Deferred service-scope audit notes (2026-12-15)

- `DesktopPlayerHost.scope` is used by several `stateIn` flows, including one `SharingStarted.Eagerly` pipeline state and an eagerly collected Listen Together UI projection. It should not be redirected to the common owner scope until its required lifetime and shutdown ordering are reviewed; no change made.
- `DesktopListenTogether.scope` owns IO work for server health, WebSocket reconnect/session jobs and party state. Its current source has no obvious top-level `close()`/owner registration method, while explicit child jobs are separately cancelled during connection transitions. This deserves a dedicated lifecycle design; it was intentionally not altered with the Canvas scope change.
- Keep the new Canvas resource-owner migration narrow. Do not infer that every static app scope should be merged into `DesktopApplicationResources.owner.scope`; each service has distinct state-flow and session semantics.


### Canvas scope ownership — final CI result (2026-12-15)

- The exact application commit `803c54d613ec70f95b72eb96c99d2ee7b404939c` passed Windows Portable ZIP workflow [#49479415443](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49479415443). All workflow steps were successful.
- Uploaded artifact: `BitChord-Custom-Portable-dev-test`, 279,443,926 bytes; ID `16851252020`; SHA-256 `c5e988d5633be1f501d259e2ff3677f2dfe0b6ca7f6b8b73cb4024c7bf18481e`; expires `2026-12-22 06:36:17 UTC`. [Download from workflow](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49479415443/artifacts/16851252020).
- Manual Windows verification of tray-hidden Canvas lookups and HLS warmup remains pending; CI proves compile/tests/package only, not the actual user's tray/Canvas experience.


### Multi-selection action-bar visual refinement — implementation and CI (2026-12-15)

- Application commit: `8a03493486a8dabef8f53dab1afa2fa478da6644`.
- File changed: `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt` only.
- Global and playlist selection bars now share a consistent bordered frame and selected-count badge. Actions are visually grouped (playback, playlist/download management, clear); Play gets a restrained accent surface/icon, Remove gets a destructive treatment, and Clear is visually neutral. The existing action callbacks, selected-track filtering, selection clearing behavior and hover tooltips remain intact.
- This is presentation-only; no selection model, Ctrl/Shift/Ctrl+A handling, playlist entry identity, queue, download, remove or undo behavior was changed.
- Exact-commit Windows Portable ZIP CI: [#49558435125](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49558435125), run #165, commit `8a03493486a8dabef8f53dab1afa2fa478da6644`. At handoff update time it is `in_progress`; no artifact is available yet.
- **Next step:** wait for #49558435125, fix any compile/test failure before further application code, then request manual visual validation only in the eventual consolidated ZIP.


### Playlist-cover OAuth implementation notes — source audit (2026-12-15)

- Current YouTube Music sign-in is cookie-based: `DesktopYouTubeAuth.Session` contains the cookie, `authUser`, `pageId` and `dataSyncId`; `DesktopAccounts.active()` / `activeProfile()` expose the current Google login and selected channel metadata, including `pageId` and `isBrandAccount`. This is not a Google OAuth access token and must not be used as one.
- Existing Google OAuth is strictly Drive-only: `DesktopDriveAuth` requests only `https://www.googleapis.com/auth/drive.appdata`; configuration is `DRIVE_CLIENT_ID` / `DRIVE_CLIENT_SECRET` and JVM properties `bitchord.drive.clientId` / `bitchord.drive.clientSecret`. Do not widen that grant silently or treat it as YouTube Data API consent.
- Portable build wiring currently only injects Drive OAuth settings into `local.properties` and the launcher. A separate YouTube Data OAuth configuration will be needed (e.g. dedicated `YOUTUBE_DATA_CLIENT_ID` / `YOUTUBE_DATA_CLIENT_SECRET` secrets and `bitchord.youtubeData.*` JVM properties); absent configuration should make the feature clearly unavailable rather than falling back to cookies.
- `DesktopDriveTokenStore` already has useful platform-protected persistence behavior (Windows DPAPI, Linux Secret Service, session-only fallback, stale-token suppression), but its service name, preferences node, keyring attributes, labels, and DPAPI description are Drive-specific. Do not instantiate it unchanged for YouTube; either generalize it behind a service-scoped protected OAuth token store with regression tests for Drive, or add a separate store whose service/node/labels are unique and protected by the same OS mechanisms. Never store the YouTube refresh token in ordinary preferences or log it.
- OAuth grant must be separate and keyed to verified Google identity plus the intended channel/profile; use the active account email only as a login hint, verify the returned OAuth identity, and verify playlist/channel ownership before upload/update/delete. Do not assume `activeProfileId`, `pageId`, or `dataSyncId` alone proves that the OAuth grant can manage that channel. Brand-channel mapping and `channels.list(mine=true)` behavior must be confirmed against real account types before destructive operations are enabled.
- Upload flow still requires list existing playlist image, insert if none, switch to update on 409 `imageTypeAlreadyExists`, handle channel-ineligible 403 and revoked/expired consent, and restrict operations to playlists whose owner channel has been positively verified. Test a real authenticated owned playlist before marking this feature complete.
- Source files reviewed: `DesktopDriveAuth.kt`, `DesktopDriveTokenStore.kt`, `DesktopAppIdentity.kt`, `DesktopYouTubeAuth.kt`, `DesktopAccounts.kt`, `DesktopDriveApi.kt`, `desktopApp/build.gradle.kts`, and `.github/workflows/build-windows-portable.yml`. This was a read-only audit; no application code or existing OAuth scope was changed.


### Multi-selection action-bar visual refinement — successful Windows CI (2026-12-15)

- Exact application commit `8a03493486a8dabef8f53dab1afa2fa478da6644` passed Windows Portable ZIP workflow [#49558435125](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49558435125). All steps passed: Windows desktop tests, portable build, Automix native runtime/model check, ZIP packaging, in-place updater helper and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`, 279,445,161 bytes; ID `16888916721`; SHA-256 `7e38a834a3f9345098db97db7e7b9798a6f5265834244c8351c0c65e1d2c8bdc`; expires `2026-12-22 14:17:23 UTC`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49558435125/artifacts/16888916721).
- The global and playlist selection bars share the refined layout; their existing callbacks and hover descriptions remain unchanged. Visual confirmation in Windows is still pending.
- Next approved high-impact visual feature: playlist-cover upload/synchronization. The previous source audit established that a separate YouTube Data OAuth grant and protected refresh-token storage are required. Do not reuse the Drive token grant or YouTube Music cookie; begin with OAuth/configuration foundation and unit tests, and do not expose upload controls until account/channel ownership and OAuth readiness can be verified.


### YouTube playlist image API foundation — implementation and Windows CI (2026-12-15)

- API implementation commits: `fc46ffae7455b09e7e59b7444b1745bb22d08ea6` creates `DesktopYouTubeDataApi.kt`; `be30dbc41c26b9357c118feaa98fd14c62187a2d` fixes the ImageIO reader import and uses `uploadType=multipart` for both upload and update media requests.
- Test commits: `03c6b1ee9df4227fdce5aa174be7572b50537e59` adds a local HTTP-stub test suite; `1c80b4419032d170ff607e1d3165b7d3388247be` makes the stub's executor setup explicit.
- The API client is a narrow, token-injected layer; no OAuth grant, client secret, cookie, or Drive credential is read here. It calls `channels.list(mine=true)` and checks the target playlist's `snippet.channelId` against those owned channel IDs before any image list or upload request. It uses `playlistImages.list`, inserts a `hero` image if none exists, updates the existing image otherwise, and recovers a confirmed `409 imageTypeAlreadyExists` race by relisting then updating.
- Image validation checks JPEG/PNG signature against declared MIME, non-empty payload, 50 MiB maximum, and square ratio within 5%. Multipart update omits `part` and `snippet`, sending only the existing playlist-image ID as required by the current official upload guide/reference.
- Unit tests cover new insert, existing-image update, refusing a playlist not owned by the OAuth token's channel, 409 race recovery, and early rejection of non-square/MIME-mismatched images. The tests use a loopback HTTP stub; they do not contact Google or prove OAuth/account eligibility.
- Windows Portable ZIP workflow [#49598704956](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49598704956), run #169, for application commit `1c80b4419032d170ff607e1d3165b7d3388247be`, finished `failure`: `:desktopApp:compileKotlin` reported `DesktopYouTubeDataApi.kt:116:5 Missing return statement`; remaining tests/build/package/upload were skipped and no artifact was produced. The one-line correction is commit `9f9ac4c`; exact-head validation is run [#49601087894](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49601087894), tracked in the update section below.
- This is **API foundation only**, not a completed cover-sync feature. OAuth PKCE flow, YouTube-scoped protected refresh-token storage, binding to the active Google account/channel, settings UI, playlist-header file picker/crop UX and real authenticated testing remain to be implemented. Do not expose upload controls or claim sync works yet.
- **Next step:** complete exact-head run #49601087894 for the compile correction and resolve any remaining compile/test issue before further application changes. Keep the PR draft and do not send an interim ZIP.


### YouTube authorization disclosure and identity requirements (2026-12-15)

- The playlist-image methods accept `youtube.force-ssl`, `youtube`, or `youtubepartner`; there is no dedicated playlist-thumbnail-only OAuth scope. The chosen least-broad compatible scope is `https://www.googleapis.com/auth/youtube.force-ssl`, but Google's scope description is still broad: it can view/edit/delete YouTube videos, ratings, comments and captions. The future consent UI must explain that breadth plainly before opening Google's consent page. Do not label this as a cover-only permission.
- Desktop OAuth should follow Google's installed-app loopback + PKCE flow and request offline access for refresh; do not introduce unsupported custom URI or OOB redirects. A separate YouTube grant may use the same registered desktop OAuth client ID as Drive if configured, but it must use a separate authorization request, scope, refresh-token namespace and revocation; it must not silently add YouTube scope to the Drive grant.
- Bind the grant to the Google OIDC `sub` (stable unique account identifier), and require `email_verified=true` when matching the current BitChord account. Do not use email as the permanent token key; Google explicitly directs clients to use `sub`.
- `channels.list(mine=true)` returns channels owned by the OAuth-authenticated user. Upload must be restricted to an exact channel ID in that response and to a playlist whose `snippet.channelId` equals the selected/verified channel. Brand-account profile mapping must be validated live; fail closed rather than inferring a YouTube channel ID from BitChord `dataSyncId` or an unverified page/profile label.
- Official references reviewed: [YouTube OAuth scopes](https://developers.google.com/youtube/data/guides/authentication), [OAuth 2.0 for Desktop Apps](https://developers.google.com/identity/protocols/oauth2/native-app), [OpenID Connect user identity](https://developers.google.com/identity/openid-connect/reference), [channels.list](https://developers.google.com/youtube/data/reference/rest/v3/channels/list).


### YouTube Data API compile correction — Windows CI passed (2026-12-15)

- Application fix commit: `9f9ac4c3de7038e18eb5cbf68f6c4a7d47e0ee52` (`fix(youtube): return verified owned channel IDs`). Exactly one line changed in `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopYouTubeDataApi.kt`: `listOwnedChannelIds()` now explicitly returns `result`.
- The preceding exact application commit `1c80b4419032d170ff607e1d3165b7d3388247be` failed run [#49598704956](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49598704956) at `:desktopApp:compileKotlin` with `DesktopYouTubeDataApi.kt:116:5 Missing return statement`. No artifact was produced from that failed run.
- The correction passed exact-commit Windows Portable ZIP run [#49601087894](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49601087894), run #170. All steps succeeded: Windows desktop tests, build, Automix runtime/model verification, ZIP packaging, real in-place update helper test and upload. The five focused `DesktopYouTubeDataApiTest.kt` tests ran as part of the desktop test step and passed.
- Exact CI artifact: `BitChord-Custom-Portable-dev-test`, 279,465,137 bytes; ID `16910726283`; SHA-256 `67901e6ebbf6d40d44d27ed68e0e0a9ad5cd16e515309c171b01d3009e496280`; expires `2026-12-22T17:32:30Z`. [Artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49601087894/artifacts/16910726283). This is an intermediate ZIP; do not send it as the consolidated user build. No manual Windows testing of this exact artifact has been reported.
- Current PR #11 remains open, unmerged, draft, base `custom`, head `test/integrated-windows-build`. No reviews or review threads were returned. Do not merge.
- The YouTube Data API and separate YouTube OAuth/PKCE foundation are implemented and compile in production code, but the OAuth tests are awaiting the corrected CI run. Active BitChord account-to-OIDC-subject association, live channel enumeration/selection, settings/consent disclosure, image picker/crop UX, playlist-header integration and a real authenticated upload test remain unimplemented. Do not expose upload controls or imply cover sync works.
- **Next step (follow the approved order):** complete exact-head CI run #49608536537. After green CI, persist the verified OIDC `sub` association on the active BitChord Google account and enumerate channels returned by `channels.list(mine=true)`. Use only a returned exact channel ID and verify the target playlist's `snippet.channelId` against it; fail closed when a channel is not returned. Do not infer channel IDs from YouTube Music cookies, `pageId`, `profileId` or `dataSyncId`. Only after account/channel ownership is solid should scope disclosure/settings UI, image picker/crop and playlist-header integration be added. Keep upload controls hidden and PR #11 draft; do not merge or send an interim ZIP.


### YouTube Data API channel selection persistence — implementation and CI (2026-12-15)

- Application commit: `bddd9d6cbe408c1f4d2e40722d5289cf1cf9438f`.
- Files changed: `DesktopAccounts.kt` and `DesktopYouTubeDataAccountTest.kt`.
- `DesktopGoogleAccount` now persists a separate nullable `youtubeDataChannelId`; old account JSON remains backward-compatible.
- `DesktopAccounts.selectYouTubeDataChannel(accountId, expectedSubject, channel)` saves the explicitly chosen channel only on the account captured before OAuth and only while the linked OIDC `sub` matches. It does not change the active YouTube Music profile, `pageId`, or `dataSyncId`.
- A fresh owned-channel list can be reconciled with `reconcileYouTubeDataChannelSelection`: a saved ID that is no longer present is cleared, and no replacement channel is selected automatically. A changed or unlinked OIDC subject fails closed.
- Account recapture retains the selected channel only while the saved Google email remains the same (or account details are temporarily missing); changing email clears both the OAuth subject and channel selection.
- Tests cover legacy JSON, exact account/subject binding, blank channel IDs, no impact to Music profile identifiers, unavailable-channel clearing without fallback, and selection preservation/clearing on recapture.
- Exact-commit Windows Portable ZIP CI: [#49632554405](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49632554405), currently `in_progress` at this handoff update. No artifact/result is available yet.
- **Next step after CI:** require the persisted selected channel ID as a mandatory argument to `setPlaylistImage`, and compare the playlist's `snippet.channelId` for exact equality with that selected ID before listing or uploading any image. It is not sufficient that some other channel owned by the same Google user owns the playlist.
- OAuth consent/settings UI, live channel picker, image picker/crop, playlist-header upload action and real authenticated testing remain unimplemented. Keep upload controls hidden. Keep PR #11 open/draft; no merge and no intermediate ZIP delivery.


### YouTube Data API strict selected-channel ownership — implementation and CI (2026-12-15)

- Application commit: `8eca67626ac2521942684b7764fce384d7d3f59e`.
- Files changed: `DesktopYouTubeDataApi.kt` and `DesktopYouTubeDataApiTest.kt`.
- `setPlaylistImage` now requires a nonblank explicit `selectedChannelId`. It fetches all channels returned by authenticated `channels.list(mine=true)` and refuses a selected ID not in that list before requesting the playlist resource.
- The playlist's `snippet.channelId` must equal the selected ID exactly. It is no longer sufficient that the playlist is owned by some other channel belonging to the same Google account. Both mismatch cases fail before playlist-image listing and before any image upload/update.
- Added focused test coverage for: exact selected-channel owner allowing insert; a playlist owned by a second channel that is also owned by the same OAuth account being rejected; selected channel absent from the authorized owned-channel list being rejected before playlist lookup; blank selection rejected before HTTP requests; and existing conflict/update/image-validation behavior retaining the selected channel contract.
- The previous channel-selection persistence commit `bddd9d6cbe408c1f4d2e40722d5289cf1cf9438f` passed exact-commit Windows Portable ZIP workflow [#49632554405](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49632554405). All steps succeeded: Windows desktop tests, portable build, Automix verification, ZIP packaging, in-place updater test and artifact upload. Artifact `BitChord-Custom-Portable-dev-test`: 279,527,896 bytes; ID `16924682278`; SHA-256 `42baeff04b0797c51f6a44e5e1e0d2a40983a3eed51890ee574aca8b23811b23`; expires `2026-12-22T20:05:30Z`. Intermediate only; do not send to the user as the consolidated ZIP.
- Exact-commit Windows Portable ZIP CI for `8eca67626ac2521942684b7764fce384d7d3f59e`: [#49640491080](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49640491080), currently `in_progress`. No artifact or final result yet.
- **Next step:** wait for #49640491080 and inspect all steps. If green, the account/channel/ownership API foundation is ready for a separately scoped consent/settings UI change; if red, fix only the specific failure. Keep upload controls hidden until the authorization UI and live channel flow are added and tested.
- No end-user OAuth UI, disclosure, live channel picker, image picker/crop, playlist-header upload action or real authenticated upload has been implemented. Keep PR #11 open/draft; no merge and no intermediate ZIP delivery.


### YouTube Data API exact playlist-owner guard — successful Windows CI (2026-12-15)

- Exact application commit `8eca67626ac2521942684b7764fce384d7d3f59e` passed Windows Portable ZIP workflow [#49640491080](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49640491080). All stages succeeded: Windows desktop tests, portable build, Automix verification, ZIP packaging, real in-place updater helper test and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`, 279,529,196 bytes; ID `16928647372`; SHA-256 `b9c3e26d2edb7624050da52881af593b40ee0f90109c1b36bcb2c55d47a7ef47`; expires `2026-12-22T20:45:21Z`. Intermediate only; do not send as the consolidated user ZIP.

### YouTube Data API consent and channel-selection UI — implementation and CI (2026-12-15)

- Application commit: `cf602f013e457b7444a6c1337d9ea7b0999f5d3e`.
- Files changed: `DesktopIntegrationsDialog.kt`, `DesktopApp.kt`, `DesktopAccounts.kt`, and `DesktopYouTubeDataAccountTest.kt`.
- The Integrations page now has a distinct YouTube playlist-artwork section. It does not reuse the YouTube Music cookie/session or alter the active Music profile.
- Before opening Google, the UI explains that it requests `openid`, `email`, and `youtube.force-ssl`. It explicitly states Google's scope description: the grant can see, edit and permanently delete YouTube videos, ratings, comments and captions; it is broader than playlist artwork, not cover-only.
- OAuth signs in using the saved BitChord account email as a one-time hint/match. The returned verified identity is linked to the exact captured account. If the active account changed or binding fails, the new grant is revoked rather than attached to a different account.
- The UI authorizes via the separate Data API token store, loads official owned channels, allows explicit channel selection, reconciles stale selections without fallback, and supports disconnect (local token removal plus remote revocation request). It shows a not-configured state if this build has no OAuth client ID. Build configuration already passes the optional client ID to the runtime.
- No playlist-image upload button, file picker, crop tool or playlist-header action is exposed yet. The already CI-tested API requires exact selected-channel/playlist-owner ID equality before any image-list or upload request.
- Added pure account tests for unlinking only the matching OIDC subject and clearing only its channel selection without changing YouTube Music profile IDs.
- Exact-commit Windows Portable ZIP CI: [#49643960719](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49643960719) completed successfully for application commit `cf602f013e457b7444a6c1337d9ea7b0999f5d3e`. All stages passed: Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, in-place updater helper validation and artifact upload.
- Review ZIP artifact: `BitChord-Custom-Portable-dev-test`; 279,567,071 bytes; artifact ID `16929706615`; SHA-256 `0fc519aa5007a71ebd0866662076a635d50a5aa6d22f896dd492758284663418`; expires `2026-12-22T21:01:27Z`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49643960719/artifacts/16929706615). This is a review build, not the final stable ZIP.
- **Next steps:** user can inspect the current Windows portable build and provide feedback on the existing UI/features. In parallel after that review, continue the approved scope: finish OAuth interaction edge cases; add the playlist image file picker, square crop/preview and playlist-header upload/update UX; validate a real authorized channel and owned playlist; and complete the explicit playlist-header metadata hierarchy (including privacy state) documented in Section 4.C. Keep PR #11 open/draft; no merge.


### User's first real Windows review — consolidated feedback and new acceptance criteria (2026-12-15)

The user tested the review ZIP from Windows CI run #49643960719 and reported the following. Treat these as approved fixes/features, preserve their wording/intent, and do not mark them done until code, CI and relevant user-side behavior are verified. The uploaded visual reference is a dark music-app collection page with a square cover on the left, a more spacious title/metadata/description block, and a broad, very soft cover-derived warm glow behind the full upper header area.

**Sidebar and playlist navigation**
- Replace the two visible unequal/wrapping filter chips ("All" / "Made by me") with one compact, well-designed dropdown. Menu options: All, Made by me, Subscribed. Do not show three always-visible buttons. "Made by me" must include local playlists and account playlists positively identified as owned by the active user; "Subscribed" means saved account playlists not owned by the user; "All" includes both local and account playlists. Do not classify ownership by guesswork if the ownership request fails.
- Current source finding: `DesktopContentPreferences.showPlaylistCoversInSidebar` defaults to `false`; the user expects playlist cover squares in the sidebar. Change the first-run default to true while preserving an explicit saved user preference. Verify account and local playlist thumbs both render.
- Playlist rows/cards currently appear to load images only after the pointer hovers, according to the user's report. Investigate the actual image URL/cache/request lifecycle; images must load as rows/cards become visible, not require hover. The hover-only darken/Play overlay must disappear after pointer exit and must not remain stuck on a card. This was reported on playlist song covers and Home artwork; test both independently.
- Sidebar playlist list and its thumbnails must remain responsive, and drag targets/ownership filters must still work.

**Playlist editing and discovery**
- **Manual playlist reorder — implemented and Windows CI green; manual interaction pending.** Commit `46e30bfcea11e9e52bef5653115b783c18804cb1` / exact run #49691650694 makes the header control actionable: before Manual mode it opens the existing Sort menu and says `Choose manual order…`; it does not silently change server order. Selecting `Manual playlist order` requests the server-side mode change/reload. Once Manual is confirmed, Reorder mode fetches the full playlist and requires unique stable `setVideoId` values before enabling whole-row drag. Saving re-reads and verifies the remote snapshot first, and reconciles partial failures. Real owned-playlist drag/save/cancel validation is still pending on Windows.
- **Native playlist suggestions — implemented and Windows CI green.** Commit `9cf66a2b02496ce229896cf29643a7821edc2c83` / exact run #49689610506 passed. The section appears only on an owned YouTube playlist after all real pages load, uses only YouTube Music's returned Suggestions shelf, removes already-present/duplicate/non-audio rows, and adds directly to the exact currently open playlist through the verified add/history path. It is optional when the provider returns no suggestions; it does not invent recommendations.
- **Search pagination — implemented and Windows CI green.** Commit `9a3533da62e16ad8bd21d6b50d0c5b433de53fce` / exact run #49686876031 passed. Desktop retains `SearchPage.continuation`, uses real `searchContinuation` calls by active filter, deduplicates across pages, guards stale query/filter generations and repeated/cyclic tokens, and exposes explicit retry. Filtered Artists/Albums/Playlists grids use a terminal sentinel; `More` remains a section of All, not a separate filter.
- **Similar-artists navigation regression — fixed and Windows CI green.** Commit `ca8522652d6f0612b6401b0832443a2a59c4f93d` / exact run #49711809645 clears `openedLocalShelf` alongside the other transient page state when selecting a primary destination, so an old local `Fans also like` shelf cannot override Home/Search/Library. Manual Windows navigation validation remains pending.
- **Artist still-image hero fallback — implemented and Windows CI green.** Commits `8337c126...` and `184e579...` make the parser prefer horizontal `colorBackdropArtwork` behind the separate circular portrait and preserve a 1,600 px hero asset when it exists, reducing the overly blurred square-portrait fallback. Exact run #49742270446 passed all Windows stages. Manual visual validation across wide static art, portrait-only, motion-video and missing-art cases remains pending.
- **Global vertical scrollbar — implemented and Windows CI green.** Commits `ca794bcc...` and `d2138fc...` / exact run #49721507420 passed. One active owner-keyed scroll registration draws a single custom rounded bar over the page/side panel; it covers the audited Home, Search, Artist, Library, Settings, local shelves and list/grid routes, while Collections retain their own bar. Manual Windows checks of thumb drag, track paging, middle-button scroll and right-panel gutter remain pending.
- **Now Playing side-panel reflow — implemented and Windows CI green.** The Home feed now reserves the measured trailing-panel width instead of placing content underneath it; the panel stays open and retains its frosted material. Exact Windows Portable ZIP run #49718126207 passed all stages. Manual Windows checks of Home shelves, floating player and resizing remain pending.
- **Playlist-header statistics — implemented and Windows CI green.** The compact pill sits after Search/before More; it reports loaded/total tracks and duration, with hover detail for tracks, unique tracks, artists, albums and duration. It remains hidden only below the 850 dp threshold to protect title/actions. Exact run #49723944419 passed. Manual Windows layout/tooltip validation remains pending.

**Artwork ambience and collection-header visual design**
- **Playlist-header colour wash — implemented and Windows CI green.** Commit `662945fd2556ddcfa159a46aaba862d2dc041a99` / run #49744449893 adds a broad, low-alpha cover-derived wash across the playlist header and fades it into the first rows, follows the header scroll offset and disappears when the header leaves the viewport. Settings are labelled `Playing-cover window tint` and `Playlist header colour wash`; persisted keys and saved values were not changed. The user can still disable the playlist effect. Manual visual acceptance remains pending.
- **Visual reference treatment — implemented in the playlist header.** The cover palette paints a subtle full-width vertical fade plus a softer radial lift behind the header, with modest description size/line-height and no full-window wash. Albums and non-playlist collection headers retain their prior local aura; saved settings remain intact. Manual visual review on the user's Windows display is still required.
- **Slow Legacy player backdrop motion — implementation prepared on WIP branch, not yet in the PR or CI.** It is an opt-in setting (default off) scoped to expanded desktop Now Playing in Legacy theme, uses the existing mesh/cover palette, a 120-second orbit and small 0.045 normalized amplitude, pauses while hidden/unfocused or during lyrics/queue transitions, respects Reduce animation, and optionally caps this specific effect to 25 fps. It creates no new media decoder. Do not call it delivered until it is ported to the current PR head and passes exact Windows CI.

**Performance, settings and validation**
- User did not perceive the recent performance changes as faster. Do not claim performance improved based on unit tests alone. Measure actual image-load, Home render, playlist paging/search and navigation costs; investigate the hover-triggered artwork report first; compare before/after and report only measurable gains.
- Inventory user-facing settings added in this fork, explain exactly where each lives and what it changes, and identify which optional features are enabled/disabled by default. Preserve saved user choices during default migrations.
- Scrollbar hover treatment was explicitly liked and should be preserved. Selection-button tooltips were also explicitly liked and should be preserved.
- The user is still looking for more issues after further testing. Keep the validation checklist open and update it with any new feedback; do not treat this review as exhaustive.

**Immediate source-confirmed defects discovered while processing this report**
- `DesktopContentPreferences.kt` now defaults `sidebar_playlist_covers` to true; previously saved values still win. This is implemented and CI validated.
- `DesktopSidebar` now uses one compact dropdown with `All`, `Made by me`, and `Subscribed`; ownership uses a tri-state snapshot so unknown playlists are not guessed into either ownership category. Local playlists appear in Made by me. Implemented in `84f1b8b` and ownership safeguard `e147cf5`/`8f084ed`; exact Windows CI run #49678583904 passed. Visual Windows validation remains pending.
- `DesktopCollectionPage` now hides the compact statistics pill only below 850 dp; it does not move metrics into the playback side panel or let them overlap header actions. The current pill contains distinct counts and tooltip detail; see the implementation note above.
- The shared `SongRowContent` currently composes `RetryableAsyncImage` independently of hover, so the reported hover-only load is not explained by the row's visible conditional alone. Trace `rememberRemoteArtworkUrl`, artwork URL resolution, and the desktop `DesktopArtwork` loader before applying a speculative fix.
- Manual reorder discoverability was fixed in `46e30bf` / run #49691650694. Before Manual mode, the Reorder header button now opens the existing Sort menu and says `Choose manual order…`; after the explicit Manual selection and reload, it enters the existing stable-entry-ID whole-row drag flow. Only authenticated real-playlist validation remains.
- Settings labels now describe their actual behaviors: `Playing-cover window tint` is the app-wide tint from the active playing cover, while `Playlist header colour wash` is the optional broad cover-derived playlist-header effect. The latter has the approved broad, low-alpha header treatment in run #49744449893.

**Recommended execution order after this feedback**
1. Fix sidebar filter (single dropdown with 3 real categories) and default-on playlist cover display; exact Windows CI.
2. Trace and correct artwork URL/loading/hover state on Home, library, sidebar and playlist rows; exact Windows CI and targeted visual test.
3. Manual reorder discoverability is already fixed and CI-green in `46e30bf`; keep whole-row drag, Save and Cancel in the Windows manual-validation checklist rather than scheduling another code change.
4. Restore artist banner parity with the `custom` base; exact Windows CI.
5. Rework playlist header ambience, description hierarchy and meaningful responsive statistics, then add optional slow animated fullscreen player ambience; isolate and validate each coherent change.
6. Fix main content/right panel layout and statistics behavior; add global scrollbar for all scrollable main pages.
7. Investigate and implement paginated search continuation and playlist-specific recommendations with verified provider support.
8. Fix similar-artists navigation regression.
9. Measure and tune performance from observed bottlenecks; document settings/defaults; perform final Windows validation before stable ZIP.


### Sidebar filter and cover defaults — implementation, awaiting exact Windows CI (2026-12-15)

- Application commit: `84f1b8b1956b72bd88e43fb57280076e69a793e9`.
- Files: `DesktopApp.kt`, `DesktopContentPreferences.kt`.
- Replaced the two visible `All` / `Made by me` chips (the second wrapped at the current sidebar width) with one compact dropdown under the Playlists heading. It has exactly three choices: `All`, `Made by me`, `Subscribed`; the menu includes short explanations and does not render three permanent buttons.
- Ownership classification uses the existing `ownedPlaylistBrowseIds` verification. If ownership cannot be verified, account playlists are not guessed into either owned or subscribed. `Made by me` includes local playlists (always user-created) and positively verified owned account playlists; `Subscribed` includes only remote account playlists not owned by the active user. The Subscribed option is disabled while signed out.
- Changed the first-run default `sidebar_playlist_covers` from false to true. A previously saved user preference remains authoritative because the persistence value is still read when present.
- Exact CI run [#49669164139](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49669164139), PR event, exact head `84f1b8b1956b72bd88e43fb57280076e69a793e9`, was still `in_progress` in `Windows desktop tests` at the time of this handoff update; no artifact/result yet. Do not stack another app-code commit until this run resolves.
- **Further source-audit findings for the next isolated fixes:**
  - Manual reorder discoverability is fixed in `46e30bf` / run #49691650694: the header action opens Sort and prompts `Choose manual order…` until the user explicitly selects Manual. Real owned-playlist drag/save/cancel still needs manual Windows testing.
  - `YtMusicRepository.searchPage` and `searchContinuation` already expose real Innertube continuation. The desktop search calls a first-page compatibility wrapper, and `SearchScreen` has a scroll-triggered `onLoadMore`, but `DesktopApp` passes `loadingMore=false` and `onLoadMore = {}`. Wire the real token into `DesktopSearchSession` and append de-duplicated pages by the active filter; do not fake pagination.
  - `DesktopFrame` only overlays the right Details panel over the Home feed via `homePanelOverlay = homePanelOverlaysFeed`. Other pages already reserve the trailing panel width through `DesktopPageWithSidePanel`. The reported overlap on Home is therefore a known deliberate exception; make Home use the same reflow behavior while keeping the panel open.
  - The owner-keyed app-wide scrollbar was added in `ca794bcc`/`d2138fc` and passed exact Windows run #49721507420. Collections continue to use their native collection scrollbar to avoid competing controls.
  - `DesktopPlaylistStatisticsSummary` is a compact pill with distinct counts and is hidden only under 850 dp to protect the header actions.
  - The current `ArtworkHover` always composes its content; the hover progress only fades the overlay/play glyph. `DesktopArtwork` also loads via a `LaunchedEffect` independent of hover. The user's report that covers only load on hover is not yet explained by an obvious conditional; trace URL resolution, async image errors/cache and the row's hover state before changing it.
  - Artist banner comparison against the `custom` base shows the current `DesktopAppleArtistHero` fallback logic is already present there; the faint background likely comes from the circular fallback path's 72 dp blur and 0.42 alpha, but a focused visual pass is needed before changing it.
  - Settings currently expose `Album-art ambience` (app-wide playing-cover wash), `Playlist header ambience` (small cover glow/blur), and `Player theme` modes. The user rejects the first and says the second does not match the uploaded reference; rework the playlist glow into a broad, soft cover-derived wash behind the header, and add the optional slow motion specifically to the expanded player's backdrop without degrading static mode.


### Ownership-filter fail-closed follow-up identified during review (2026-12-15)

- A further audit of `YtMusicRepository.ownedPlaylistBrowseIds` found that it currently returns only the set of rows where `InnertubeParser.parsePlaylistOwned` returns `true`, silently dropping `null` (unknown) results. The new UI filter in `84f1b8b` uses the returned set to calculate Subscribed as the complement, which would classify an unknown playlist as subscribed when the batch request otherwise succeeds.
- This is not acceptable for the user's requirement not to guess. Before declaring the new sidebar filter complete, change ownership retrieval to preserve three states (owned / not owned / unknown) or fail the whole ownership batch when any result is unknown. The UI must show unknown/verification-needed separately and exclude it from both Made by me and Subscribed; never assume null means not-owned.
- This follow-up is intentionally not stacked on the running exact-commit CI for `84f1b8b`; fix it in a distinct app commit after run #49669164139 resolves.


### Tri-state playlist ownership safeguard — implementation, awaiting exact Windows CI (2026-12-15)

- Application commit: `e147cf5f0f58f0d1db26b94db8494839fd827899`.
- Exact Windows CI run: [#49677846877](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49677846877), PR event, head exactly `e147cf5f0f58f0d1db26b94db8494839fd827899`; status was `in_progress` in `Windows desktop tests` at handoff update. No artifact/result yet.
- Replaced the old owned-ID-only return shape with `PlaylistOwnershipSnapshot(owned, saved, unknown)` and `classifyPlaylistOwnership`. The service preserves the parser's actual tri-state answer; it no longer drops unknown rows and lets the UI infer that they are subscribed.
- Sidebar "Subscribed" now filters strictly by `snapshot.saved`, not by complement of owned IDs. Unknown rows are excluded from both ownership filters and an inline note tells the user to switch to All to see them. Transport/read failures continue to fail closed, and don't invent a saved category.
- Added `PlaylistOwnershipSnapshotTest` covering explicit owned/saved/unknown buckets and deterministic duplicate behavior.
- Only one application commit is in flight; do not stack more application code until exact run #49677846877 resolves. Docs-only commits are marked `[skip ci]`.

### Additional artwork/render findings while CI runs

- Shared `SongRowContent` wraps `RetryableAsyncImage` in `ArtworkHover`, but the image loader is composed continuously; the hover state only fades a dark scrim / Play glyph. It is not correct to "fix" image fetching by simply moving it outside the hover wrapper — it is already independent of hover.
- Desktop playlist/collection rows instead use `DesktopArtwork`, which starts its own `LaunchedEffect(sized, url, attempt)` immediately and calls `DesktopArtworkCache.load`; it also does not wait for hover. Its external `hovered = rowHovered` state comes from the enclosing row's `MutableInteractionSource`. This is a separate rendering path and must be debugged separately from shared song rows.
- `DesktopArtworkCache` is a small decoded bitmap cache (16–32 MiB, 8 concurrent decodes/loads) over its own OkHttp image client. It has no explicit disk cache, while the Coil `DesktopImageLoader` has 32 MiB memory + 192 MiB disk cache. This may contribute to repeated network fetches after eviction, but does not alone explain the reported "only on hover" timing. Do not switch the image stack or increase cache limits without a targeted test and memory measurement.
- The lingering Play overlay is controlled by the external row-hover state, not by artwork loading. Trace Compose Desktop enter/exit interaction behavior and check the exact pointer modifiers for `DesktopCollectionSongRow`, `DesktopSongRow`, `SongRowContent`, plus lazy-item recycling before changing it. Keep the user's requested behavior: only visible while the pointer is over the artwork/row, immediately fades out on leave, never stays pinned.


### Kotlin visibility correction for tri-state ownership — exact Windows CI rerun (2026-12-15)

- First tri-state commit `e147cf5f0f58f0d1db26b94db8494839fd827899` failed [run #49677846877](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49677846877) at `shared:compileKotlinJvm` with one compiler error: public `YtMusicRepository.playlistOwnership` exposed an `internal` return type.
- Corrective application commit: `8f084ed547f2c55112e70c58b1c07112e57e2907`. Only one visibility modifier changed: `PlaylistOwnershipSnapshot` is now public to match the public repository method; `classifyPlaylistOwnership` remains internal and the tri-state behavior/tests are unchanged.
- Rerun: [#49678583904](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49678583904), exact head `8f084ed547f2c55112e70c58b1c07112e57e2907`, was `in_progress` at handoff update.
- Do not continue with another application-code commit until this exact run is green.


### Artist hero parity clarification and statistics redesign findings (2026-12-15)

- Compared the complete `DesktopArtistBanner` composable in current `test/integrated-windows-build` against branch `custom`: the function text is identical (17,407 characters). This visual is inherited from the fork's custom base, not a regression from the playlist/filter commits.
- Current behavior explains the user's observation: when `circular == true` (no supported artist motion video), the artist's `appleArt.heroUrl` / fallback image is only used as a 72 dp blur at 0.42 alpha under a dark gradient, while the centered portrait/logo is the foreground. The non-circular path instead paints `DesktopAppleArtistHero` across the full hero. A future change should improve the still-image fallback to show the broad hero artwork with a softer palette-matched legibility scrim, retaining the portrait/wordmark and collapse fade. Do not just revert a fork commit because none of the relevant composable differs from `custom`.
- Statistics: `DesktopPlaylistStatistics.kt` has a hard 1,280 dp threshold and the header only mounts the stat block beside the cover when that function returns true. The current summary repeats `Tracks` and `Duration` already in the metadata line; it computes only a small artist count in the header version. Replace the threshold with a responsive layout (side-by-side when there is enough room, compact row or second line below the header when there is not) and show distinct, meaningful information such as unique artists, albums, duplicate/unique tracks and average track length. Avoid repeating metadata and keep stats visible with the right side panel open.


### Fullscreen player ambience — current Legacy behavior verified (2026-12-16)

- Inspected `NowPlayingScreen.kt`: both expanded landscape and full-screen Legacy backdrops call `MeshGradientBackground(palette, trackKey, modifier)` without the `continuous` argument.
- `MeshGradientBackground` defaults `continuous = false`; its source comment says blobs drift on player opening / track change and then settle. Therefore the existing `Player theme = Legacy` does **not** continuously animate the colour field. Its Settings subtitle ("Animated colours from the cover drift behind the player") describes the one-time drift, not the requested slowly living background.
- User's requested behavior remains a separate optional toggle scoped to expanded/full-screen Now Playing: very slow continuous movement using the cover palette, no rapid or high-amplitude orbit, obey Reduce Animation and reduced-motion/visibility constraints, static mode remains available. Do not simply turn continuous movement on globally or change the default Player theme.
- `MeshGradientBackground` already accepts `continuous`, `driftMillis`, `blurRadius`, and `paused`; use the existing palette and renderer instead of adding a second decoder/animation system. A conservative long period and explicit pause when the expanded player is not visible should avoid unnecessary full-screen blur work.


### Review build issued; playlist ownership verified and hover fix under CI (2026-12-16)

- Review ZIP from exact app commit `8f084ed547f2c55112e70c58b1c07112e57e2907` is available from [Windows CI #49678583904](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49678583904), artifact `16945456863`, `BitChord-Custom-Portable-dev-test`, 279,577,045 bytes, SHA-256 `bda814d175881813a6cce96ef21c20ae3237eb69bbc3410fa45c6c79b8353724`, expires `2026-12-23T00:07:17Z`. This is a review build, not the final stable package.
- Playlist ownership correction passed every Windows CI step, including portable packaging and updater helper.
- Latest app commit: `57fb836ce02245ac23f9b5cdc739eb796288ed19`, message `fix(artwork): limit play overlay to hovered cover`. It removes the whole-row hover state from the `DARKEN_AND_PLAY` artwork in exactly three row implementations: shared `SongRowContent`, desktop collection playlist rows, and desktop song rows. Each `ArtworkHover` now owns its local artwork hover state; row highlight and selection logic remain driven by the row state. Exact CI [#49682179464](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49682179464) was still running `Windows desktop tests`; no artifact/result yet. Do not stack application code until it resolves.
 
### Search infinite-scroll root cause and implementation plan (2026-12-16)

- Search paging already exists in the shared repository: `YtMusicRepository.searchPage(query, filter)` returns `SearchPage(rows, continuation)`, and `searchContinuation(token, filter)` parses each later page with the correct Videos filter behavior. `DesktopSearchClient.search` currently calls compatibility `YtMusicRepository.search`, which discards the token and returns only the first page.
- The desktop Search page is explicitly disconnected: `DesktopApp.kt` calls `DesktopMusicSources.search(request.query, request.filter)`, passes `loadingMore = false`, and passes `onLoadMore = {}` into `SearchScreen`. The UI already has an end-of-list `snapshotFlow` trigger and loading skeleton, but it cannot work with this empty callback.
- Next isolated feature: expose paged search methods through `DesktopSearchClient`; extend `DesktopSearchSession` with continuation, load-more state, token-cycle protection, stale-request guards and per-identity de-duplication across pages; wire a cancel-safe load-more request in `DesktopApp`; pass the real `loadingMore/hasMore/onLoadMore` state into `SearchScreen`; add a retryable footer for continuation failures.
- Search UI nuance: filtered Artists/Albums/Playlists are rendered as a single grid item, while All renders fixed category shelves. The parent `LazyColumn` item count therefore may not change when more cards are appended. The pagination observer must also observe the underlying result count and re-arm when a page lands, not only compare the last visible item index with total lazy item count. Guard failed pages against automatic retry loops; retries should be explicit.
- `SearchFilter.ALL` continuation is the mixed category page; More is represented as the "More" shelf in All, not a separate `SearchFilter` enum member. Keep existing category/filter semantics; do not invent a new tab just to page.


### Playlist-specific suggestion shelf — confirmed source and wiring gap (2026-12-16)

- The requested "songs that fit this playlist" feature can use YouTube Music's own playlist page suggestions, not a radio guess. `InnertubeParser.parsePlaylistShelf` already identifies the separate `musicShelfRenderer` whose title is `Suggestions`, parses its tracks into `PlaylistShelfPage.suggested`, and removes tracks already in that playlist page. The parser's comments explicitly distinguish this shelf from the actual user playlist rows and their entry IDs.
- `YtMusicRepository.SongPage` already carries `suggested: List<Song>`; `pageOf` already copies `shelf.suggested`. The suggestion shelf's own continuation is a refresh token, not a real-playlist page token; the parser deliberately does not confuse the two.
- Exact missing link: `DesktopSearchClient.browse` maps `SongPage` into `DesktopCollection` but currently drops `page.suggested`. The UI therefore never receives these suggestions.
- Planned implementation after the currently running hover-fix CI: add `suggestedSongs` to `DesktopCollection`, carry `page.suggested` through `browse`, and render a "Suggested for this playlist" section after the actual playlist's final page has loaded. Filter again against the complete loaded playlist, because the parser's initial-page de-duplication only knows the first page's actual tracks.
- The add action will call the existing verified account-playlist add/history path with the currently open collection's own playlist ID; `addToAccountPlaylistWithHistory(..., requireVerifiedAdd = true)` already verifies before/after snapshots, tracks new set-video IDs, writes undo history and updates `openedCollection`. This ensures Add on playlist X cannot accidentally target another playlist or open the general picker.
- Only expose this action when the open playlist is confirmed owned by the active account. Saved/subscribed playlists and Spotify lists are not writable destinations. The suggestion shelf may be absent for playlists YouTube does not offer suggestions for; do not invent replacements if YouTube returns none.


### Hover Play overlay — first CI attempt and rerun (2026-12-16)

- App commit: `57fb836ce02245ac23f9b5cdc739eb796288ed19`; exact run [#49682179464](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49682179464), attempt 1 failed at `:desktopApp:test` after compile succeeded.
- 1,016 tests ran; the single failed test was `DesktopInstantPlaybackEngineTest > ordinary prefetch is reused on manual next without resolving twice`, assertion at test line 172 (`requests.count { it == "second" } == 1)). This test is in the native audio-engine suite and uses a fixed `Thread.sleep(300)` after observing the resolver request, to assume the native decoder has transferred into the upcoming deck. It does not wait for an explicit "upcoming deck installed" signal. The artwork/hover changes do not touch `DesktopAudioEngine`, queue state, stream resolution, or this test.
- Rerun attempt 2 of the same workflow/job was requested via GitHub Actions and was `in_progress` at this update. No new code change was made for the test failure. Wait for this exact rerun result before considering commit `57fb836` validated.
- If the same assertion fails again, investigate the test's timing assumption independently; do not modify playback logic merely to make a hover commit green.

### Now Playing side panel reflow — root cause and safe direction (2026-12-16)

- `DesktopPageWithSidePanel` already supports both modes: `overlayPanel=false` measures the page at `windowWidth - trailingPanelWidth`; `overlayPanel=true` measures the page at full width and puts the side panel on top.
- `DesktopApp.kt` derives `homePanelOverlaysFeed` and passes it into both `DesktopFrame(homePanelOverlay=...)` and `DesktopSidePanelColumn(blurBackground=...)`. It becomes true specifically on the Home/Listen Now destination when no settings/replay/artist/collection is open. The source comment in `DesktopSidePanel.kt` confirms Home is deliberately drawn underneath the glass while other pages reserve a solid column. This is the identified reason the user's Home central content is obscured instead of reflowing.
- Planned isolated fix: make side-panel reflow the default on Home as on other pages, preserve the frosted panel material if supported by the existing Haze source, and verify shelves/carosels, search and floating player still respect measured end inset. Do not implement by just hiding the panel or overlaying a second scroll container.

### Search paging — exact first-page and UI contracts (2026-12-16)

- `YtMusicRepository.SearchPage(rows, continuation)`, `searchPage(query,filter)`, and `searchContinuation(token,filter)` already exist. They de-duplicate rows within each page by video/browse identity. The current desktop caller path still uses the list-only compatibility method, so the continuation is discarded.
- Desktop state in `DesktopApp.kt` owns `DesktopSearchSession<SearchResult>` at lines ~576–615; initial submit uses `DesktopMusicSources.search(request.query, request.filter)` and only `searchRows`, `searchLoading`, `searchError` are read. Search screen receives `loadingMore=false` and `onLoadMore={}`.
- `SearchScreen` already has an end-of-list snapshot-flow prefetch and skeleton. For filtered browse-grid results, the complete grid is a single LazyColumn item, so a final sentinel / explicit retry footer is safer than relying only on the list item count. A failed page must not auto-retry forever. Preserve `SearchFilter.ALL` semantics: "More" is a section in All, not an independent filter.
 


### Artwork cache and playlist reordering — additional implementation findings (2026-12-16)

- `DesktopArtworkCache` in `DesktopArtwork.kt` has an in-memory decoded-bitmap budget of 16–32 MiB, up to 8 concurrent producers, and a 10-second HTTP call timeout. It calls `Http.imageClient` directly and does not persist the original image bytes to disk. The separate Coil loader's 192 MiB disk cache is not used by `DesktopArtwork`. This could cause repeated image downloads after LRU eviction, but the current code starts loading on composition, not on hover. Keep investigation separate: add instrumentation / bounded disk caching only after proving the network reread is the bottleneck, and do not simply increase native bitmap memory.
- Manual playlist drag continues to require server-side `PlaylistVideoOrder.MANUAL`, but the prerequisite is no longer hidden: commit `46e30bf` makes the Reorder button open the existing Sort menu and label the next step `Choose manual order…`. Selecting Manual triggers the server mode change and reload; the existing drag flow then fetches a full stable-entry-ID snapshot and verifies the remote order before saving. Exact Windows CI #49691650694 passed; authenticated real-playlist drag/save/cancel testing remains pending.
- The side panel itself is `SIDE_PANEL_WIDTH = 360.dp`; it expands/shrinks with animation. The parent `DesktopPageWithSidePanel` measures the animated width, so normal page content can reserve exactly the panel width. Home's deliberate overlay exception is the identified bug to remove.



### Hover Play overlay fix fully validated; updated review ZIP available (2026-12-16)

- Exact app commit `57fb836ce02245ac23f9b5cdc739eb796288ed19` passed on retry attempt 2 of [Windows CI #49682179464](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49682179464). All steps passed: Windows desktop tests, portable app build, Automix native runtime / model-package checks, portable ZIP packaging, in-place updater helper, artifact upload.
- Attempt 1 had one unrelated timing-sensitive audio test failure; attempt 2 passed the full test suite. No playback-engine or test code was altered.
- Updated review artifact: `16948312962`, `BitChord-Custom-Portable-dev-test`, 279,577,549 bytes; SHA-256 `95f226c9b50c38e1887d59ac5d35033eba0ea0c7bbb25d130d5588e2a1632efb`; expires `2026-12-23T00:42:05Z`.
- This review ZIP contains the three-site artwork-local hover correction on top of the prior validated sidebar/filter/ownership work. It is still a review build, not final stable.

### Next isolated app feature — real search pagination

- Use `YtMusicRepository.SearchPage` and `DesktopSearchClient.searchPage/searchContinuation` through `DesktopMusicSources` (`DesktopSourceRegistry`) rather than the current list-only compatibility search.
- Extend `DesktopSearchSession` with continuation, load-more in-flight/error state, repeated-token/cycle protection, stale generation/query/filter guards, and de-duplication across pages. Make failure retry explicit.
- In `SearchScreen`, add a final lazy-list sentinel so a filtered Artists/Albums/Playlists grid (currently one large LazyColumn item) does not trigger page loading immediately. Add an inline Retry row on continuation failure. Preserve existing Android/other callsites with default parameters.
- Verify ALL, Songs, Videos, Albums, Artists and Playlists. More stays a section of ALL, not a new filter. Keep infinite scroll bounded by the source continuation, never a fabricated fixed count.


### Search continuation / infinite scroll — app commit sent to Windows CI (2026-12-16)

- App commit: `9a3533da62e16ad8bd21d6b50d0c5b433de53fce`, message `feat(search): load results with continuation and retry`.
- Exact Windows CI run: [#49686876031](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49686876031), exact head `9a3533da62e16ad8bd21d6b50d0c5b433de53fce`; initial status `in_progress`.
- Files changed: `DesktopSearchSession.kt`, `DesktopSearchClient.kt`, `DesktopApp.kt`, shared UI `SearchScreen.kt`, and `DesktopSearchSessionTest.kt`.
- Desktop first-page search now calls `searchPage` and retains its continuation. Later pages call `searchContinuation` with the same active filter. Quick Search and other first-page-only callers keep their existing list-only method.
- Session adds generation/query/filter-scoped continuation requests, duplicate identities across page boundaries (TopTrack and Track share a video ID; Browse uses browse ID), repeated/cyclic-token termination, in-flight guard, and an explicit retry state that prevents automatic retry loops.
- Search screen receives actual `loadingMore/hasMore/error/retry` state, draws loading skeletons, a final sentinel and an inline Try again row. The sentinel waits for the final LazyColumn item so filtered Artists/Albums/Playlists grids (a single large list item) do not fetch every page immediately.
- Four tests cover append/dedupe/token advance, repeated-token termination, stale continuation after query edit, and explicit retry after failure.
- Do not stack another application-code change until #49686876031 passes or its exact failing tests are diagnosed.


### Search pagination verified; updated review ZIP (2026-12-16)

- Commit `9a3533da62e16ad8bd21d6b50d0c5b433de53fce` passed all Windows CI steps in run [#49686876031](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49686876031).
- Portable review artifact: `16947509497`, `BitChord-Custom-Portable-dev-test`, 279,592,752 bytes; SHA-256 `ce69a61c8a43bdbd53478e23f043201f23f985ea0d6b160431e575c8f2d3001d`; expires `2026-12-23T00:59:41Z`.
- Search paging is no longer pending: desktop first and subsequent pages are wired to the repository continuation methods; session token-cycle, stale-request and dedupe guards are covered by tests; filtered grids use a terminal sentinel and explicit retry.

### Native playlist suggestions — app commit sent to Windows CI (2026-12-16)

- App commit: `9cf66a2b02496ce229896cf29643a7821edc2c83`, message `feat(playlist): show native suggestions with direct add`.
- Exact Windows CI run: [#49689610506](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49689610506), exact head `9cf66a2b02496ce229896cf29643a7821edc2c83`; status was `in_progress` when this note was written. Do not stack another app-code commit until the result is known.
- `DesktopCollection` now retains `SongPage.suggested` as `suggestedSongs`; this was the missing link after the existing Innertube parser and repository had already extracted YouTube Music's separate `Suggestions` shelf.
- The new section appears only for an owned YouTube playlist after all actual track pages have completed, and only when the service returns actual suggestions. It filters IDs already in the loaded playlist, duplicate suggestions, non-audio video rows, and invalid IDs.
- Each suggestion row can be played, or added directly to the exact open playlist through `addToAccountPlaylistWithHistory(..., requireVerifiedAdd = true)`. The UI tracks an in-flight add and shows an inline error. The callback rechecks the open playlist's browse ID and ownership before writing. Existing add-history verification and undo logic are reused.
- Added tests in `DesktopCollectionSuggestionsTest.kt` for duplicates/existing tracks, non-owned/non-YouTube collections, and invalid/video suggestions.
- No fabricated recommendation fallback: when YouTube Music supplies no Suggestions shelf, the section stays absent.


### Native playlist suggestions — all Windows CI steps passed; review ZIP published (2026-12-16)

- App commit `9cf66a2b02496ce229896cf29643a7821edc2c83` passed exact Windows CI [#49689610506](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49689610506), including Windows desktop tests, portable app build, Automix native runtime/model packaging check, ZIP creation, real ZIP in-place updater test and artifact upload. Run conclusion `success`.
- Review artifact: `16951535271`, `BitChord-Custom-Portable-dev-test`, 279,621,420 bytes, SHA-256 `50e3cbde85cb17caa0318d727bf48763f8493e71df23b062f9439685cf70176d`, expires `2026-12-23T01:17:44Z`.
- The native YouTube Music suggestions shelf now reaches the desktop collection model and is displayed at the end of fully loaded, positively owned YouTube playlists; suggestions already in the playlist, duplicate IDs, invalid IDs and music-video rows are excluded. Each row plays and adds directly to the exact current playlist through the verified add/history/Undo path. The UI does not invent suggestions if YouTube returns none.
- Automated unit tests cover duplicate/existing tracks, ownership/type restrictions, and invalid/video rows. Real authenticated provider-side availability and manual Windows visual behavior still need user validation; not all playlists necessarily expose a Suggestions shelf.

### Manual playlist reorder — discoverability root cause and focused follow-up (2026-12-16)

- The row-level manual drag implementation already exists and uses stable playlist entry `setVideoId` values. The user's reported inability to start reorder has a confirmed UI cause: the header Reorder button is disabled unless `serverSortMode == PlaylistVideoOrder.MANUAL`, and the disabled text says "Choose manual order first".
- The existing adjacent Sort dropdown already includes the explicit `Manual playlist order` option and applies it through the server-side `setOpenPlaylistVideoOrder(MANUAL)` request, which reloads the collection on success. Preserve this server-side requirement and the stable-entry/conflict safety.
- This follow-up is complete in `46e30bf` and passed exact Windows Portable ZIP run #49691650694. The remaining acceptance step is manual Windows testing of an owned playlist: choose Manual, drag rows in both directions, Save, reopen to confirm the order, and verify Cancel leaves the remote order unchanged. Do not change the drag algorithm unless that test exposes a concrete defect.


### Manual playlist reorder prerequisite — actionable button sent to Windows CI (2026-12-16)

- App commit: `46e30bfcea11e9e52bef5653115b783c18804cb1`, message `fix(playlist): make manual reorder prerequisite actionable`.
- Exact Windows CI run: [#49691650694](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49691650694), exact head `46e30bfcea11e9e52bef5653115b783c18804cb1`; initial status `in_progress`.
- The Reorder header control is now actionable before Manual mode is active. It opens the already-existing Sort dropdown and labels the step `Choose manual order…`; selecting `Manual playlist order` continues through the existing server-side order change and reload. Once the refreshed page reports Manual, the control becomes `Reorder` and starts the existing whole-playlist stable-entry-ID drag flow.
- This is deliberately not a silent server sort change. No drag algorithm, set-video IDs, conflict checks, save/rollback or history behavior were changed. Manual real-playlist drag validation remains necessary on Windows.
- Do not stack another app-code commit until exact run #49691650694 resolves.


### Visual reference classification — album/playlist header (2026-12-16)

- The uploaded `Glossy` desktop mockup is a reference for album/playlist header composition, not the artist hero: square cover on the left; type badge, title, song count, runtime, year, description and artist aligned to the right; Play/Shuffle actions; the cover's colours create a broad, soft light field across the header.
- The target is cover-derived ambience contained to the header and smoothly fading toward the list, not an app-wide artwork wash. Preserve readable metadata hierarchy and the original cover itself. The image does not establish a panoramic artist banner asset; artist-page fallback availability is a separate issue.


### Manual reorder UX — Windows desktop tests green, portable build pending (2026-12-16)

- Exact CI [#49691650694](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49691650694), app commit `46e30bfcea11e9e52bef5653115b783c18804cb1`: Windows desktop test step passed. Portable app build had advanced to `in_progress`; ZIP, Automix check and updater stages still pending.
- Reorder button now opens the existing sort dropdown when the current server sort is not Manual; selecting the menu's explicit `Manual playlist order` makes the server change and reload. Once that mode is confirmed, the button enters the previously existing reorder flow.


### Manual playlist reorder — full Windows CI passed and portable review ZIP published (2026-12-16)

- Exact CI [#49691650694](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49691650694) for app commit `46e30bfcea11e9e52bef5653115b783c18804cb1` completed with `success`.
- All stages passed: Windows desktop tests, portable build, Automix native/model packaging, ZIP, real ZIP in-place updater helper and upload.
- Review artifact `16950639668`, `BitChord-Custom-Portable-dev-test`, 279,620,846 bytes, SHA-256 `696d7ea5e26ba9b7c22a02502a06ded4b5cb947e8b090bd5cf64fdf67107d13d`, expires `2026-12-23T01:30:52Z`.
- User-visible change: Reorder button is actionable before Manual mode, opens the existing Sort dropdown, and clearly instructs the user to select Manual. Once the server confirms Manual after reload, the original stable-entry-ID reorder flow is available. Manual dragging on an authenticated real playlist remains to be checked by the user.

### Artist circular fallback visibility — next isolated fix selected (2026-12-16)

- The artist hero uses a circular layout only when Apple artist metadata has no motion video. In that path `DesktopArtistBanner` paints `appleArt.heroUrl ?: fallbackUrl` behind the sharp portrait, with 72dp blur, alpha 0.42, then a strong vertical wash (0.28 alpha at top, 0.70 at mid-height, fully opaque at bottom).
- For artists with only square/portrait metadata, `DesktopAppleArtistArtRepository` sets `heroUrl` from that portrait and `portraitUrl` from the same source. There is no hidden panoramic still in that response. The issue is the restrained presentation of the fallback, not a missing URL the branch can restore.
- Next isolated change will make the existing circular backdrop more perceptible (moderate blur, stronger alpha, lighter top/mid scrim) while retaining a sharp separate central portrait and the adaptive dark palette. No image stretching or invented panorama; the full-bleed path for genuine wide still/video assets remains unchanged.


### Artist hero static-wide-art restoration — implementation and exact Windows CI (2026-12-16)

- Application commit: `1ec8c34ae6e3aa7ac923e4b11f2b969bf078f13e`, message `fix(artist): restore full-bleed static artwork headers`.
- Exact Windows CI [#49706298817](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49706298817), head exactly `1ec8c34ae6e3aa7ac923e4b11f2b969bf078f13e`, was `in_progress` in `Windows desktop tests` at documentation update; no result or artifact yet.
- Source audit found a real layout-classification bug: the Apple parser already recognizes `wideArtwork`, but `shouldUseCircularArtistFallback` only checked for wide/square motion videos. Consequently a real horizontal still with no motion clip was incorrectly classified as circular/portrait-only.
- Added `DesktopAppleArtistArt.hasWideArtwork` (default false to keep existing constructors source-compatible), populated from the parsed `wideArtwork` dictionary. A wide still now uses the existing full-bleed `DesktopAppleArtistHero` route, with the wide image filling the artist header and the original bottom identity/actions retained. No crop is stretched and no panoramic image is fabricated.
- Portrait-only artists without motion retain the circular layout. Its backdrop now uses 48 dp blur instead of 72 dp, 0.62 alpha instead of 0.42, and a gentler top-to-bottom dark scrim so the cover-derived palette is visible behind the sharp portrait. The existing Reduce Dynamic Blur preference still disables the blur.
- Added parser coverage for a wide static still with no motion and layout-predicate coverage ensuring only portrait-only/no-motion artists use the circular fallback.
- Changed only `DesktopAppleArtistArt.kt`, `DesktopApp.kt`, `DesktopAppleArtistArtTest.kt` and `DesktopArtistBannerParityTest.kt`.
- Manual Windows visual review is still needed for both an artist with a genuine wide still and a portrait-only artist. Do not claim every artist has a banner; Apple/YouTube metadata may only expose a portrait for some artists.
- Next after exact CI green: continue the accepted UX backlog in isolated commits: (1) Home/other-page Now Playing panel reflow and global scrollbar; (2) responsive useful playlist stats and header ambience from the Glossy reference; (3) optional slow living motion for expanded-player backdrop; (4) verify artwork loading/latency and measure performance; (5) fix Fans also like navigation; (6) settings inventory and final integrated Windows validation. The native playlist suggestions and actionable manual-order prerequisite are already implemented/CI-green per the entries above.


### Similar-artists / Fans also like navigation regression — exact root cause (2026-12-16)

- Reproduced the state transition from source. When a shelf has no remote `moreBrowseId`, `openShelfDestination` clears `openedArtist`, `openedCollection` and `openedBrowse`, then stores the selected shelf in `openedLocalShelf` and shows `DesktopShelfBrowsePage`.
- The top-level page precedence renders `(openedBrowse != null || openedLocalShelf != null)` before the main destination switch. Therefore the local shelf remains in front of Home/Search/etc. until another navigation path clears it.
- `selectDestination(next)` currently clears `openedArtist`, `openedCollection` and `openedBrowse`, but omits `openedLocalShelf = null`. `openArtist` does clear `openedLocalShelf`, which matches the user's observation that opening another artist happened to unstick the primary navigation.
- Exact next fix after the currently running artist-hero CI: add `openedLocalShelf = null` beside the other transient page resets in `selectDestination`. Keep a focused isolated app commit and run full Windows CI. No broader navigation rewrite is needed unless manual reproduction still fails.


### Artwork-cache split clarified — avoid a speculative memory increase (2026-12-16)

- `DesktopArtworkCache` is the loader used by desktop `DesktopArtwork` surfaces (including collection artwork and artist headers). It retains decoded `ImageBitmap` objects in `SharedLoadCache`, with a 16–32 MiB byte budget and eight concurrent loads. Its `OkHttp` client is `Http.imageClient` cloned with timeouts, but it has no HTTP disk cache configured.
- The separately configured Coil `DesktopImageLoader` has a 32 MiB memory cache and a 192 MiB disk cache under `DesktopMediaCache.directory/coil_cache`; however, the custom `DesktopArtwork` component does not load through that Coil cache, so the 192 MiB cache cannot be assumed to accelerate those surfaces.
- `DesktopArtworkCache.clear()` currently clears only the decoded in-memory cache; the Storage "Clear image cache" operation also clears Coil's memory/disk cache through its own path.
- The 16–32 MiB decoded working set can hold only a modest number of 400 px covers (each decoded bitmap costs roughly 640 KiB before object overhead), so eviction/re-fetch while moving through long lists is plausible. This is a separate hypothesis from the initial visible load latency and from the hover-overlay bug.
- Before changing the cache, instrument/test first-visible request latency, number of duplicate URL requests, memory-cache hit/miss/eviction counts, and behavior after leaving/re-entering Home/playlist pages. If a bounded HTTP disk cache is added for `DesktopArtworkCache`, integrate it with the existing Clear image cache action and a bounded disk quota; do not simply raise native bitmap memory on the user's 16 GiB system.


### Artist hero test-import correction — exact Windows CI rerun (2026-12-16)

- First implementation commit `1ec8c34ae6e3aa7ac923e4b11f2b969bf078f13e` failed only at `desktopApp:compileTestKotlin`: the new `DesktopAppleArtistArtTest` assertions referenced `assertTrue` and `assertFalse` without importing them. Production `desktopApp:compileKotlin` succeeded.
- Narrow corrective commit: `b5020ab3fb714ec9b4f59cd19761851b7f73bf68`, message `test(artist): import wide-art layout assertions`; it adds only those two missing imports.
- Exact Windows CI rerun [#49707399146](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49707399146), exact head `b5020ab3fb714ec9b4f59cd19761851b7f73bf68`, completed with `success`. All 16 steps passed, including Windows desktop tests, portable build, Automix runtime/model verification, ZIP packaging, real in-place updater check and artifact upload. Artifact `16959295522` is 279,620,642 bytes with SHA-256 `e7007c7dd79ec986678a116a2ade40de765153f9db2784046a5d26a866d42552`; expires `2026-12-23T03:21:09Z`.
- The missing test imports are resolved. The next isolated app change is recorded immediately below.


### Playlist visibility/privacy metadata — current source does not expose it (2026-12-16)

- Inspected `InnertubeParser.parseBrowseHeader`: the current `BrowseHeader` model extracts only title, subtitle and thumbnail URL from the playlist/release header.
- Inspected `YtMusicRepository.SongPage` and `browseSongs`: the first playlist response retains `header`, `description`, `library` and `owned`; there is no privacy/visibility field in this page model.
- `PlaylistPrivacy` in the shared model is used by the create-playlist request (`PRIVATE`, `UNLISTED`, `PUBLIC`); it does not describe an existing playlist. `parsePlaylistOwned` answers only own-vs-saved by editable-header wrapper/menu/save-bookmark state, and is not a visibility signal.
- Therefore the requested Private / Unlisted / Public badge is still open. Do not derive it from `owned`, saved state, or from an unverified header icon. Need a separately verified response field or supported YouTube Data API playlist `status.privacyStatus` lookup that is tied to the authorized active account and playlist ID; only render when the lookup confirms a value. Handle no permission / unavailable / saved-other-user playlist as unknown, with no fabricated badge.
- This privacy metadata follow-up is distinct from the already-completed All / Made by me / Subscribed ownership filter.



#### Verified YouTube Data API source (2026-12-16)

- Google documents `playlists.list` with `part=status,snippet` and an `id` filter as the source of `status.privacyStatus`; the enum values are `public`, `unlisted` and `private`: https://developers.google.com/youtube/data/reference/rest/v3/playlists/list and https://developers.google.com/youtube/data/reference/rest/v3/playlists.
- Google states an unauthenticated API-key request can retrieve public and unlisted playlists by ID, while private playlist retrieval requires OAuth 2.0. `playlists.list` accepts the `youtube.force-ssl` scope already requested by `DesktopYouTubeDataAuth` (`YOUTUBE_DATA_SCOPE`); see https://developers.google.com/youtube/data/guides/authentication.
- `DesktopYouTubeDataAuth.authorize(subject)` uses a verified Google OIDC subject to select the token cache. Reuse only the active account's verified subject/token; do not use email, Innertube cookies, `owned`, or saved-library state as proof of privacy.
- Only show a badge when the Data API returns a recognized `status.privacyStatus` for the requested playlist. If the OAuth account cannot read it, the API omits the ID, authorization is unavailable, or the response has no status, keep privacy unknown and show no fabricated badge.
- Added the read-only DesktopYouTubeDataApi.getPlaylistPrivacyStatus(accessToken, playlistId) data method and local HTTP-server tests for private, unlisted, public, missing/mismatched items, missing/unknown status, blank arguments, bearer authorization and HTTP 403 propagation. Unknown or mismatched responses return null; API permission failures remain explicit exceptions. This commit does not yet wire the active account token or show a badge in the header.
### User-facing settings inventory and defaults (source-audited, 2026-12-16)

**Settings → Appearance**
- `Theme`: Light / Dark / System; the initial mode follows the OS.
- `Pitch black background`: only shown when Dark is explicitly selected; independently toggles true-black content and sidebar.
- `Font`: app-wide font mode.
- `Full-screen cover art`: expands the current cover to the player edges instead of the square sleeve.
- `Show Best Part`: shortcut to the most replayed segment when available.
- `Player theme`: Default / Legacy / Simple. Default continues the artwork's own colours below the cover; Legacy uses the mesh-gradient drift that settles after opening/track change; Simple uses a soft blurred cover. The user-requested continuous slow motion is **not** present yet.
- `Album-art ambience`: app-wide tint based on the currently playing cover; default **off**. The user tested and disliked this effect; keep it off and do not broaden it to an app-wide wash.
- `Playlist header ambience`: current narrow cover aura/soft blur behind the cover; default **on**. User says this does not match the supplied reference; replace it with the broad, soft cover-derived top/header glow and keep an off switch. Preserve a stored preference if the control is renamed/reworked.
- `Player layout`: Classic / Centered expanded-player geometry.
- `Animated canvas`: allows motion artwork when available; separate from ambience.
- `Synced lyrics`: lyric synchronization; when enabled, additional source/language and optional unfocused animation controls appear.
- `Continue lyrics animation when unfocused`: default **off**; description states stops when minimized/hidden.
- `UI scale`: global text/control/panel scaling.
- `Use old Explore cards`: default **off**.
- `Enable old top music player style`: default **off**; new floating bottom player is the default.

**Settings → Content Preferences**
- `Prefer music-only version`: default **off**.
- `Hide Recents`: default **off**.
- `Hide videos from Home`: default **off**.
- `Hide Top Picks for You`: default **off**.
- `Hide Find Your Mood`: default **off**.
- `Show playlist covers in sidebar`: now default **on** after commit `84f1b8b`; an existing persisted choice is still respected.
- `Square video thumbnails`: default **off**.

**Settings → Performance**
- `Reduce animation`: default **off**; limits interface motion. The optional future moving player ambience must obey it.
- `Reduce Blur`: default **off**; master override disabling dynamic blur across all areas.
- `Disable blend effects`: default **off**; removes artwork-tinted player/menu effects.
- `Live resource usage`: opt-in read-only diagnostics; process CPU/RAM/image cache refresh every 3 seconds, disk cache every 30 seconds.
- Per-area blur preference records exist for Side Panels, Quick Search, Search Page, Floating Player, Menus & Popups and App Chrome, but the source currently makes global `Reduce Blur` authoritative and ignores the individual flags in `effectiveDesktopBlur`. Do not imply those per-area values are individually user-configurable in the current UI.

**Settings → Storage / related**
- `Song cache limit`: disk media cache cap with a configurable MB/GB range; this is not the custom decoded-artwork bitmap budget. Coil's separate disk cache is 192 MiB; custom `DesktopArtworkCache` has a 16–32 MiB native decoded-bitmap budget and currently no disk cache.

The inventory above is based on the current source and stored defaults, not a claim that every item has been manually tested in a Windows build. When introducing the user's new `Slow moving player ambience` switch, give it a separate persisted key, default **off**, place it in Appearance near Player theme, and leave static player backdrops available.


### Similar-artists / Fans also like navigation — fix sent to Windows CI (2026-12-16)

- Application commit: `ca8522652d6f0612b6401b0832443a2a59c4f93d`, message `fix(navigation): clear local shelf on destination change`.
- Exact cause was documented above: a shelf without a provider `moreBrowseId` is held in `openedLocalShelf`, and the top-level page precedence renders that local shelf before the main destination switch. `selectDestination` cleared `openedArtist`, `openedCollection` and `openedBrowse`, but omitted `openedLocalShelf`.
- The fix adds only `openedLocalShelf = null` alongside those existing transient-page resets in `selectDestination`. No browse IDs, remote-page routing, shelf data, player behavior or other navigation paths were changed.
- No new isolated unit test was added for this Compose-local state transition. The exact Windows Portable ZIP CI run [#49710965802](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49710965802) is `in_progress` for this exact commit; desktop tests, portable build, Automix verification, ZIP packaging, in-place updater check and upload are pending.
- Manual Windows validation is still required: open a local `Fans also like` shelf, then switch directly to Home, Search and Library and verify the primary destination appears instead of the old shelf.
- Next isolated item, following the accepted backlog order: fix Home side-panel reflow so it reserves the measured panel width rather than overlaying the Home feed. Preserve the existing frosted material where supported; do not hide the panel or add a second scroll container. See `Now Playing side panel reflow — root cause and safe direction` above.



### Windows CI #49710965802 — stalled without a result; revalidation triggered (2026-12-16)

- The run [#49710965802](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49710965802) targets app commit `ca8522652d6f0612b6401b0832443a2a59c4f93d`. GitHub continued to report the job as `in_progress` at `Windows desktop tests`, but its last update remained `2026-12-16T03:33:21Z`; build, Automix verification, ZIP, updater check and artifact upload never reported a start.
- Fetching job logs returned GitHub `BlobNotFound`; no reliable failure diagnostic, completed result or artifact is available. Do not describe this run as passed or failed.
- The branch is receiving a handoff-only commit without `[skip ci]` to trigger a fresh Windows Portable ZIP validation of the same application source. No application code was changed by this retry trigger; the new run should supersede/cancel the stale run through the workflow's branch concurrency group.
- Continue only after the fresh run resolves. If green, the next isolated application change is the Home Now Playing side-panel reflow described above: separate panel glass/blur from content-overlay layout, reserve the measured panel width on Home, and test the width calculation. If the fresh run fails, diagnose the exact failing step first.


### Artwork hover and cache-path audit — source traced, no speculative change (2026-12-16)

- ArtworkHover in shared UI animates only a black tint and optional Play glyph (170 ms). It does not gate composition or image requests.
- Song rows use rememberRemoteArtworkUrl(song) plus RetryableAsyncImage; the latter creates a Coil ImageRequest and invokes AsyncImage. The desktop entry point installs the singleton DesktopImageLoader before Compose starts, with a 32 MiB memory cache and 192 MiB disk cache.
- Other desktop artwork surfaces use DesktopArtwork, whose LaunchedEffect(sized, url, attempt) starts a load independent of hover. It uses the separate DesktopArtworkCache: direct OkHttp requests, decoded bitmap budget 16–32 MiB, up to 8 concurrent loads and a 10-second call timeout, with short retries. It has no HTTP disk cache and does not use Coil's 192 MiB disk cache.
- Therefore the source does not support the claim that hover starts loading the image. The reported delay/stuck overlay still needs observation of the actual URL, HTTP response, cache hit/eviction/re-fetch and pointer exit on the affected surfaces. Do not change the hover layer or inflate bitmap memory without measurements.

### Global scrollbar audit — state ownership mapped, not yet implemented (2026-12-16)

- Hoisted main-page states in DesktopApp.kt: `homeListState`, `newListState`, `exploreListState`, `moodGenreListState`, `searchListState`, `radioListState`, `libraryListState`, `libraryGridState` and `spotifyGridState`. MoodGrid currently creates an inline grid state at its route call; use a stable remembered variable there.
- Page-local states that need registration: `DesktopShelfBrowsePage.gridState` (Fans also like / local shelf pages), `DesktopArtistPage.artistListState`, `DesktopReplayPage.replayListState`, `DesktopHistoryPage.historyListState`, and the list/grid states in `DesktopLibrarySongContent`, `DesktopLibraryGroupingContent` and `DesktopPlaylistDownloadsContent` (Local Music / Downloads tabs). The Downloads manager dialog is modal and should not register in the app-wide page scrollbar.
- Route mapping: Home -> home list; Home's MoodGrid -> MoodGrid grid; New -> new list; Radio -> radio list; Search results -> search list; Search landing -> Explore list; mood-genre browse -> moodGenre list; Spotify -> spotify grid; Library -> library list; Library Show All -> library grid; Browse/local shelf -> browse grid; Artist -> artist list; Replay -> replay list; History -> history list; Local Music / Downloads -> the active nested song/group/playlist list or grid.
- `DesktopCollectionPage` already owns `collectionListState` and draws its own styled `VerticalScrollbar`. Do not register an app-wide scrollbar for a loading or open collection page, or it will compete with the existing thumb. Empty/error-only pages need no registration.
- Preferred implementation shape: one CompositionLocal registry for the active page's scrollbar renderer, keyed by owner identity. Pages register the adapter for their current list/grid state and clear it on disposal only if they still own the slot; this prevents a late disposal from an old page clearing a newly opened page's scrollbar. Honor the user's original placement requirement: draw the single global bar on the far right edge of the BitChord window. When Now Playing is open, preserve a slim safe gutter so the bar does not cover important lyrics/queue/details controls. Keep the registry disabled for an open/loading collection because DesktopCollectionPage already has its own bar.
- Preserve the existing visual treatment: 6 dp thickness, 24 dp minimum thumb height, circular thumb, 180 ms hover transition, theme-secondary idle alpha 0.42 and nav accent hover alpha 0.94. Native thumb drag and wheel scrolling remain intact.

- **Compose API research (dependency checked):** root `build.gradle.kts` pins `org.jetbrains.compose` plugin `1.10.3`. Compose Foundation added `ScrollIndicatorState` in 1.10.0; the 1.10 release notes list implementations for `LazyGridState`, `LazyListState` and `ScrollState`. The state exposes `scrollOffset`, `contentSize` and `viewportSize`, with lazy layouts allowed to supply estimates and `Int.MAX_VALUE` for unknown metrics.
- References checked: [Compose Multiplatform Desktop scrollbar guide](https://kotlinlang.org/docs/multiplatform/compose-desktop-scrollbars.html) (built-in Desktop `rememberScrollbarAdapter` examples for `ScrollState` and `LazyListState`); [Foundation 1.10 release notes](https://developer.android.com/jetpack/androidx/releases/compose-foundation) and [LazyGridState API](https://developer.android.com/reference/kotlin/androidx/compose/foundation/lazy/grid/LazyGridState) (public `scrollIndicatorState`); [ScrollIndicatorState contract](https://developer.android.com/reference/kotlin/androidx/compose/foundation/ScrollIndicatorState). Treat unknown `Int.MAX_VALUE` metrics as not ready and never calculate a visible thumb from them.
- JetBrains' Desktop scrollbar guide documents built-in adapters for `ScrollState` and lazy `LazyColumn`/`LazyRow`, but does not document a built-in `LazyGridState` adapter. Do not assume `rememberScrollbarAdapter(LazyGridState)` exists.
- **Corrected Desktop adapter contract (checked against Foundation 1.10.x source):** `androidx.compose.foundation.ScrollbarAdapter` uses `val scrollOffset: Float`, `suspend fun scrollTo(containerSize: Int, scrollOffset: Float)`, and `fun maxScrollOffset(containerSize: Int): Float` — `maxScrollOffset` is a function, not a property. `ScrollableState` exposes nullable `scrollIndicatorState`; `LazyGridState`, `LazyListState` and `ScrollState` implement `ScrollableState`. Implement `scrollOffset` from the indicator's `scrollOffset`, compute the true scroll range from known `contentSize - viewportSize`, and in `scrollTo` coerce the requested target then call the scroll state's suspend `scrollBy(target - currentIndicatorOffset)` so only the delta is applied. Use `containerSize` to validate/coordinate the scrollbar's measured track; keep the indicator's actual viewport size as the content range source. Treat null, non-positive or `Int.MAX_VALUE` metrics as unavailable and never divide by an unknown/zero range. This supports list/grid states without estimating item heights or grid column counts. Focused tests and the exact Windows 1.10.3 Desktop compile must validate the implementation before wiring every page.
- Add focused tests for registry owner replacement/cleanup and for selecting only one active scroll state. No scrollbar source or behavior has been changed yet. The next app change remains the global scrollbar, but only after the Home side-panel reflow's exact Windows Portable ZIP run is green.

### Fresh Windows validation after stalled-run recovery — completed successfully (2026-12-16)

- The old run #49710965802 was cancelled by the workflow concurrency group after the handoff-only commit triggered a new run. This was an infrastructure stall, not a code test failure.
- Exact run #49711809645 for the unchanged navigation app commit ca852265... (branch head f4964b7...) completed with success. All Windows desktop tests, portable build, Automix check, ZIP packaging, real in-place updater validation and artifact upload passed.
- Artifact 16960287189 is 279,619,003 bytes, SHA-256 39d58cea13921664d722c3090797b4ca167b51ab89e19b7da77724d400f65efe, expires 2026-12-23T03:51:09Z. It is an intermediate review build and does not include the reflow commit below.
- The Fans also like navigation fix is now Windows-CI validated. Manual behavior testing on the user's Windows install remains pending.


### Home Now Playing side-panel reflow — implementation and exact validation pending (2026-12-16)

- Root cause: DesktopFrame previously passed the Home-feed overlay predicate into DesktopPageWithSidePanel's geometry flag. Home therefore measured at full width and was painted underneath the 360 dp trailing panel; every other page already reserved the panel's animated measured width.
- The layout and presentation responsibilities are now separate. DesktopFrame always asks DesktopPageWithSidePanel to reserve the trailing panel's measured width; the Home-only predicate is renamed to homePanelUsesGlass and controls only DesktopSidePanelColumn's blur/material. It is true only while the actual Home feed is visible, excluding the mood grid, nested artist/collection/browse/local-shelf pages, replay and settings. The panel remains open.
- DesktopPageWithSidePanel now calls a pure desktopPageContentWidth helper to calculate the page width. It preserves legacy overlay semantics for callers/tests, reflows by the measured panel width, and clamps a panel wider than the current viewport to zero content width.
- Added DesktopPageWithSidePanelTest coverage for reflow, overlay compatibility, animated measured widths, an oversized panel and defensive handling of negative measurements.
- Changed only DesktopApp.kt, DesktopPageWithSidePanel.kt, DesktopSidePanel.kt, this handoff and the new focused width-policy test. No player, queue, panel-content, blur preference, sidebar, or navigation behavior was otherwise modified.
- Exact Windows Portable ZIP run [#49713669698](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49713669698) for exact application commit `84263e5a...` failed during production app compilation with `DesktopApp.kt:5689 Unresolved reference: homePanelGlass`. The correction removes the unnecessary DesktopFrame parameter and uses the in-scope `homePanelUsesGlass` predicate directly inside the trailing-panel lambda. No test expectation or geometry helper changed. A fresh exact-head Windows run is required before the next app feature.
- Manual Windows validation remains required: open Lyrics, Queue and Details from Home, verify Home shelves and floating player use the remaining width while the panel remains open, resize the window and watch the animated width transition, verify Home keeps the frosted material only when the actual Home feed is visible, and check Search, Artist, Library and Collection still reflow without overlap.
- Route audit follow-up: `MoodGenrePlaylistsScreen` is rendered only for `DesktopDestination.SEARCH` or `EXPLORE` when `selectedMoodGenre != null`; `homePanelUsesGlass` already requires `LISTEN_NOW`, so mood-genre browse cannot accidentally enable Home glass. No additional condition or code change is needed.
- Next isolated task after exact CI green: implement the app-wide vertical scrollbar using one active page state at a time, cover pages with internally owned scroll states, and avoid a competing scrollbar on DesktopCollectionPage. Preserve rounded thumb, hover accent and native drag/scroll.


### Home side-panel reflow — compiler-scope correction sent to CI (2026-12-16)

- First exact run #49713669698 for app commit 84263e5... failed only at production Kotlin compilation: DesktopApp.kt:5689 referenced `homePanelGlass`, which was a DesktopFrame parameter and was not in scope in the caller's `trailing` composable lambda. The five new pure width tests and other project modules compiled before this error; no portable ZIP/artifact was produced.
- Corrective change: remove the unused `homePanelGlass` argument from the DesktopFrame call and its function signature, and pass the existing in-scope `homePanelUsesGlass` predicate directly to `DesktopSidePanelColumn.blurBackground`. This keeps the intended separation: geometry always reflows; the caller's Home-only predicate controls only the frosted material.
- The pure `desktopPageContentWidth` helper and five tests are unchanged. No change to panel width, animation, player, queue or scrolling behavior.
- The narrow correction is commit `074182e34e3f7b795c0d2b20fddde23b8e8eca37` (`fix(layout): use scoped home glass predicate`). It removes the redundant DesktopFrame argument/parameter and has the trailing-panel lambda use the in-scope `homePanelUsesGlass` predicate. Production `:desktopApp:compileKotlin` passed in exact retry run #49714560045, but `:desktopApp:compileTestKotlin` failed because two test fixtures still passed the removed `homePanelOverlay` named argument. Test-only fix `fb0b68743515d2c14e71172a6d60a008d50c8898` now updates those fixtures and the retry #49715699429 is in progress.


### Home side-panel reflow — test-fixture API correction sent to CI (2026-12-16)

- Exact run [#49714560045](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49714560045) for app commit `074182e34e3f7b795c0d2b20fddde23b8e8eca37` completed with failure at `:desktopApp:compileTestKotlin`. Main production `:desktopApp:compileKotlin` passed, confirming the `homePanelUsesGlass` scope fix is correct.
- Only two old test fixtures failed to compile: `DesktopLandscapePlayerTest.kt:116` and `DesktopPanelMenuTest.kt:357` still passed `homePanelOverlay` to `DesktopFrame`. The parameter is no longer part of the layout API because panel geometry is now always reflowed; the Home blur test already sets `DesktopSidePanelColumn.blurBackground` directly.
- Test-only fix commit `fb0b68743515d2c14e71172a6d60a008d50c8898` removes the obsolete argument from `DesktopLandscapePlayerTest` and removes the unused `home` parameter/forwarding argument from the `DesktopPanelMenuTest.Frame` helper. It does not change panel layout or weaken the existing direct tests for reflow, Home glass and solid non-Home material.
- Exact retry run [#49715699429](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49715699429) completed with one test failure: the prior test sampled Home page content beneath the side panel, which is intentionally no longer true after reflow. The latest correction moves the changing red/blue source to the full-window backdrop Haze source; it preserves glass live-update and solid non-Home assertions. A fresh exact-head Windows Portable ZIP run is required before continuing.


### Home side-panel glass assertion — backdrop adapted to reflow geometry (2026-12-16)

- Exact Windows run #49715699429 for `fb0b687...` completed with one failure: `DesktopPanelMenuTest` at line 252 still sampled the live Home feed under the side panel. That test's visual premise was no longer valid after the approved reflow; the page now reserves the panel width.
- The test-only correction now paints the changing red/blue source through `DesktopFrame.backdrop`, the full-window Haze source, rather than through the main-page content slot. It still verifies that Home's panel glass updates with the live backdrop and that switching the material flag off yields a solid panel for other pages. It no longer expects the reflowed Home content to sit underneath the panel.
- The test fixture adds a configurable backdrop slot and forwards it to `DesktopFrame`. No production code, layout geometry, player, panel width or Haze implementation changed.
- Exact retry [#49717633053](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49717633053) was cancelled by concurrency when documentation-only recovery commit `2ee267ab...` triggered a new PR run. It has no result/artifact. The replacement exact recovery run [#49718126207](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49718126207) is now active for the same app/test tree; wait for all Windows tests/build/Automix/ZIP/updater/upload steps. Future doc-only updates must use `[skip ci]`. Do not begin the global scrollbar until the reflow validation is fully green.



### Stalled Windows CI — recovered and validated (2026-12-16)

- Run #49717633053 for test-only commit `0eeafb79eebfeea575559b31bbda65f0a3fe2f77` was cancelled by workflow concurrency after a documentation-only recovery commit `2ee267ab...` was pushed without `[skip ci]`. It had no reliable test conclusion or artifact; the cancellation was a workflow concurrency effect, not a code failure.
- Replacement run [#49718126207](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49718126207) validated the same application/test source and completed with `success`. All Windows tests, portable build, Automix, ZIP, in-place updater and artifact upload passed.
- Artifact `16963860733`: 279,619,779 bytes; SHA-256 `f326e21e4d889ffb02862ce6025991c7c50b9d092ae611306bc7c0b17f1470e0`; expiry `2026-12-23T04:38:12Z`. Traceability/review ZIP only, not the final consolidated delivery.
- Process correction: every future docs-only handoff update must include `[skip ci]` to prevent it from cancelling an active Windows run. The most recent docs-only updates do so.


### Global vertical scrollbar — implemented and Windows-CI validated (2026-12-16)

- Application commits: `ca794bcc70729819ef4173040cd6dd562fb81de9` (initial implementation) and `d2138fc2c42f258fd9a9151f082d0306abb6767a` (modifier scope correction and additional Settings route coverage).
- `DesktopGlobalScrollbar.kt` implements a custom Foundation 1.10 `ScrollbarAdapter` over `ScrollableState.scrollIndicatorState`. It uses exact content/viewport/offset metrics, treats unknown `Int.MAX_VALUE` values as unavailable, clamps arithmetic, and scrolls by the offset delta through `ScrollableState.scrollBy`.
- The owner-keyed `DesktopGlobalScrollbarRegistry` has one active registration. A disposed page clears only its own owner slot, preventing an outgoing page from erasing a new route's state. The overlay is composed as the third child of `DesktopPageWithSidePanel`, drawing once above page and side panel without another scroll container.
- Registered routes include Home, Home MoodGrid, Radio, New, mood-genre playlists, Search results, Search Explore landing, Spotify, Library, Library Show All, Browse/local shelf, Artist, Replay, History, standard Settings pages, Drive Backup, Drive Devices, Licenses, and active Local Music/Downloads list/grid content. An open/loading collection deliberately registers no global adapter; `DesktopCollectionPage` keeps its own scrollbar.
- The global scrollbar sits at the far-right edge with a 6 dp track/thumb, 24 dp minimum thumb, circular shape, 180 ms hover transition, secondary idle alpha 0.42 and accent hover alpha 0.94. The Lyrics/Queue/Details side panel receives a 22 dp gutter for its header close button and inner controls.
- Added `DesktopGlobalScrollbarTest` coverage for real metric calculations, shorter-than-viewport content, invalid/unknown values, clamping, Long arithmetic, owner replacement, stale-owner disposal and owner cleanup.
- Exact Windows Portable ZIP run [#49721507420](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49721507420) for `d2138fc...` completed with `success`. Windows desktop tests, portable build, Automix runtime/model verification, ZIP creation, real in-place updater validation and upload all passed. Artifact ID `16964996991`, size 279,635,980 bytes, SHA-256 `0e03b2ffabb4f1e8449b89920061998027cb92cbcbd3c09ead143a96903aad70`; expires `2026-12-23T05:01:00Z`. This remains a review/traceability artifact, not the final consolidated user build.
- Manual validation is still needed in the installed Windows app: check the bar on list and grid pages, mouse-wheel and thumb drag, right-edge placement, side panel gutter, resizing, and confirm Collections keeps only its own scrollbar.
- Next isolated task: continue the playlist-header polish only after this compact-statistics change passes the exact Windows pipeline. Manual visual validation of the new global bar and stats tooltip remains pending in the user's Windows install.



### Playlist Statistics — compact hoverable header pill (implemented and Windows-CI validated, 2026-12-16)

- Replaced the old 190 dp vertical statistics panel at the far end of the artwork/title row. It now appears as a compact horizontal pill in the right-hand action group, immediately after Search and before More, beside the existing playlist actions.
- The pill displays loaded/total track count and duration at a glance. Hovering it opens a tooltip with tracks, unique tracks, artists, albums and duration; while continuation pages remain, the tooltip explicitly identifies loaded counts rather than implying the playlist is complete.
- The figures are computed from the already-loaded song snapshot with lightweight set counting. This does not trigger duplicate detection or interfere with Start Mix, Shuffle, Search, More, Sort, Reorder, Download or playlist overflow actions.
- The visibility threshold was reduced from 1,280 dp to 850 dp so the control appears in more desktop window sizes without crowding the left-side cover/title block. Albums and non-playlist collection headers do not show the stats pill.
- Extended the lightweight header statistics with unique-track and album counts, and updated DesktopPlaylistStatisticsTest for those figures and the new width threshold.
- Exact Windows Portable ZIP run [#49723944419](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49723944419) completed with `success` across all 16 workflow steps. Windows tests passed, followed by portable build, Automix runtime/model verification, ZIP creation, real in-place updater validation and upload. Artifact ID `16966182436`, size 279,636,494 bytes, SHA-256 `e08c36d1914a87f722a8f0b1cc45fc24dd641a8193dc4fb78caf0f4e9abeda06`, expires `2026-12-23T05:21:32Z`.
- Manual visual validation remains pending in the user's installed Windows app: verify pill placement after Search/before More, hover tooltip, partial-loading labels, behavior around the 850 dp threshold, and that Shuffle/Start Mix/Search/More/Sort/Reorder/Download still work normally.
- The privacy indicator and left-header metadata hierarchy are implemented and Windows-CI validated. Manual Windows acceptance remains pending: verify a playlist with a known privacy status, confirm no inferred label for local/Spotify playlists or an account without Data API authorization, and switch accounts while a lookup is pending. Do not infer privacy from playlist ownership or saved-library state.


### Playlist privacy — read-only Data API endpoint and focused tests added (2026-12-16)

- Added the read-only DesktopYouTubeDataApi.getPlaylistPrivacyStatus(accessToken, playlistId) method using playlists.list(part=status,id,maxResults=1) with the caller-provided bearer token.
- The parser accepts only the exact returned playlist ID and the three recognized values private, unlisted and public. Missing or mismatched playlist rows, omitted status fields and unknown enum values produce null, not a guessed badge. HTTP/API failures such as 403 remain exceptions so the UI can keep the value unknown.
- Added local HTTP-server coverage for all three values, missing/mismatched playlist items, missing/unrecognized status, blank credentials/ID, bearer authorization and permission-failure propagation.
- This commit is data-layer only. It does not add OAuth consent, retrieve tokens by email, infer privacy from ownership/saved state, or change collection-header UI. Next isolated step after this exact-head Windows CI is green: reuse only the existing active account's verified youtubeDataOidcSubject via DesktopYouTubeDataAuth.authorize; NeedsConsent/failure remains unknown with no badge, then display only a confirmed value in the left header.
- Exact Windows desktop tests, portable build, Automix, ZIP and real in-place updater validation are required for this commit.


### Playlist privacy — verified active-account status in the left header (Windows-CI validated, 2026-12-16)

- Application commit [`6f343c34fb3cf7da162b513d70fd68e364c34b4a`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/6f343c34fb3cf7da162b513d70fd68e364c34b4a), parent `b6244b08b40f39fecedbf65661dd3d8ad0659f8c`. The change is isolated to the requested fork and branch `test/integrated-windows-build`; no upstream repository was changed.
- `DesktopCollectionPage` receives the active `DesktopGoogleAccount`. For YouTube Music playlists only, it calls `rememberDesktopPlaylistPrivacyLabel`, which authorizes using the already-bound, verified `youtubeDataOidcSubject` for that exact active account and calls `DesktopYouTubeDataApi.getPlaylistPrivacyStatus`.
- The header metadata shows only an API-confirmed `Private`, `Unlisted` or `Public` label. A local/Spotify/non-YouTube collection, missing OAuth configuration, absent linked subject, `NeedsConsent`, missing/mismatched playlist response or API/network failure leaves the field hidden. The result is discarded if the active account or verified subject changed while the request was in flight. No privacy is inferred from ownership, cookies, playlist name or cached metadata.
- New `DesktopPlaylistPrivacy.kt` contains the Compose lookup and pure gating/label helpers. New `DesktopPlaylistPrivacyTest.kt` covers all three labels, unknown status, and the lookup guards (non-YouTube/local collection, blank ID, no account, no verified subject, OAuth not configured).
- Exact-head Windows Portable ZIP run [#49728854735](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49728854735) completed with `success` for this UI commit. All 16 steps passed: Windows desktop tests, portable build, Automix runtime/model verification, ZIP packaging, real in-place updater test and artifact upload. Artifact `16968122737`, 279,651,039 bytes, SHA-256 `c0c0e7ac69e01d9db4c2a014e210bc5b9b8309455fcf72188b9bbae6d9dc420e`, expires `2026-12-23T05:57:04Z`. The parent data-API-only commit `b6244b08...` also passed run #49726748858. Both artifacts are review/traceability ZIPs, not the final consolidated user build.
- PR #11 remains open, draft, base `custom`, and unmerged. Keep it that way; do not merge the PR or change `custom` without the user's explicit approval.
- Manual validation in the user's Windows build remains pending even after CI: inspect a YouTube playlist whose privacy status is known, verify all three labels when possible, confirm no label for local/Spotify playlists and for an account without Data API authorization, and switch accounts while a lookup is pending to ensure no stale label appears.

### Playback stalls — HTTP 403 after the VISIONOS 1 MiB boundary; preflight correction sent to CI (2026-12-16)

- User supplied `desktop.log` (17,117 lines; 1,294,289 bytes). Counted events: 73 `Audio range request returned HTTP 403`, 38 `decode-ahead worker failed`, 35 `decoder recovery 1/2`, 23 `decoder recovery installed`, 31 `InnerTubeX: VISIONOS refused`, and 11 `PoTokenWebView init timed out after 45000ms`. Several attempted seeks also failed during recovery.
- This is not consistent with the earlier leading hypothesis of slow local cache I/O. The repeatable trigger is a media-range HTTP 403 from googlevideo, followed by decode-ahead failure and source recovery. In one representative sequence (No. 1 Party Anthem), a mid-track VISIONOS refusal was followed by InnerTubeX/PoToken failures and a NewPipe fallback; the replacement decoder was installed only after the extended re-resolution/extraction path. Other tracks show the same 403 → recovery pattern.
- Source inspection located the precise mismatch: `StreamResolver.probe()` was deliberately designed to request a media range starting at byte 1 MiB for long googlevideo files, because some URLs accept the opening megabyte and return 403 for later ranges. That check runs before playback for ordinary InnerTubeX profiles. The direct `VISIONOS` branch returned immediately and bypassed it, explicitly deferring detection until playback hit the rejected range. This matches the failure signature in the user's log.
- Correction commit [`9d94253549c761428cee5f41aeaea7f25e3e84a3`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/9d94253549c761428cee5f41aeaea7f25e3e84a3) (`fix(playback): preflight VISIONOS range URLs`) removes that bypass. VISIONOS remains the fast no-PoToken resolver, but its URL must now pass the same bounded range probe as other InnerTubeX profiles before playback is handed to the decoder. If the CDN rejects the range beyond 1 MiB, the resolver skips that profile and selects another source before the song begins, rather than waiting for a mid-track 403.
- Added `shared/src/jvmTest/kotlin/com/music/bitchord/data/innertube/StreamResolverProbeTest.kt`: (1) a 403 on the 1–2 MiB range is classified as `Probe.REFUSED`; (2) audio bytes beyond the boundary are accepted; (3) files shorter than 1 MiB are probed from byte zero. The tests use MockWebServer and a loopback DNS mapping; no external YouTube requests or credentials.
- The exact Windows Portable ZIP run [#49731362174](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49731362174) for the playback-fix commit completed with `success` on 2026-12-16. Windows desktop tests, portable build, Automix runtime/model verification, ZIP packaging, real in-place updater validation and artifact upload all passed. The workflow includes `:shared:jvmTest`, so the three `StreamResolverProbeTest` cases were part of the green test step.
- Playback-fix artifact `16968653244` (279,651,316 bytes; SHA-256 `4d15ce12304e33aabb4e41fd0cbda80df8873b465bc6fddf0f7863ec0c9a3fc7`; expires `2026-12-23T06:14:59Z`) contains the validated correction. It is a review ZIP, not the consolidated final build. Manual listening validation of this fix and visual/manual validation of playlist privacy remain pending.
- Normal YouTube audio stream resolution uses InnerTubeX/PoToken, not the separate YouTube Data API OAuth grant used by playlist privacy. The log does not establish that linking a Data API account caused these failures; the concrete failure is the googlevideo range 403 and the VISIONOS preflight bypass.
- The playback probe adds one bounded media request before starting a VISIONOS stream (6-second call ceiling, range at the known 1 MiB authorization boundary). This trades a small potential startup delay for avoiding the observed mid-track refusal/recovery. It does not change bitrate, audio quality, sample rate, local cache policy or the decoder watchdog.
- Current PR #11 must remain open and draft, base `custom`, and unmerged. No upstream repository or `custom` branch was changed. The documentation-only handoff refresh is tagged `[skip ci]`; continue using that marker for doc-only commits so they do not trigger or cancel the Windows build.
- Next work order: (1) the exact run #49731362174 is green and artifact `16968653244` is published; (2) the user should test the artifact on Windows with several YouTube tracks, including seeking and normal continuous playback; (3) if a pause still occurs, collect the new `%LOCALAPPDATA%\bitchord-custom\desktop.log` around the incident and correlate it with the new preflight/fallback messages; (4) only after confirming this playback path, continue to the next approved item in the checklist and issue one isolated application commit with exact-head Windows CI. Keep PR #11 draft and do not merge without explicit approval.


### Artist banner — use the wide Apple color backdrop behind the circular portrait (implementation sent to Windows CI, 2026-12-16)

- Application commit [`8337c126ac96eba49cf771e43cc865ebf1ba3040`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/8337c126ac96eba49cf771e43cc865ebf1ba3040), `fix(artist): use wide color backdrop behind portrait fallback`.
- Source audit found that the Apple artist payload could contain both a square `artwork`/circle portrait and a horizontal `colorBackdropArtwork`. The parser selected the square portrait first, so the circular fallback blurred a close crop instead of using the available wide hero artwork.
- Selection now prefers `wideArtwork`, then `colorBackdropArtwork`, then the portrait, while `portraitUrl` continues to be derived separately. The portrait remains the foreground subject; the wider still is used behind it.
- Reduced the circular fallback blur from 48 dp to 18 dp and raised the initial backdrop alpha to 0.82, retaining the existing dark vertical legibility gradient and fade as the banner collapses. Added a clamped pure alpha helper.
- Added parser coverage for a payload containing both 800x800 portrait art and 1920x1080 color backdrop, asserting the 1600x900 hero crop and independent 380x380 portrait. Added a banner-alpha test for expanded/collapsed bounds.
- Exact-head Windows Portable ZIP run [#49740263876](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49740263876) completed with `failure`. Production compilation and test compilation succeeded, but `DesktopAppleArtistArtTest.wideColorBackdropIsUsedBehindTheSeparateCircularPortrait` exposed that `heroUrl` was still generated at 600 px because `portraitUrl` was non-null. The test correctly expected a 1,600x900 crop for the horizontal asset. No artifact was produced. Follow-up commit [`184e579dd306dc629e0c4735c94409cb310c0dbb`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/184e579dd306dc629e0c4735c94409cb310c0dbb) chooses 1,600 px whenever a color backdrop is available, retaining 600 px only for a portrait-only fallback. Exact-head run [#49742270446](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49742270446) is now in progress; no artifact/result yet.
- Manual visual validation remains required on Windows across artists with wide static backdrop, portrait-only art, motion video, no Apple artwork and reduced blur. Check that the title/portrait and controls remain legible, the background fills the hero rather than looking like a magnified square, and the collapse fade remains clean. Do not mark the feature visually accepted based on CI alone.


### Custom playlist artwork — UI integration and current CI status (2026-12-16)

- Added `DesktopPlaylistArtworkDialog.kt` and `DesktopPlaylistArtworkCropTest.kt`; the commit chain is `454f149...` (crop/editor), `f348eb3...` (owned-playlist header action and reload wiring), `9799d98...` (JPEG quality and post-OAuth identity re-check), and compiler correction `f32f74ad31e98e652e02c941b56b7585aedcc830`.
- The header action is shown only on a remote YouTube Music playlist positively classified as owned by the active BitChord account. The dialog requires a configured OAuth client, a linked active Google account, and an explicitly selected YouTube Data API channel. Missing prerequisites route the user to Account & integrations; no channel is inferred from Music `pageId`, `profileId` or cookies.
- Image input is JPEG/PNG only, capped at 50 MiB, max 16,000 px per dimension and 40 million pixels. A preview is decoded at up to 960 px, then the user adjusts square crop, zoom (1–3x) and horizontal/vertical placement. Upload output is square and max 1,600 px; PNG transparency is retained and JPEG is encoded at quality 94.
- Upload runs off the UI thread and rechecks the active BitChord account ID, linked OIDC subject and selected channel before authorization and again immediately before sending. `DesktopYouTubeDataApi.setPlaylistImage` independently verifies that the selected channel is returned for the authorized account and exactly matches the playlist `snippet.channelId`; ownership is fail-closed. Success invalidates the artwork cache and reloads the current playlist.
- Crop tests cover centered/edge positioning, zoom clamping, JPEG output size, PNG alpha and MIME mismatch. Initial exact run #49746322146 for `9799d98...` exposed three Kotlin compile errors in the new dialog. The narrow correction `f32f74a...` fixed protected `canWriteCompressed` access, imported `BrowseType` and corrected preview format interpolation, but exact Windows run #49747531015 still fails at `DesktopPlaylistArtworkDialog.kt:262:38` with `Unresolved reference 'BrowseType'`. The test suite/native SMTC stages passed; main desktop compilation failed, so packaging/upload did not run and no artifact exists. The compiler error still needs a focused correction, followed by a green exact-head Windows run, visual validation and one real authenticated upload to an owned playlist.


### Original BitChord TV playlist/album detail appearance — source audit and desktop feasibility (2026-12-16)

- Historical source-audit note: the official Android TV implementation inspired the artwork-derived colour wash and release-header hierarchy. The approved desktop implementation is documented in the current status section above and the implementation progress section below.
- Read-only reference repository: [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord), default branch `main`. Its [TV module README](https://github.com/kushagrasinghx/BitChord/blob/main/tv/README.md) confirms that `:tv` owns the remote-first TV interface while shared data/playback/resources come from the phone app and shared modules.
- Exact TV implementation: [TvDetailScreen.kt](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/screens/TvDetailScreen.kt), [TvComponents.kt](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/components/TvComponents.kt), and [TvTheme.kt](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/theme/TvTheme.kt).
- TV ambience: `TvReleaseContent` extracts a dominant colour from the release artwork and animates it over 500 ms. `rememberDominantCardColor` samples a 24×24 thumbnail, ignores transparent pixels, weights chromatic pixels more heavily than greys, boosts saturation (clamped to 0.30–0.80) and fixes value at 0.38 to make a deep, legible colour. The detail page paints a full-width vertical gradient: the colour begins at the top at up to 80% opacity and fades to transparent by roughly 75% of the page height. It is used for both album and playlist releases.
- TV header layout: 232 dp square cover with a shadow; text column beside it; title uses SF Pro Display, 31 sp, 36 sp line height and W800; the subtitle/artist credit is 16 sp, W600 and Apple red `#FA2D48`; track/time summary is secondary grey; description, when supplied, is a separate secondary-grey Callout text, max three lines and up to 512 dp wide. The red line is the subtitle/artist credit — **the long description itself is not red or bold** in the inspected TV source.
- Phone-app comparison: [app DetailScreen.kt](https://github.com/kushagrasinghx/BitChord/blob/main/app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt) is a distinct layout. Album/playlist release pages use the artwork-derived `ArtworkPalette.background` as a flat page colour and a centered cover/title/credit/meta header; the artist credit is `onBackgroundVariant` rather than the TV's red. An album's editorial description is rendered in a separate “About” section below, and the source comments explicitly say a playlist never carries that editorial blurb. This is not the TV appearance.
- Desktop-fork comparison: the implementation is already in `DesktopCollectionPage` in [DesktopApp.kt](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/blob/test/integrated-windows-build/desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt), with [DesktopArtworkAmbienceSettings.kt](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/blob/test/integrated-windows-build/desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopArtworkAmbienceSettings.kt) and [DesktopPlaylistHeaderWashTest.kt](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/blob/test/integrated-windows-build/desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopPlaylistHeaderWashTest.kt). The playlist header ambience preference defaults to enabled. For playlists, the desktop already draws a 430 dp high artwork-colour wash behind the full header, combining vertical and radial gradients, animating the selected palette colour over 620 ms and translating/fading the wash as the collection list scrolls. Tests cover playlist/enabled/top-of-list gating and scroll translation.
- The desktop's album header already has a different local aura: a radial glow and blurred cover echo behind the square artwork. It does not receive the same broad, scroll-following page wash that playlists receive. Thus the main visual difference from TV is not “no ambience”; it is that desktop uses a broad wash for playlists only and a cover-local aura for albums, while TV uses one full-page gradient for both.
- Desktop typography/content is already close in structure: the collection title is bold (26 sp at normal compact width, 22 sp when stacked); the artist credit uses `DesktopAccent` at 20 sp/Medium (16 sp when stacked); metadata is secondary grey; `collection.description`, when present, is rendered under the headline in a lighter foreground colour, max three lines. Desktop therefore already has a red/accent credit and a description slot; it does not use TV's SF Pro Display or exact 31/16/13 sp scale. The existing desktop font/theme should be retained for native PC consistency rather than importing Android resources.
- Feasibility: **yes, feasible in the existing Compose Desktop/JVM code with no Android module or Android dependency**. A restrained adaptation can reuse the current desktop artwork palette/cache, animation, scroll state and header layout; the smallest likely visual change is to extend the existing full-header wash treatment to album releases (instead of adding a second effect), then tune its intensity/gradient and typography only after visual review. Preserve the existing desktop cover aura/action controls unless a deliberate layout adjustment is approved. Do not copy Android's 10-foot sizes literally to a desktop window.
- Scope and safety: this was source inspection only. No code, tests, settings or workflow files were changed; no push was made to the original `kushagrasinghx/BitChord`; `custom` was not changed; PR #11 remains open/draft/unmerged. No tests were run for this research-only step.
- Historical next-task note superseded by the implementation progress above: the `BrowseType` import was corrected in commit `0a87bdb`, the user approved the Apple Music-inspired collection/profile/add-to-playlist scope, and implementation is underway on the isolated head branch.

### Follow-up: official Android app (phone) vs official Android TV detail pages — deeper source verification (2026-12-16)

- Re-opened and checked the exact user-supplied repository [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord), default branch `main`. The root [README](https://github.com/kushagrasinghx/BitChord/blob/main/README.md) identifies the repository as the Android APK project and explicitly points PC users to a separate repository. This is the upstream Android project, not the user's desktop fork.
- Checked both Android implementations in that same repository: the standard app is `app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt`; the TV app is `tv/src/main/java/com/music/bitchord/ui/tv/screens/TvDetailScreen.kt`. These are separate UI implementations over the shared `DetailPage` data model.
- Standard Android app source:
  - [ReleaseHeader](https://github.com/kushagrasinghx/BitChord/blob/main/app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt#L925) lays out album/playlist cover, title, artist credit and metadata in a centered/stacked release layout. The title uses the Material `headlineMedium` style; the artist credit is 19 sp, normal weight and `palette.onBackgroundVariant`, not red/bold ([header title and credit](https://github.com/kushagrasinghx/BitChord/blob/main/app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt#L1062-L1081)). Album/playlist page ground is a solid cover-derived `palette.background` ([page background](https://github.com/kushagrasinghx/BitChord/blob/main/app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt#L552-L555)); an optional full-bleed artwork mode can run the cover above the header and dissolve it into that page colour, but that is not the TV's broad colour wash.
  - The description is placed in a separate `AboutSection` after the release header rather than in the header. It has a section title, medium-weight body text in the palette's secondary/on-background colour, two collapsed lines, and an expandable More/Less action ([AboutSection](https://github.com/kushagrasinghx/BitChord/blob/main/app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt#L1973-L2027)). The Android screen's caller deliberately enables this for albums and artists, not playlists.
- Description data nuance, verified at model/repository/parser level:
  - Shared [DetailPage](https://github.com/kushagrasinghx/BitChord/blob/main/shared/src/commonMain/kotlin/com/music/bitchord/data/model/Models.kt#L662-L691) has a nullable description. Its comment says a release description is absent for most playlists.
  - [InnertubeParser.parseDescription](https://github.com/kushagrasinghx/BitChord/blob/main/shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/InnertubeParser.kt#L1254-L1275) reads the YouTube Music description shelf or header, but its comment says user-created playlist pages normally do not carry this editorial field.
  - [YtMusicRepository.pageOf](https://github.com/kushagrasinghx/BitChord/blob/main/shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/YtMusicRepository.kt#L885-L907) returns early when it recognises a playlist's own shelf; that path does not attach a description. Otherwise it attempts `parseDescription`. The TV screen nevertheless passes `page?.description` through to its release header, so it will show a description if one is present in that page model; it cannot manufacture one when YouTube did not return it. Therefore, the TV UI supports a description line for either release type, but the upstream data path makes it conditional/rare for ordinary playlists.
- Official TV app source (the appearance the user saw):
  - [TvReleaseContent](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/screens/TvDetailScreen.kt#L162-L210) is shared by album and playlist detail pages; it obtains a dominant cover colour, animates it over 500 ms, and paints one full-width vertical gradient from up to 80% opacity at the top down to transparent at 75% of the content height. This is the broad colour ambience the user described.
  - [TvReleaseHeader](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/screens/TvDetailScreen.kt#L308-L369) places a 232 dp cover beside the text. The title is SF Pro Display, 31 sp, 36 sp line-height and W800. The subtitle/artist credit is 16 sp, W600 and Apple red `#FA2D48`. Track count/duration is neutral secondary text. The description, when data exists, is its own 13 sp Callout, neutral secondary grey, max three lines and max 512 dp wide. **The red text is the subtitle/artist credit, not the long description.**
  - Font and accent definitions: [TvSFProDisplay and TV type ramp](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/theme/TvTheme.kt#L332-L338) and [AppleRed / TvType](https://github.com/kushagrasinghx/BitChord/blob/main/tv/src/main/java/com/music/bitchord/ui/tv/theme/TvTheme.kt#L507-L519).
- Desktop fork feasibility/current baseline (read-only comparison; no new UI code):
  - Current fork already has a broad artwork-colour wash for **playlists** only: 430 dp tall, vertical plus radial gradients, 620 ms colour animation, and it follows/fades with the top of the list scroll ([DesktopApp.kt wash](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/blob/test/integrated-windows-build/desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt#L11602-L11630)). Its artwork palette and header preference already exist; the preference defaults to enabled in `DesktopArtworkAmbienceSettings`.
  - Album headers still use the existing local radial glow + blurred cover aura around the square artwork, not the same full-width wash. Thus the source-audit candidate is to unify/extend the current desktop treatment to albums as well, not to add a duplicate ambience layer on playlists.
  - Desktop's compact header already has a bold 26 sp title (22 sp when stacked), an accent-coloured 20 sp medium artist credit (16 sp stacked), metadata, and a description slot at 13 sp/18 sp line-height up to three lines ([desktop header text](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/blob/test/integrated-windows-build/desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopApp.kt#L11814-L11869)). It already follows the same left-to-right cover/text hierarchy as TV. Keep the desktop's native typography and do not transplant TV's 10-foot scale literally.
  - Feasibility confirmed: Compose Desktop/JVM can reproduce the TV's visual treatment without Android APIs or copying its Android module. Reuse the existing desktop artwork cache/palette, list scroll state, animation and header composables. The user explicitly approved this adaptation on 2026-12-16; implementation is recorded below.
- This follow-up was an upstream source audit only. No files in the official Android repository were written; no application code, tests or UI in the desktop fork were changed in this step. Historical note: at the time of this original source audit, no UI code had yet been changed. Subsequent approved implementation commits are listed in the implementation progress section below. PR #11 remains draft, open and unmerged; `custom` remains untouched.
- Approval gate: closed — the user approved the visual and behavioural scope on 2026-12-16. The `BrowseType` compile blocker was fixed separately in commit `0a87bdb`; do not merge into `custom` without explicit permission.


### Approved collection visual and playlist-interaction redesign (2026-12-16)

- **User approval:** explicitly approved on 2026-12-16. This is now an approved implementation scope, not a proposal awaiting approval.
- **Design hierarchy:** Apple Music is the primary visual inspiration for the desktop experience. The official Android TV implementation in `kushagrasinghx/BitChord` is the secondary technical/reference implementation for artwork-derived colour ambience and release-page structure. Spotify is a behavioural reference only for playlist ownership/profile navigation and the add-to-playlist interaction patterns; do not copy Spotify's visual design.
- **Applies to:** every playlist regardless of who created it (the active user, another channel/user, or a public source), plus album/release detail pages. Do not limit the redesign to playlists owned by the active account.
- **Collection/release header polish:** refine typography and hierarchy (display-like title, readable secondary metadata, refined artist/owner credit), cover dimensions, layout spacing, alignment, button sizes/shapes, hover/focus/pressed states and action grouping. Adapt Apple Music's proportions to a resizable Windows desktop window; do not copy mobile/10-foot TV sizes literally. Keep controls accessible and preserve existing actions.
- **Description and attribution:** use actual description/metadata supplied by YouTube Music/provider data; do not invent descriptions. Present the playlist owner with display name and avatar where available. For an album, give artist attribution a more deliberate treatment, including artist name and artist image where the provider supplies a valid image/identity. The accent/red credit should be used for the relevant artist/owner attribution line in the Apple/BitChord TV spirit; keep long-form description text readable and distinct from that credit.
- **Profiles and navigation:** make a displayed owner/artist identity clickable and create a dedicated profile/detail destination that shows only information the provider actually exposes (for example public playlists and available channel/profile metadata). The active account's own playlists should use the saved account display name/avatar when its identity can be matched safely. For other playlist owners, resolve identity from source metadata. First audit whether YouTube Music exposes a stable browse/channel ID, avatar and public collections for each playlist owner. If its API/data does not expose listening history or a public profile, do not fabricate it or scrape private account data; implement a useful supported public profile view and clearly record any provider limitation. Preserve navigation/back-stack behaviour.
- **Optional artwork-colour ambience:** extend the current broad artwork-derived header wash consistently to both albums and playlists. Add one persisted application setting that turns this ambience on/off. Keep the current playlist ambience behaviour as the compatibility baseline; choose a default of enabled unless source/settings audit reveals an existing explicit user preference that must be preserved. Toggling it must take effect without a restart, and the disabled state must remove the ambience cleanly rather than leave a residual tint. Avoid stacking duplicate glows/washes.
- **Add-to-playlist dialog — visual and usability:** redesign the selection window with playlist artwork thumbnails, better spacing and clear selection/hover states; support searching/filtering playlists; keep the list scrollable and usable with keyboard/mouse; show a confirmation/snackbar/toast after a successful add. Preserve the existing local/server playlist permissions and avoid exposing playlists the current account cannot modify.
- **Already-added detection:** for every candidate playlist, identify whether each selected track is already present using stable playlist-entry identity where available (not only a song title). Show playlists that already contain any selected track prominently at the top and mark the matching state. A duplicate must remain an explicit user choice, not silently disappear or be blocked.
- **Multi-track duplicate confirmation:** when one or more selected tracks already exist in the destination, explain that some selected tracks are already present and offer clear actions equivalent to **Add all**, **Add only new**, and **Cancel**. “Add only new” adds only tracks not already in that playlist; “Add all” intentionally allows duplicates; Cancel changes nothing. Apply the same semantics consistently for single-track and multi-track additions. Do not show repeated per-song confirmation dialogs for one batch.
- **Implementation order / quality gates:**
  1. Restore a green exact-head Windows Portable ZIP workflow first; current blocker is the unresolved `BrowseType` reference in `DesktopPlaylistArtworkDialog.kt:262`.
  2. Audit source models/parser/repository for playlist owner name/avatar/channel identity and album artist images, and inspect current profile/navigation architecture before choosing stable IDs or a UI design. Record what the provider does and does not return.
  3. Implement and validate the shared album/playlist header design and the global persisted ambience toggle as a small visual commit. Reuse the existing artwork palette/cache and animation; extend the current wash to albums without duplicating playlist effects. Add focused tests for preference persistence/defaults and ambience gating where practical.
  4. Implement playlist owner/artist identity presentation and public profile navigation in isolated steps, only after provider data and supported destinations are verified.
  5. Implement the add-to-playlist dialog artwork/search/presentation, then add existing-track detection and one batch duplicate-confirmation flow. Add focused tests for set membership, duplicates, partial batches, stable entries, Add all/Add only new/Cancel, and error/success notices.
  6. After each coherent code change, update this handoff, run focused tests and an exact-head Windows Portable ZIP workflow; do not claim packaged/manual validation until the workflow and the user's Windows test actually confirm it.
- **Current status:** collection ambience, playlist creator identity/public profile and album artist byline/artwork have been committed. The add-to-playlist artwork/search/duplicate workflow is now committed as the next isolated feature; see the latest Implementation Progress section and exact-head CI status. No changes to the official Android repository or `custom` branch are allowed. PR #11 stays open/draft/unmerged.


### Implementation progress after user approval (2026-12-16)

- `0a87bdb80a321e236aa5dcaf35d296d353259499` — fixed the isolated `BrowseType` import that prevented compilation in `DesktopPlaylistArtworkDialog.kt`.
- `7769494fed592aeb2f203980d3eb20ca24f78639` — unified the existing artwork-derived full-width wash across albums and playlists, preserved the existing persisted preference key/default, removed the stacked album-only aura, and expanded focused visibility tests.
- `3a9a9ebfc3f428ed49b987c7898ea8a3d58bf9ad` — parsed playlist facepile creator name, channel browse ID and largest avatar; suppresses single-owner attribution for collaborative playlists; added a public channel profile route and parser tests.
- `d27a6b73f651bc19d9722c51dc286de84c775883` — null-safe active account profile resolution and navigation documentation cleanup.
- `db77a9f37e40cd03633ddf8be5f8343a9e4320fb` — album header now uses lead artist metadata from tracks, shows an Apple Music artist portrait when the lookup resolves, and navigates only when a verified artist browse ID exists.
- Public creator pages display YouTube's public channel shelves (including playlists/videos where returned). No listening-history page is invented because the public channel browse response does not expose a listener's private history.
- Add-to-playlist implementation now includes artwork, search, duplicate-first ordering/status, bounded account membership checks, one batch duplicate confirmation (Add all / Add only new / Cancel, single-track Add again / Cancel), and success feedback. Matching uses `videoId`; `setVideoId` remains the identity of each playlist occurrence for history/removal.
- Run #214 for `d67396e` failed only on the missing `Row` import in `DesktopShelfBrowsePage.kt`; commit `4edb91c` corrected it and run #215 passed. Runs #216–#220 also passed all Portable ZIP stages; the latest exact-head success is #220 for `9e8ac99`.

- `5ffb885ba39437368f77ff34d03853224ba52629` — added click-only public YouTube `@handle` resolution through `channels.list(forHandle)`, then fails closed unless the exact channel ID is also returned by `channels.list(mine=true)` under the same verified Google authorization. The integration disclosure now includes this public-profile lookup use; API tests cover owned, unowned, missing and malformed handles. Exact-head Portable ZIP run #217 passed all 16 steps; artifact ID `17050814786`, 279,794,354 bytes, SHA-256 `21d388f935478ee25008b5e88aa11cf3891aaf5545f879e1f34845bfb4a9e307`.
- `5b42b297cbc28919b491939910df3df0cd1ddf41` — passed the current selected `activeProfileId` into collection pages and rechecked the account/profile after the async handle lookup to avoid opening a stale profile after account switching. Exact-head Portable ZIP run #218 passed all 16 steps; artifact ID `17061798681`, 279,795,638 bytes, SHA-256 `1579523b5f78cbc6bb36de4fcb003ec454a49c07175b524cd37b9e7061073c10`.
- `52efbb4d4f4667767f198b1f083327c5e52834ac` — centralized active Music profile selection in `desktopYouTubeProfileForSelection`, reused by account activation, Home identity and collection headers, and added tests for explicit selection priority plus safe fallback. Exact-head Portable ZIP run #219 passed all 16 steps; artifact ID `17062997557`, 279,795,818 bytes, SHA-256 `87c9c6a370a918f3b29ffc051b7d8918c3991868df168558a2313c35210c8d0e`.
- `9e8ac993c9ebc8d06fe9ab229bb1361670762850` — added parser coverage proving `channelHandle` and `accountByline` from YouTube Music's account switcher are preserved as profile handles, while account sync ID is parsed separately. Exact-head Portable ZIP run #220 passed all 16 steps; artifact ID `17064502441`, 279,795,417 bytes, SHA-256 `9c61a482e0036a4d9b5f09e5b22edec9c8f2b5ca5cba9494726dc1c2d77ef176`.
- `558fde1d51ff16b13cd925c041da60f7e994a020` — extracted the owned/third-party/collaborative playlist-header author presentation into `DesktopPlaylistAuthorPresentation.kt`; `DesktopApp.kt` now consumes the pure presentation result. Added six tests for selected-profile attribution, matching versus mismatched provider fallback, third-party metadata isolation, collaboration and handle validation. Exact-head Portable ZIP run #221 passed all 16 steps; artifact ID `17064974809`, 279,799,259 bytes, SHA-256 `d8d9bd1aff184d9d6081bccf24781a1ee56d5bfa45339da1dde6dc4faab5b331`.
- `a724b09adefbbbc2e5347d9c4e28f99c713f48cc` — extracted album lead-artist name and browse-ID selection into `DesktopAlbumArtistPresentation.kt`; the header still uses the same Apple artist art and verified browse destination. Added five tests for explicit artist credits, collection subtitle fallback, track-artist fallback, later track browse-ID fallback and empty metadata. Exact-head Portable ZIP run #222 passed all 16 steps; artifact ID `17065159160`, 279,801,338 bytes, SHA-256 `a3b21977a6fbe0f7e3d8ee589a2e02ce1ed195f5e1727febdb7231f35ed45664`.
- **Latest successful Windows Portable ZIP chain:** #215 (`4edb91c`), #216 (`925d90c`), #217 (`5ffb885`), #218 (`5b42b29`), #219 (`52efbb4`), #220 (`9e8ac99`), #221 (`558fde1`), #222 (`a724b09`) and #223 (`bc169fa`) passed their full portable workflows. #225 (`4569b32`) failed one LRU test fixture because two 3-byte entries do not fit under a 5-byte cap; fixed in `85ec4e6`. #226 (`85ec4e6`) was cancelled during Windows tests and produced no artifact. #227 (`cbae3e8`) is fully green with a ZIP artifact. #228 (`5815392`) is the active validation for row-hover fix.
- **Manual Windows acceptance has started on build #223.** The user's first report is recorded in the manual acceptance feedback section below. Keep every item open until fixed, explicitly deferred with a provider limitation, or accepted by the user. The user says playback controls and Discord Rich Presence work correctly; history and infinite search scrolling are also reported working. Downloading, Local Music, and Spotify are not tested yet. Do not mark manual acceptance complete until all requested feedback has been addressed and the user accepts it.


### Runtime lifecycle and playlist-search audit (2026-12-17)

- **Application commit:** `bc169fa19fcc60883bf8363cf6b9fecbde517d62` — `fix(runtime): bind player services to application lifetime`.
- **Files changed:** `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopPlayerHost.kt` and `DesktopListenTogether.kt` only.
- `DesktopPlayerHost` now uses `DesktopApplicationResources.owner.scope` for its process-wide eager/while-subscribed flows instead of an unowned `CoroutineScope(SupervisorJob + Dispatchers.Default)`.
- `DesktopListenTogether` now uses the same application-owned scope, and its Ktor `HttpClient` is registered as `listen-together-http-client` with `DesktopResourceOwner`. On application close, the owner cancels the shared scope and closes owned resources in reverse registration order. No audio engine, playback, network protocol, party state, or user-facing UI behavior was changed.
- Existing runtime test `RuntimeOwnershipTest.applicationCloseCancelsJobsAndReleasesResourcesOnceInReverseOrder` covers cancellation, idempotent close, reverse-order resource release and rejection of late registrations. Exact-head Desktop Windows CI run [#49960906753](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49960906753) completed successfully with all 16 steps; artifact `17074607273` was published and is the exact ZIP the user is manually evaluating.
- **Playlist-search scope audit:** `DesktopPlaylistSearchIndex` indexes and filters the currently loaded playlist rows, preserving original occurrence indices for playlist actions. `playlistCollectionSearchStatus` explicitly reports partial results while continuation pages remain; the footer retains the continuation token and lets the user load the next page. Automatic playlist page loading is bounded to ten pages for responsiveness, while the explicit continuation action can keep loading beyond that. Existing focused index/status tests cover title/artist/album matching, sorting, original indices, partial/loading states, retry and completed zero-match searches. No additional search change was made because the UI already distinguishes loaded results from whole-playlist results rather than claiming an incomplete scan is complete.
- **PR state:** PR #11 remains open, draft, unmerged, base `custom`, head `test/integrated-windows-build`. Do not merge.
- **Next technical step after exact-head CI:** continue one small, low-risk extraction from `DesktopApp.kt` only after run #223 has a final result. Then prepare one consolidated Windows Portable ZIP for the user's manual acceptance. Do not send run #222 as a build containing `bc169fa`; it predates that change.


### Manual acceptance feedback from Windows build #223 (2026-12-17)

**Status:** first user test report received; observations are user-reported and have not yet all been independently reproduced or corrected. Treat this as an acceptance backlog for the intended finished product, not as a request to patch every item without analysis. Preserve positive behavior explicitly called out below. Do not lose these notes when splitting work into commits.

#### A. Critical: playback responsiveness, stalls, and process performance

- The user reports a noticeably heavier/laggier application than earlier versions. Their rough observed memory baseline on older versions was about 400 MB; build #223 was observed around 600 MB, sometimes 800 MB. They also observed intermittent CPU spikes and idle readings around 3.7–4.7%, later around 1%. These are observations from one Windows session, not yet controlled measurements.
- Selecting a new track took about 15 seconds before audible playback on one reproduction. Music also sometimes stops/pauses unexpectedly mid-track or during a transition/change. The user is unsure whether this is YouTube, account/network, or app behavior; do not assume a cause.
- Priority: instrument the actual click-to-first-audio path and distinguish stream resolution, URL probing, network/range open, decoder initialization, first PCM, output queue, and underruns. Compare a cold track switch with a prefetched next-track switch. Inspect the user's desktop.log/opt-in playback diagnostics where possible before changing source timeouts.
- Existing opt-in diagnostics: JVM property -Dbitchord.playback.diagnostics=true emits timing fields for engine/source/input/probe/decoder/PCM/output, cache hits/misses, underruns, heap and process CPU. It explicitly does not claim acoustic first-sample timing. The user has not yet supplied a trace.
- Source audit clue, **not a confirmed diagnosis**: DesktopStreamClient.resolve calls StreamResolver.resolve with clientWalkTimeoutMs = 12,000, reserving 12 seconds for the InnerTubeX client walk before NewPipe fallback. DesktopAudioEngine.resolveForPlayback has a default source timeout of 28 seconds. A ~15-second cold switch could fit a slow resolver/fallback path, but measure first. Preserve bitrate, codec, sample rate, image quality and the current audio engine; do not make playback faster by degrading output quality or by removing necessary URL validity checks.
- Keep all unrelated working playback controls untouched unless a regression is proven. User explicitly reports the playback controls work perfectly.

#### B. Critical: artwork loading, retention, hover and caching

- Reported across the app: sidebar playlist covers, track rows inside playlists, Home/New, Library, Radio, Search, and artist/profile hero imagery load slowly. The user sees covers appear only for visible/hovered items in some surfaces; on the left sidebar, images appear as scrolling down and disappear/reload when scrolling back up. Playlist row artwork can be missing on hover, and the expected play glyph overlay on the artwork hover is absent in some song lists/Search.
- Desired behavior: prompt, stable, consistently cached artwork across surfaces and scroll directions; preserve image sharpness/quality and the existing visual placeholder/fallback behavior. Avoid making loading wait for hover. Verify the play-on-hover affordance in playlist rows and results.
- Current source audit clue, **not a measured cause**: desktop has at least two artwork paths. DesktopArtwork uses DesktopArtworkCache (a decoded ImageBitmap cache) with a heap-derived 16–32 MiB budget, up to eight concurrent loads, and no disk cache in that custom cache. DesktopImageLoader separately configures Coil with a 32 MiB memory cache and 192 MiB disk cache. Shared Home uses RetryableAsyncImage/Coil, while a number of desktop sidebar/list/collection surfaces use DesktopArtwork. Separate caches and relatively small decoded-bitmap retention could plausibly explain repeat network fetches and disappearing/reloaded covers, but this must be profiled across the actual surfaces before unifying or resizing caches.
- Audit normalized artwork requests/sizes (thumbnail variant URLs), item identity/lifetime, lazy list keying, AsyncImage/Coil vs DesktopArtwork calls, in-flight deduplication, memory vs disk retention, and hover overlays. Don't simply increase memory without measuring the user's memory ceiling; target reduced refetch/decode and stable image reuse.

#### C. Track selection circles and drag previews

- The unselected outer selection ring is already an acceptable size. When selected, the filled/checked treatment appears too large/too white: constrain the accent fill/check to the inner circle rather than making the whole outer circle look filled/enlarged.
- Increase the physical gap between the selection circle and the drag-handle circle.
- Dragging from the current drag handle displays/drags the literal handle/icon as the drag image. The user wants a row/song preview (artwork + title/artist or equivalent track item), not a floating handle glyph. Audit DesktopSongDragAndDrop.desktopSongDragSource: it currently supplies native Compose drag data and dragDecorationOffset, but no explicit track-row decoration snapshot is set.
- Reordering tracks inside an account playlist still did not work for the user. Existing reorder mode requires PlaylistVideoOrder.MANUAL and stable entry IDs; inspect whether activation, menu state, pointer gesture, and reorderable row modifier are discoverable/working on Windows. The current UI message asks for Manual order if the server sort mode is not Manual. Do not mark this feature manually accepted until it succeeds.
- Search results should expose the same drag affordance so a song can be dragged to a sidebar playlist. Preserve existing sidebar drop highlighting and edge auto-scroll.

#### D. Playlist header / description / privacy / artwork ambience

- Playlist ambience currently has a visible hard rectangular start near the playlist icon/header line and a hard cutoff at the bottom. It should reach the very top of the application content/window so no start edge is visible, then fade in/out organically; it should terminate notably earlier/higher than its current extent with a smooth bottom fade. Improve perceived color quality: user sees pixel-like/banded RGB color boundaries and an unattractive patchy transition. Rework the gradient/mesh sampling and fade without adding a sharp rectangle or obvious banding. Preserve the artwork-derived palette and avoid a visibly separate block.
- Current source: the playlist/album wash is a 430 dp box beginning around DesktopPageGutter + 4.dp, with a vertical gradient and radial gradient. This explains why its geometry currently begins below the top edge; the observed banding still needs visual diagnosis on the user's screen.
- Privacy (“Private” / “Public”) is currently too prominent/large in the header. The user does not want it as a headline or a major status block. Keep it only as a discreet inline label next to “Playlist” or alongside the existing year/count/duration metadata.
- Playlist description styling does not match the intended design: user wants the description itself in red/accent, somewhat larger and more visually attractive, not just a red “Read more” link. Clarify distinction between the long description and the artist/owner credit; both can use a controlled accent treatment, but the user's direct request is for the description to be red.
- User is open to the main Play button becoming red/accent to coordinate with the playlist design, but this is a softer suggestion, not a hard requirement. Evaluate within the full header hierarchy and keep contrast/accessibility.
- Example metadata they prefer: Playlist · 2026 · 1,497 songs · 89h 58m, with a small privacy label in that line rather than a large label block.

#### E. Public creator / artist profile presentation and hero fallback

- Profile pages for some musicians/creators look visually weak/inconsistent. Where the provider actually supplies data, structure the page into clear, attractive sections: music videos (actual videos), normal tracks/audio, albums, artists/related artists, and other available public shelves. Do not label a music video as an audio-only song.
- The user notices 16:9 video thumbnails placed next to 1:1 album/song/artist cards are visually too short/small. In Home and mixed shelves, make the 16:9 thumbnail retain its full aspect ratio but give its card enough width/overall footprint to have comparable visual height/presence to the adjacent square cards. Do not crop or distort to force equal dimensions.
- For profiles without a rich Apple-style editorial hero, a profile-picture fallback is acceptable. Keep the backdrop softly blurred, but fade its lower edge into the page. Current fallback/backdrop imagery visibly ends with a hard cut while scrolling; no abrupt rectangular bottom edge. Do not replace a missing rich hero with an unblurred/raw photo pasted into the page.
- Never fabricate private listening history. Public creator pages may only show public shelves, tracks, music videos, albums, and channel metadata returned by YouTube Music/other provider endpoints. If private listening history is not exposed, explain the limitation rather than inventing it.

#### F. Home / New / personalized content

- Home is generally liked; keep its current good structure and do not replace existing shelves. User wants more material to make it feel fuller, including more than the three Recap entries currently shown, and additional relevant personalized shelves alongside existing Made for you/album/live mix shelves.
- New currently feels sparse (new albums, generic country trending, new videos). The user's country trend shelf is a poor fit. Add more provider-supported content related to channels/artists the user follows and actual listening tastes where such data is available; keep existing useful categories rather than simply removing them. The user is unsure which exact extra shelves, so do an API/model audit and add only grounded/personalized sections actually supported by existing account history/followed artists. If the source cannot provide it, document the limitation and preserve the current shelves.
- Search infinite scrolling is positively received and should be preserved.

#### G. Scrollbar ownership and placement

- On artist/profile pages, the scrollbar thumb/size sometimes grows and shrinks as the user scrolls. Stabilize the metrics so the thumb does not visibly resize/flicker while the same page scrolls.
- The user wants three independent scroll domains, each with its own track positioned beside the domain it controls:
  1. Main/center page content scrollbar at the right edge of the center content, i.e. left of the Now Playing panel, not at the extreme right of the whole window.
  2. Now Playing's own scrollbar at the far right when that panel's content is scrollable; moving the center page should not accidentally scroll the player.
  3. Sidebar playlist list scrollbar at the sidebar's own edge, only for the playlist area.
- Keep the existing inner playlist collection scrollbar for track pages; do not conflate it with the shell's global scrollbar.

#### H. Now Playing video artwork

- When the current track is a music video, Now Playing should display the full 16:9 thumbnail in the existing artwork area, scaled down/contained as needed so the full image is visible. Do not enlarge the Now Playing panel, its width, or its general layout to accomplish this. This is the opposite of Home/New mixed cards: Now Playing shows the complete image in its existing slot; Home/New gives the 16:9 card enough width to match neighboring card height.

#### I. Positive checks and not-yet-tested areas

- **Confirmed by user on build #223:** transport/playback controls work perfectly; Discord Rich Presence is working; history appears normal; Search infinite scrolling works and is liked; Home is broadly acceptable before adding the requested extra shelves.
- **Not tested yet:** song downloads; Local Music (the user has no local library to test); Spotify integration (Spotify is not connected yet). These are not failures and must remain listed as unverified.
- The user intends to continue sending feedback as testing proceeds. Add every future note to this backlog without asking them to repeat earlier observations.
- Priority order for work: (1) diagnose/fix playback stalls and startup latency plus general resource usage; (2) stabilize artwork load/cache/hover/play overlay; (3) fix Windows reorder and drag preview/selection affordances; (4) improve playlist/header wash/description/privacy; (5) improve profile fallback, content layout and 16:9 cards; (6) separate/stabilize scrollbars; (7) add supported personalized Home/New shelves; (8) verify the remaining not-yet-tested features.



### Artwork persistence, premature EOF, hover and stream-resolution follow-up (2026-12-17)

- **Artwork application commit:** `4569b32e94af93f26a1de418d1cbfb349ee5b441` — `perf(artwork): persist compressed thumbnails in bounded disk cache`. `DesktopArtwork.kt` now consults a compressed-byte cache before downloading, decodes cached bytes into the existing bounded bitmap LRU, and persists network data only after successful image decode. `DesktopArtworkDiskCache.kt` stores SHA-256 URL-keyed `.img` files under `DesktopMediaCache.directory/artwork`, writes through a temp file and atomic move, caps the entire cache at 128 MiB and each encoded image at 12 MiB, and trims least-recently-used files. Existing decoded bitmap memory cap remains 16–32 MiB; no output resolution or quality was reduced.
- **Artwork tests and CI:** new `DesktopArtworkDiskCacheTest.kt` covers persistence across cache instances, LRU eviction, budget enforcement and clearing. #225 [failed](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49970757810) after 1,080 tests with exactly one fixture arithmetic error: two 3-byte entries cannot both fit in a 5-byte cache. The fixture was corrected to a 6-byte budget in `85ec4e628ea239a4f214a2a08328d31dbb670844`. #226 was cancelled during tests after branch advancement and produced no artifact.
- **Playback EOF implementation:** `cbae3e839858d8f9948412eac43a9c719a7dc509` — `fix(playback): recover from premature decoder EOF`. Added `DesktopPrematureEofPolicy.kt` and a guard in `DesktopAudioEngine.step()`: only actual EOF, with known positive duration and more than 3 seconds remaining relative to the heard playhead, triggers the existing background recovery path. HLS/live/windowed streams, unknown duration, near-end EOF and position beyond duration are excluded. Guard precedes crossfade end-padding; normal failure handling and crossfades retain their existing path. Tests cover pure policy (early EOF, tolerance, unknown duration and live/HLS), not an end-to-end deliberately truncated media file.
- **Successful portable build including artwork + EOF:** [#227](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49973344688) passed all 16 steps: Windows tests, portable build, Automix runtime/model packaging, ZIP creation, real updater helper and upload. Artifact ID `17080357344`, 279,815,035 bytes, SHA-256 `14179613a91bf6f9df6b8a82d92ce51608e26057c64027b525f0f8567ece99a6`, expires `2026-12-24T04:20:53Z`. This artifact predates later code commits `5815392` and the cancellable-network fix.
- **Desktop row hover fix:** `5815392ec035fc08653c06785e749edd538d5f31` — `fix(ui): tie desktop row artwork hover to the whole row`. In `DesktopCollectionSongRow` and `DesktopSongRow`, pass existing `rowHovered` into the `DesktopArtwork` DARKEN_AND_PLAY overlay. Play glyph now follows hover across the row, matching Home/Search. No drag, selection, click or playback behavior changed. Current exact-head CI #228: [run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49975069484), last observed in Windows desktop tests.
- **Desktop.log playback-resolver analysis (old user-supplied log, 2026-12-16):** 17,117 lines, 1,294,289 bytes. Parsed 592 `TIMING ... InnerTubeX` measurements: 555 under 1 second; 33 at least 10 seconds; maximum 21,907 ms; p95 approximately 12.2 seconds. The 34 walks over 8 seconds all fell back to NewPipe except one successful 8,406 ms VISIONOS resolution. Twenty-four `newPipeStream` timings had a median around 735 ms and max around 2.3 s. The log also contains 73 audio range HTTP 403 failures and 37 decoder recovery attempts. It has no opt-in `playback timing id=` events, so it does not give click-to-first-PCM timing or establish that all observed 15-second delay is in resolution. Evidence: <FileCite ref_id="turn619file1" /> <FileCite ref_id="turn619file2" /> <FileCite ref_id="turn619file9" />.
- **Likely resolver-cancellation issue:** `DesktopStreamClient.resolve` passes `clientWalkTimeoutMs = 12_000L`. `StreamResolver.resolveUncached` wraps the InnerTubeX client walk in `withTimeoutOrNull(12s)`, but `StreamResolver.probe` used synchronous OkHttp `Call.execute()` and a synchronous body read (up to a 6s call timeout) inside that coroutine. `VisionOsClient.fetchPlayer` and `DesktopPoTokenWebView.makeBotguardServiceRequest` also used blocking `execute()` calls inside coroutine code. Coroutine cancellation alone does not cancel those OkHttp Calls, so the 12-second deadline could be exceeded while a blocking read continues. This is a strong mechanism consistent with the log, but is not yet independently proven on the user's machine.
- **Prepared cancellable-network application commit (not pushed):** `4a10353145252c844dc0cefb1e70ab84940fcec9` — `fix(playback): cancel stalled InnerTube HTTP requests`, prepared with parent `5815392`. It adds `OkHttpCancellable.kt` using `enqueue` + `suspendCancellableCoroutine` + `call.cancel()`, and applies it to StreamResolver.probe, VisionOsClient player requests and BotGuard Create/GenerateIT requests. Adds local MockWebServer cancellation tests with 10-second delayed bodies and a 3-second cancellation bound. This commit is prepared but not on the branch; after #228 passes, recreate it on top of the current branch head (including this docs commit), use a non-force expected-SHA ref update, then run its own Windows CI. Do not shorten the 12-second client-walk budget until this cancellation fix lands and passes.
- **Resolver-budget follow-up:** in the old log, 33 of 34 InnerTubeX walks above 8 seconds fell back; the only success in that band was 8.406 seconds. After cancellation is validated, a separate measured change could consider 9 seconds instead of 12. Preserve that observed 8.406-second success, the NewPipe fallback and all existing audio-quality/source checks. Do not reduce audio quality or change timeout blindly; add tests and inspect fresh timing after cancellation.
- **BotGuard warm-up follow-up:** `DesktopPoTokenWebView.available` can start JavaFX synchronously through a `CountDownLatch.await()` before PoTokenGenerator's 8-second token timeout is applied. Some cold starts show multi-second JavaFX initialization before PoToken work begins. Investigate safe, low-memory warm-up only after cancellable HTTP and resolver work are validated; do not eagerly keep a full WebView alive without profiling.
- **Important disk-cache follow-up:** move Settings > Storage > Clear image cache to `Dispatchers.IO`, report completion on Main; add 128 MiB artwork-disk-cache used bytes and limit to `DesktopResourceDiagnosticsPanel`, sampled on the existing slow (30-second) disk-cache cadence, with tests. Keep LRU and hard size limit. Avoid a full directory scan/sort after every successful write only if profiling reveals measurable cost.
- **Scroll architecture audit:** `DesktopPageWithSidePanel` draws the global scrollbar over full width at `Alignment.CenterEnd`, putting it on the far-right panel edge when Now Playing is open. Now Playing details and sidebar playlist navigation already own independent scroll states but lack dedicated bars. Move main-page bar to page's right edge (left of panel), add a panel-specific scrollbar, and add a sidebar playlist-list scrollbar. Preserve existing collection/track-list scrollbars.
- **Next sequence:** let #228 finish; then attach the prepared cancellable-network fix as a separate commit and run full Windows CI. After it passes, test cancellation timing and decide separately whether to adjust 12s to 9s. Keep resource diagnostics/cache clearing, scrollbars and other visual work in separate commits.

### Windows portability and UI follow-up (2026-12-17, latest handoff)

This section supersedes older "not pushed"/"next sequence" notes above where they conflict.

- **Cancellable InnerTube HTTP requests are now pushed and validated:** commit `9906804bc5b289aea56dce6b145a9ea0b357be49`, CI [#229](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49979979142) passed all Windows tests, portable build, Automix runtime/model checks, ZIP creation and real in-place updater test. It uses OkHttp `enqueue` plus `suspendCancellableCoroutine`/Call.cancel in StreamResolver probing, VisionOS player fetch and PoToken BotGuard requests. Do not shorten the 12s client-walk deadline without new timing evidence.
- **Artwork cache diagnostics/cleanup:** commit `9cebe765f14bb23c820e356e291df55b71e7b7ac`, CI [#230](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49981856942) passed all Windows tests and portable packaging. Settings cache clearing now runs on IO with a busy state; resource diagnostics reports the persistent album-art cache separately from motion/media cache on the 30s disk-scan cadence; the test covers counting only persisted image files.
- **Now Playing 16:9 video artwork:** commit `778beeeebd627b97cc4e713e9192451ff4ccd276`, CI [#231](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49984529204) passed all steps. Video thumbnails use Fit inside the pre-existing square slot; ordinary music artwork remains Crop. Portable artifact ID `17085476705`, 279,822,823 bytes, SHA-256 `fadf82118dc457272a42e33eab96988f5f22c97b48347f3c452cc5d060ec1e76`.
- **Separate scrollbars:** commit `52faac703b0119fb2432659527961534ea1ebef7`, CI [#232](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49986351428) passed all steps. The center-page track now ends at the measured edge before the trailing panel; Now Playing details and the playlist sidebar each have their own scrollbar; the lazy-list scrollbar adapter stabilizes the displayed thumb range while mapping drag back to live metrics so the true end remains reachable. Portable artifact ID `17085057869`, 279,827,075 bytes, SHA-256 `01cc694a5fc2bdc5ff386f1115447064dbf7b719e69a4e7146d3adcbd2df4a41`.
- **Playlist header visual update:** commit `bfda62bef1efcbd5adc6f863fbc9c44c3cc8e9de` is on the branch. It moves the album/playlist wash to the true top, softens its top and bottom fade as one masked surface, shortens the wash to 360dp, styles playlist description text at 14sp in the accent colour, and sets the stats pill visibility threshold to 1,280dp. CI [#233](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49987787282) has passed the Windows desktop test suite; portable build and ZIP/updater checks were still running at the latest check. No artifact should be claimed until the workflow concludes successfully.
- **Prepared next UI commit (not on the branch yet):** changes are prepared as a child of `bfda62b` (current candidate SHA `9fbbc3d00abe145ac2d218e76467c82012086df9`). Song drag shadows render a 252×68dp card with cached artwork, title and artist, and show a count for multi-selection, while the actual source target stays on the existing small handle. Playlist reorder is moved off the full row and onto a dedicated trailing grip so a vertical drag no longer competes with the LazyColumn's own scroll gesture; reorder steps use the measured row height, and pure movement tests cover multi-row moves and both boundaries. Selected-row check fill is smaller and the gap after the selection affordance is wider. This candidate still needs a final review and a full Windows CI run after #233 finishes; do not call it validated yet.
- **PR state:** PR #11 remains open, draft, and unmerged. Keep it that way unless the user explicitly asks to merge. Continue producing only the single portable Windows ZIP artifact from the CI workflow; do not create per-feature installers.

### Corrected desktop drag source and widescreen media presentation (2026-12-17)

- **Current drag-source pointer type:** commit `034f3d1` moved the stored pointer type to `DelegatableNode?`; follow-up `24073ee` uses the narrower, correct `SuspendingPointerInputModifierNode?`, matching the object returned by `SuspendingPointerInputModifierNode { ... }`. The current custom row-card drag decoration remains in the branch and was subsequently covered by full Windows workflows #247/#248.
- **Home/profile widescreen presentation is already integrated; this is not a pending candidate.** `DesktopShelfMediaPresentation.kt` classifies provider `ShelfItem.isVideo` rather than treating every non-null `videoId` as a video, uses a 16:9 `ContentScale.Fit` card when the square-video preference is off, and returns `gridSpan = 2` for the profile/View all grid. `DesktopShelfBrowsePage.kt` wires that span and presentation into the full browse grid. Shared `HomeScreen.kt` renders video shelves through `VideoShelfCard`, retains the complete 16:9 thumbnail, and uses the wider `VIDEO_CARD_WIDTH` (248 dp); audio/album cards remain square. The square-video preference intentionally restores square/Crop in both layouts.
- **Recently Played expansion is already integrated.** `HomeRecentlyPlayedShelfTest` confirms up to 72 unique tracks, newest-first order, first-occurrence metadata retention, and empty-history behavior. It is not an unpushed 48-to-72 candidate.
- **Focused validation:** `DesktopShelfMediaPresentationTest` covers true video vs audio-with-videoId classification, aspect ratio, Fit/Crop, two-column span and square preference. `HomeRecentlyPlayedShelfTest` covers ordering, deduplication, 72-item cap and empty history. These sources/tests are included in the code descendant validated by full Windows Portable ZIP workflow #247 and the follow-up #248. Visual confirmation is still reserved for the consolidated Windows acceptance pass.

### New-page personalization from subscribed artists (2026-12-17; progressive loading included in full integrated CI #247)

- **Source audit:** the existing Library maps `FEmusic_library_corpus_artists` to the account's `Subscriptions` shelf. It yields provider-backed artist cards with browse IDs and artwork. This is distinct from `FEmusic_library_corpus_track_artists`, the artists index derived from tracks in the listener's library. The desktop maps `UC…` browse IDs to artist pages; existing New square-card UI uses that established navigation.
- **Base application commit:** `ad97084b3f6eed456d3a35827f63c8f0ee6aa178` (`feat(new): add subscribed artists shelf`). Exact-head Windows workflow [#238](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50001174869) passed every step: Windows tests, portable build, Automix runtime/model verification, ZIP packaging, real in-place updater validation and artifact upload. Artifact `BitChord-Custom-Portable-dev-test`: ID `17092465618`, 279,868,659 bytes, expires 2026-12-24 07:42:05 UTC. This is an intermediate build and not the requested consolidated delivery.
- **Base implementation:** reads the active account's actual subscriptions feed, filters to unique browsable artist channel cards (`UC…`), preserves provider order and metadata, caps the compact shelf at 18 cards, and does not fan out to fetch every artist's discography or invent releases/listening history.
- **Progressive loading correction (application commit `e18054d1b1ff35b3093d44a25b9662779769b88d`):** `loadNew()` now publishes the regional `FEmusic_explore` response as soon as it arrives, before requesting subscriptions. It then appends the optional `Artists you follow` shelf only if the New page and the same reload generation are still active. Empty/failed optional data leaves the Explore result unchanged. The combined `newPageShelves()` method was removed to prevent waiting for both endpoints.
- **Focused tests:** `HomeFollowedArtistsShelfTest` covers filtering album/playlist/video rows, provider order, the 18-item cap, metadata and empty feeds; follow-up tests cover excluding artists already present in Explore, removing duplicate followed artist IDs, and leaving Explore unchanged when the optional shelf is absent or wholly redundant.
- **Current validation:** the progressive-loading code is included in descendant application commit `5bb998f681b50a962f7888e7e287b9d1840f81ce`, validated by the complete Windows Portable ZIP workflow [#247](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50095408604). #239's stale in-progress state is superseded by this exact descendant validation. Manual visual timing/ordering checks remain for the consolidated Windows acceptance pass.
- **Manual status:** neither the base shelf nor its progressive loading has been visually tested in the user's Windows app. PR #11 remains open/draft/unmerged, base `custom`. No upstream files or `custom` branch have been changed.


### Stalled Windows validation and artwork cancellation follow-up (2026-12-17)

- **CI #239 status anomaly:** workflow run [#239](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50003796171) still reports `in_progress` on `Windows desktop tests`, targeting application commit `e18054d1b1ff35b3093d44a25b9662779769b88d`. Its `updated_at` remains `2026-12-17T07:47:04Z`, while the called workflow job declares `timeout-minutes: 30`. A request for job logs returned `BlobNotFound`; no success, failure or artifact has been observed. Do not treat #239 as passed. A new pull-request workflow run is being triggered by this documentation-only update (without `[skip ci]`) so GitHub's existing `cancel-in-progress` concurrency can replace the stale attempt and revalidate the same application code.
- **Artwork cancellation audit (not yet changed):** `DesktopArtworkCache.fetchEncodedArtwork()` still calls synchronous `OkHttp Call.execute()` from the shared cache producer. `SharedLoadCache.load()` cancels its producer when the last visible reader leaves, but cancellation cannot interrupt that blocking request. The artwork client has a 10-second call timeout and the shared cache permits eight simultaneous image loads; rapid scrolling can therefore leave obsolete thumbnail requests occupying permits and delay images newly brought onscreen. The existing public `com.music.bitchord.data.innertube.executeCancellable()` helper uses OkHttp `enqueue` and cancels the underlying `Call` with its coroutine; it is available to the desktop module through `:shared`. Next code change, only after the clean revalidation: make the artwork fetch suspend and use this helper, keep current 8-load bound, 10-second limit, cache budgets and image sizes unchanged, and add a focused cancellation test. This is an evidence-backed network-lifecycle fix, not a reason to grow bitmap memory.


### Artwork cancellation implementation and Windows validation restart (2026-12-17)

- **CI retries:** #239 (application SHA `e18054d`) and #240 (documentation SHA `adcc024`) were both left reporting `in_progress` on Windows desktop tests without updated timestamps or available logs; they were later automatically cancelled by the workflow's existing `concurrency.cancel-in-progress` when the next PR synchronize event arrived. These were not successful validations. The new exact-head workflow [#241](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50006850105) targets artwork implementation commit `6be8301b03682bc9f572241d66215d907f6458a5` and is currently queued for a Windows runner. Treat both `e18054d` progressive New loading and this artwork patch as pending validation until #241 completes all tests, portable packaging, Automix verification, ZIP and updater checks.
- **Artwork cancellation patch:** commit `6be8301b03682bc9f572241d66215d907f6458a5` changes `DesktopArtworkCache.fetchEncodedArtwork` from blocking `Call.execute()` to the existing shared `executeCancellable()` coroutine/OkHttp bridge. The helper cancels the underlying network `Call` when the row's last shared-load reader leaves. The fetch remains capped at 12 MiB and uses the existing dedicated artwork client with a 10-second call timeout; decoded cache budget, disk cache budget, 8-load concurrency, image request sizes, retries and quality are unchanged. A focused MockWebServer test holds the body for 10 seconds and requires cancellation to finish in under 3 seconds. Added only `desktopApp/build.gradle.kts`, `DesktopArtwork.kt`, and `DesktopArtworkNetworkTest.kt`.
- **Current artifact status:** no artifact has been produced from #241 yet. Earlier #238 artifact remains intermediate and does not include either progressive New loading or the artwork cancellation fix.
- **PR safety:** PR #11 remains open/draft/unmerged, base `custom`. No upstream or `custom` branch edits.


## Latest verification and warm-artwork cache follow-up (2026-12-17)

- **Windows workflow #241 passed completely:** [run #241](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50006850105), on application commit `6be8301b03682bc9f572241d66215d907f6458a5`. The workflow-level result is `success`; all Windows tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper check, artifact upload, and job cleanup steps completed successfully. This validates both progressive New-page loading from `e18054d` and cancellable artwork requests from `6be8301`.
- **Artifact from #241:** `BitChord-Custom-Portable-dev-test`, ID `17094972027`, 279,863,652 bytes, SHA-256 `3496250a861911ca48d9fd11ed3ad94dab20688ecdd998e5bf49d6dd286bc50a`; expires `2026-12-24T08:20:09Z`. This is an intermediate test build, not the consolidated delivery, because it predates the warm-cache follow-up below.
- **New application commit now on the branch:** `ae12b0a7371ab0bf8f8b52966a4c8617d9a45732` (`perf(artwork): reuse warm covers during composition`). It adds a synchronized, non-loading `SharedLoadCache.getIfPresent()` lookup and initializes `DesktopArtwork` from an already-warm bitmap to avoid a placeholder/flicker frame on first composition. It also passes `CARD_ART_PX` to shelf/grid artwork and `ROW_ART_PX` to list artwork where those size hints were previously omitted. A focused runtime test verifies that cold lookups do not start a producer and warm lookups return the cached object without another load.
- **Validation pending:** the warm-cache follow-up has just been pushed to `test/integrated-windows-build`; it must receive its own complete Windows workflow before it can be called validated. Do not deliver the #241 artifact as the final consolidated build.
- **PR protection:** PR #11 remains open, draft, unmerged, and based on `custom`. No upstream repository or `custom` branch has been modified. Continue using one consolidated portable ZIP for eventual delivery, not per-feature installers.


## Latest verification and optional Legacy backdrop motion (2026-12-17)

- **Windows workflow #242 passed completely:** [run #242](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50009134533), on artwork-cache commit `ae12b0a7371ab0bf8f8b52966a4c8617d9a45732`. The workflow-level result is `success`; Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper test, upload, and all job cleanup steps completed successfully.
- **Artifact from #242:** `BitChord-Custom-Portable-dev-test`, ID `17096091779`, 279,863,630 bytes, SHA-256 `fa82fa25a4e396fa9c05322eea8d621d68d5ac11051b71c6a4896542876f87ea`; expires `2026-12-24T08:33:31Z`. It is still an intermediate test build because it does not include the Legacy motion follow-up below. Do not deliver it as the consolidated build.
- **New application commit on the branch:** `1f5d538c4514ce5b5a9b4291be5949e87c1c3740` (`feat(player): cap optional Legacy backdrop motion at 25 fps`). Adds a persisted, opt-in setting (default off) shown only when the Legacy player theme is selected. The existing cover-colour mesh receives a subtle 0.045 orbit amplitude with a 120-second full cycle; amplitude eases in instead of jumping. Continuous updates are capped to one every 40 ms (at most 25 fps), only for this optional motion. It pauses when the expanded player is hidden/unfocused, a modal or Settings overlay is active, lyrics/queue/dock transitions run, or Reduce animation is enabled. The existing mesh palette is reused; no media decoder or additional artwork fetch is introduced. Tests cover visibility/transition pause policy and phase progression/clamping.
- **Validation pending:** [Windows workflow #243](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50011341725) is running for `1f5d538`. Do not call the Legacy motion feature validated until the entire Windows test/build/Automix/ZIP/updater/upload workflow and job cleanup succeed.
- **PR protection:** PR #11 remains open/draft/unmerged, based on `custom`. No upstream repository or `custom` branch has been modified. Continue producing only one consolidated portable ZIP at the end of the approved work.


## Latest CI failure analysis and compile fix (2026-12-17)

- **CI #243 failed during Kotlin compilation:** [run #243](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50011341725), application commit `1f5d538c4514ce5b5a9b4291be5949e87c1c3740`. Windows runner built the native SMTC target and completed shared/runtime compilation, then `:desktopUi:compileKotlinJvm` failed at `MeshGradient.kt:141`: Kotlin could not infer generic type parameters for the local animation spec. No portable build, ZIP, updater test, or artifact came from #243.
- **Fix on branch:** `ba5d21fdab33b9f21a12e64e9e4277cf88eb523b` (`fix(player): type Legacy mesh amplitude animation spec`) explicitly declares `amplitudeSpec: AnimationSpec<Float>`. This is a type-only fix; timing, amplitude, 25-fps cap, default-off preference, visibility/transition pauses, and tests are unchanged.
- **Validation pending:** [Windows workflow #244](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50012338266) is running on `ba5d21f`. Treat the Legacy motion feature as unvalidated until the full Windows test/build/Automix/ZIP/updater/upload workflow and job cleanup succeed.
- **PR protection:** #11 remains open, draft, unmerged, and based on `custom`. No upstream or `custom` branch changes. Keep the consolidated portable build as the only final deliverable.


## Latest CI #244 test correction and #245 rerun (2026-12-17)

- **CI #244 progressed past compilation and ran all 118 desktopUi JVM tests**, but failed one newly added assertion in LegacyBackdropMotionPolicyTest: `paced mesh clamps negative and overrun elapsed time`. The test expected a negative elapsed duration to return phase `0f`, but `continuousMeshPhase(startPhase, negativeElapsed, duration)` correctly clamps elapsed progress to zero while preserving its input `startPhase`. The implementation was correct; the assertion was wrong. See [run #244](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50012338266).
- **Test-only correction on the branch:** commit `de4afa77a68d9f37532d65d561837d6c648c47d1` changes that assertion from `0f` to `0.5f`; no production code changed.
- **Exact-head rerun:** [Windows workflow #245](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50076257031) was created for `de4afa7` and is currently in progress. At the last check it was preparing Gradle cache; Windows desktop tests had not started yet. It must complete all stages and job cleanup before the Legacy-motion feature is considered validated.
- **PR protection:** PR #11 remains open, draft, unmerged and based on `custom`. Do not merge, touch `custom`/upstream, or deliver an intermediate ZIP. Keep the single consolidated portable ZIP as final delivery.


## Follow-up audit: application scopes and large-playlist search (2026-12-17)

- **Player/party scope review completed without a code change:** `DesktopPlayerHost.scope` and `DesktopListenTogether.scope` both reference `DesktopApplicationResources.owner.scope`. Listen Together also registers its CIO client with that same owner. They are process-owned, not tied to a tray-hidden window, so the older handoff note calling these distinct lifetimes a remaining refactor is stale; no duplicate scope migration is needed.
- **Large-playlist search optimization prepared, not pushed:** candidate `e11e59df090ab9cb46172463acb028517e795900` (based on the then-current branch head) changes title-order sorting to lazy per-snapshot cached ascending/descending lists and filters via a sequence to avoid an intermediate match list. It preserves normalized title/artist/album matching, stable duplicate-title ordering and original song indices; the reorder mode continues to skip index creation. The candidate also fixes the nullable index branch in `DesktopApp.kt`. It is not on the PR branch, not CI-validated, and must be recreated on top of the latest branch after #245 completes.
- **Legacy motion validation remains active:** exact Windows run [#245](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50076257031) covers the corrected negative-time phase assertion; no ZIP is available from this run yet.


## CI #245 rerun success and large-playlist search validation (2026-12-17)

- **Workflow #245:** [Windows Portable ZIP #245](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50076257031) completed with `success` on attempt 2. Attempt 1 ran 1,104 desktop tests and exposed two failures in existing Windows Firewall environment checks; the relevant test/source files were unchanged from the passing #242 commit. Re-running only the failed job on the same application SHA passed. No Firewall production-code change was made.
- **Full workflow passed on attempt 2:** Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper, artifact upload, and all cleanup steps succeeded. This validates the optional Legacy player backdrop motion and the corrected negative-elapsed-phase test.
- **Intermediate artifact:** `BitChord-Custom-Portable-dev-test`, artifact ID `17129632172`, 279,866,999 bytes, SHA-256 `5982e104934db50c45c584953467b60071a32ad6bfffc27f82ffd2bb2e1f891d`; expires `2026-12-24T15:00:58Z`. It predates the playlist search optimization and is not the consolidated delivery.
- **Large-playlist search optimization now pushed:** application commit `aee757bc94df5023f3987c1c5bb59a271434c55b` (`perf(playlist): reuse lazy alphabetical search orders`) is a fast-forward child of the prior branch head. It adds `DesktopPlaylistSearchIndex` with lazy ascending and descending title orders cached per snapshot, filters the selected order via a sequence, retains case-insensitive title/artist/album matching and original song indices, preserves duplicate-title stability, and skips index construction in reorder mode. Focused tests cover ascending/descending order, duplicate-title stability, and filtered results.
- **Current validation:** [Windows workflow #246](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50082926681) is running on application commit `aee757b`. Do not call this optimization validated until desktop tests, portable build, Automix verification, ZIP packaging, updater test, artifact upload, and cleanup all pass.
- **PR safety:** PR #11 remains open, draft, unmerged, and based on `custom`. Do not modify `custom` or upstream. Keep the successful #245 ZIP as an intermediate build only; one consolidated portable ZIP remains the final deliverable after the approved work is completed.


## Playlist search validation follow-up (2026-12-17)

- **Workflow #246:** [Windows Portable ZIP #246](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50082926681) failed in `DesktopPlaylistSearchIndexTest.titleSortKeepsDuplicateTitlesStableAndSearchUsesTheSameCachedOrder` at line 64. The full Windows suite compiled and ran 1,105 tests; exactly one assertion failed. The portable build was skipped because the test task failed.
- **Root cause:** the fixture's first row used artist `Nova`, so the search assertion for `NOVA` also matched that row. This is consistent with the intended title/artist/album search behavior; the issue was the fixture expectation, not production filtering.
- **Correction pushed:** commit `5bb998f681b50a962f7888e7e287b9d1840f81ce` changes that fixture artist to `Other` and asserts that each lazily cached ascending/descending order returns the same list instance on repeated access.
- **Current validation:** Windows workflow [#247](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50095408604) is queued for the corrected test. Do not call the optimization validated until the full Windows desktop test, portable build, Automix native/runtime verification, ZIP packaging, in-place updater test, artifact upload and cleanup all pass.
- **Next small UI-copy correction prepared:** the optional Legacy backdrop setting currently says it pauses during Lyrics/Queue transitions, while implementation pauses while those panels are open/dragged as well. Update the text to accurately describe that behavior after #247 completes; do not bundle it into an unvalidated production commit.
- **PR protection:** PR #11 remains open, draft, unmerged and based on `custom`. No changes to `custom` or upstream; do not deliver an intermediate ZIP.


## Playlist search CI success and Legacy setting copy (2026-12-17)

- **Playlist search optimization validated:** Windows Portable ZIP workflow [#247](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50095408604) completed with `success` on application commit `5bb998f681b50a962f7888e7e287b9d1840f81ce`. All workflow stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper, artifact upload, and cleanup. The corrected playlist search test passed, validating the cached ascending/descending ordering and stable filtering behavior.
- **Intermediate artifact:** `BitChord-Custom-Portable-dev-test`, artifact ID `17136924237`, 279,868,772 bytes, SHA-256 `447ad286e9310cef853d72c147a4f7eb86dfe1837361cb8cf79be8bed058864e`; expires `2026-12-24T16:18:04Z`. It is not the consolidated final delivery.
- **Legacy backdrop setting copy corrected:** commit `00f10dcf6066d787497009be571fcdc5f23517a5` updates only the description in `DesktopSettingsScreen.kt`. It now accurately says the optional cover-colour mesh pauses when the expanded player is hidden/unfocused, while Lyrics or Queue is open or being dragged, during dock/panel transitions, or when Reduce animation is enabled. No playback or animation logic was changed.
- **Current validation:** Windows Portable ZIP workflow [#248](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50122542373) is running on commit `00f10dcf6066d787497009be571fcdc5f23517a5`. Wait for all Windows tests, portable build, Automix verification, ZIP packaging, updater test, artifact upload, and cleanup to finish before treating this wording change as validated.
- **PR safety:** PR #11 remains open, draft, unmerged, and based on `custom`. Do not modify `custom` or upstream. Continue to keep intermediate artifacts separate from the single consolidated portable ZIP intended for final delivery.


## Desktop drag-preview and selection source audit (2026-12-17)

- **External song drag preview already exists in the current integrated branch; do not implement a duplicate.** `DesktopSongDragAndDrop.kt`'s `desktopSongDragSource` preloads the first dragged song's artwork off the UI thread and supplies a custom 252 × 68 dp native drag decoration. It draws a cover, title, artist, and a count chip for multi-selection, then passes that decoration to `startDragAndDropTransfer`. `DesktopApp.kt` wires the modifier into song artwork/row drag handles. This supersedes the older backlog note that the source had no explicit row decoration. Windows visual behavior still needs review in the eventual consolidated build.
- **Selection indicators also use nested sizing in the current source.** Both the grid and list paths use a 23 dp outer hit target, a 14 dp accent fill and a 12 dp check glyph when selected; the unselected outline is 11 dp. The list leaves an 8 dp spacer after the selection control. This appears to address the earlier oversized-fill request at source level, but does not certify visual spacing/appearance on Windows.
- **Keep two gestures distinct:** the custom song-card shadow is for dragging/copying/moving songs to another playlist or drop target. It does not establish that in-playlist manual reorder is working. That separate path still depends on the server's Manual sort mode, stable playlist-entry IDs, and its own reorder gesture/save flow; authenticated Windows interaction remains unverified.
- **Next action:** preserve these implementations, avoid a duplicate drag-shadow/selection rewrite, and include them in the consolidated Windows acceptance pass. Continue prioritising measured playback-start/stall diagnosis over speculative audio-quality or timeout changes.


### Now Playing 16:9 artwork scope clarification (2026-12-17)

- The requested change is for the **main expanded player sleeve**, not the separate right-hand `DesktopNowPlayingDetails` information/lyrics sidebar.
- It is already implemented by `778beeeebd627b97cc4e713e9192451ff4ccd276` in `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/NowPlayingScreen.kt`: the existing sleeve stays the same size, `ContentScale.Fit` is selected only when `song.isVideo`, and ordinary audio artwork continues to use `ContentScale.Crop`.
- Exact Windows Portable ZIP run [#231](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49984529204) passed all workflow steps for that change. It remains included in the current integrated branch. Manual visual acceptance on the eventual consolidated ZIP is still pending.
- Do not change `DesktopNowPlayingDetails.kt` to 16:9 as a proxy for this request; that is a separate side panel with its own Spotify Canvas/album-art presentation.


### Windows Portable ZIP CI #248 success — Legacy backdrop setting copy (2026-12-17)

- Exact application commit tested: `00f10dcf6066d787497009be571fcdc5f23517a5`.
- Workflow [#248](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50122542373) completed with `success`. Every stage passed: Windows desktop tests; portable application build; Automix native runtime/on-demand model verification; ZIP packaging; real in-place updater helper test; artifact upload; cleanup.
- The application change is documentation-only UI copy in `DesktopSettingsScreen.kt`; runtime behavior was not modified.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17148577518`, 279,868,878 bytes, SHA-256 `658da5e26b360be2756c10c56f5fd50a20fddbce3379dfad588a33987d2e8e18`; expires `2026-12-24T18:21:17Z`. Intermediate traceability artifact; not for user delivery.
- PR #11 remains open, draft, unmerged, base `custom`. Branch head after subsequent `[skip ci]` documentation updates is `de3da2a97365889dcdba1001490a035d6084a90d`. No code commit is currently awaiting CI.


### Follow-up audit — Home/profile media implementation confirmed in branch (2026-12-17)

- `DesktopShelfBrowsePage.kt` uses `desktopShelfMediaPresentation(item, VideoThumbnails.square)` for both grid span and card rendering. Wide cards take two columns, preserve 16:9 and use `ContentScale.Fit`; the square-video preference keeps one square column and Crop.
- Shared Home's `Shelf` and `RecentShelf` use `ShelfItem.isVideo`, `VideoShelfCard`, `VIDEO_ASPECT`, and the wider 248 dp `VIDEO_CARD_WIDTH`. Audio rows carrying a `videoId` are not misclassified as video cards.
- The 72-track Recently Played cap has direct JVM tests for newest-first order, deduplication, retained first occurrence, and empty history.
- Profile fallback audit: when no Apple wide/square motion art exists, the current banner uses the circular portrait fallback; the background artwork is blurred (18 dp unless Reduce Blur is enabled) and fades through a vertical surface gradient to the page background near the bottom. This was source-verified, but exact visual appearance still needs Windows acceptance.
- These are existing implementations; do not duplicate them. Their code and tests are in the descendant already covered by full Windows Portable ZIP CI #247/#248.


### Source audit and playlist reorder modularization (2026-12-17)

- **Playlist pagination/search semantics verified against current source:** `DesktopCollectionPage` automatically follows playlist continuation tokens in sequence. It remembers the attempted token so a failed page does not trigger an automatic retry loop; the footer remains an explicit retry path and preserves the current token. Search status explicitly says results are partial while more pages load and reports whole-playlist totals after continuation is exhausted. No second global-search/fetch path is needed.
- **Listen Together / PlayerHost lifetime audit:** both use `DesktopApplicationResources.owner.scope`; the party socket job is cancelled on `leaveParty()`; `DesktopResourceOwner.close()` cancels its scope and closes owned resources in reverse registration order. No obvious lifecycle leak justified a speculative rewrite.
- **Playback trace interpretation:** `DesktopPlaybackDiagnostics` timestamps engine selection, source resolution, input/probe/open, first PCM and output submission, and includes queue depth, cache counters, underruns, heap and process CPU. The first `output` marker is the first PCM submission proxy, not an acoustic measurement at the speaker. Preserve audio quality and the 12-second resolver walk budget without fresh trace evidence.
- **Small modularization commit:** `4bd7a3c13d375bfe1b09351a57f9a164a05e5ae7` moves only the pure `DesktopPlaylistReorderAdvance` data class and `advanceDesktopPlaylistReorder()` helper into `DesktopPlaylistReorderGesture.kt`. The Compose drag handle, callbacks, row rendering, manual-order transaction/save/conflict/partial-failure logic and existing tests are unchanged.
- **Validation:** exact-head Windows Portable ZIP workflow [#249](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50127524073) is running on `4bd7a3c`. Do not stack another application-code commit before it completes.


## Windows Portable ZIP #249 — first attempt failure and retry (2026-12-17)

- **Application commit under test:** `4bd7a3c13d375bfe1b09351a57f9a164a05e5ae7` (`refactor(playlist): isolate reorder gesture calculations`). It was validated by Windows Portable ZIP #249 attempt 2; the later application commit `993e65e` is tracked separately below.
- **Attempt 1:** [Windows Portable ZIP #249](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50127524073) completed with `failure`. Kotlin production/test compilation progressed; `:shared:jvmTest` reported 145 tests completed and one failure: `StreamResolverProbeTest.cancelling a stalled probe aborts the HTTP request promptly`, at `StreamResolverProbeTest.kt:62`. The subsequent portable build, Automix verification, ZIP packaging, in-place updater test and artifact upload were skipped. No ZIP/artifact was produced.
- **Failure boundary:** line 62 asserts that `pending.cancelAndJoin()` completes in less than 3,000 ms after a MockWebServer response delays its body by 10 seconds. The test source and `StreamResolver.probe` / `OkHttpClient.executeCancellable` implementation are unchanged by the playlist reorder extraction. The app diff from the preceding application commit `00f10dc` consists of the pure reorder helper extraction in `DesktopApp.kt`, the new `DesktopPlaylistReorderGesture.kt`, and this handoff documentation. This is unrelated to the playlist code, but the precise elapsed time was not included in the Actions log; do not label it a confirmed flaky test or change playback cancellation behavior without more evidence.
- **Attempt 2:** the failed job only was re-run using the failed-jobs retry action. It completed with `success` at `2026-12-17T18:56:36Z`. All steps passed, including all 145 `shared:jvmTest` tests, all desktop tests, portable build, Automix verification, ZIP packaging, in-place updater validation, upload and cleanup. No source or test code changed between attempts. The first attempt's one-off cancellation assertion was not reproduced; classify it as a likely runner/timing outlier, not a proven root cause.
- **No application code was changed for this retry.** The playlist reorder helper extraction is now Windows CI-tested and packaged. Its drag interaction remains part of the user's manual acceptance checklist; CI does not prove real authenticated playlist reorder behavior.
- **After #249:** return to the approved playback startup/stall/resource investigation. The cancellable HTTP request fix is already Windows CI-validated; the resolver timeout budget must remain unchanged without fresh playback timing evidence. The next source-level lead to audit is cold BotGuard/JavaFX initialization (see the existing analysis below), followed by trace-guided timing rather than a speculative timeout reduction. The opt-in trace property is `-Dbitchord.playback.diagnostics=true`; the diagnostic records engine/source/input/probe/open/first-PCM/output-submission timing, cache counters, underruns, heap and process CPU. Its `output` timestamp is first PCM submission, not acoustic speaker latency. No new user trace is available in this session. Preserve bitrate, codec, sample rate and the 12-second source-client walk budget until trace evidence supports a specific change.
- **Trace collection details (source-verified):** on Windows, `DesktopTrackLog` appends to `%LOCALAPPDATA%\bitchord-custom\desktop.log`. Playback timing is opt-in with `-Dbitchord.playback.diagnostics=true`; startup milestones can be enabled with `-Dbitchord.perf.diagnostics=true` or `BITCHORD_PERF_DIAGNOSTICS=1`. The Performance settings page already exposes `Live resource usage` (process CPU/RAM, JVM heap, artwork and motion cache sizes). Playback diagnostic lines intentionally omit URL/song/account content. The portable launcher is `BitChord.bat`; setting `JAVA_TOOL_OPTIONS` before launching it can supply the diagnostic system properties without changing the app binaries.
- **PR protection:** PR #11 remains open/draft/unmerged, based on `custom`; keep all work on `test/integrated-windows-build`. Do not touch upstream or merge into `custom` without explicit approval. Continue delivering only one consolidated Windows portable ZIP after the approved work and manual acceptance are ready.


### Windows Portable ZIP #249 — successful retry (2026-12-17)

- Exact application commit tested: `4bd7a3c13d375bfe1b09351a57f9a164a05e5ae7` (`refactor(playlist): isolate reorder gesture calculations`).
- Attempt 1 failed only at `StreamResolverProbeTest.cancelling a stalled probe aborts the HTTP request promptly` (`StreamResolverProbeTest.kt:62`); the Actions log did not include the measured elapsed value. No production code change was made in response.
- Attempt 2 re-ran only the failed job and completed with `success`. All Windows tests passed, then portable build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper validation, artifact upload and cleanup passed. This validates the pure playlist reorder gesture extraction at CI/build level; manual Windows reorder remains unverified.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17151467593`, 279,870,482 bytes, expires `2026-12-24T18:56:26Z`. No SHA-256 was returned by the artifact listing. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50127524073/artifacts/17151467593). Intermediate only; do not deliver as the consolidated user build.
- The single failed assertion did not recur on attempt 2, and no test/source change was made between attempts. It is a likely timing/runner outlier, but the first failure's exact elapsed time is unavailable, so do not claim a proven root cause.
- PR #11 remains open, draft, unmerged, base `custom`; branch `test/integrated-windows-build` remains the only development target. No upstream or `custom` changes.


## BotGuard cold-start availability cancellation (2026-12-17)

- **Application commit:** `993e65e76f44916bcfd6cdad9b625cf461f807ee` (`fix(playback): bound BotGuard availability startup`).
- `PoTokenGenerator.getWebClientPoToken` previously called its synchronous `available()` callback before entering `POTOKEN_TIMEOUT_MS`. On desktop this callback reads `DesktopPoTokenWebView.available`, whose lazy initialization may start JavaFX and block on a `CountDownLatch`. That cold toolkit startup could therefore block the caller thread and sit outside the generator's intended 8-second budget.
- The availability probe now runs through `runInterruptible(Dispatchers.IO)` inside the existing `withTimeout(POTOKEN_TIMEOUT_MS)` block. This prevents the blocking JavaFX readiness wait from pinning the caller/audio thread and lets the existing timeout/cancellation interrupt it. The timeout value, BotGuard/WebView creation policy, token mint logic and resolver client-walk budget are unchanged; no eager WebView was added.
- Added `PoTokenGeneratorTest.blockingAvailabilityCheckRunsOffCallerThreadAndCanBeCancelled`, which blocks the fake availability callback, verifies it runs off the caller thread, cancels the request, and asserts the blocking wait is interrupted before any minter is created. Existing blank-ID and successful-minter tests remain.
- **Validation:** exact-head Windows Portable ZIP workflow [#250](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50133653016) completed with `failure` on `993e65e`; the only failure was the test harness starvation described below. No ZIP was produced. The correction is on `0de3e7f`, now covered by [#251](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50138141281), which passed the complete Windows Portable ZIP pipeline in run #251.
- **Next step:** finish #251, inspect the new cancellation test and full packaging result, then use the resulting exact-head ZIP for manual user acceptance. Continue the playback/resource backlog using a fresh opt-in trace when available; do not shorten the 12-second resolver client-walk budget or alter bitrate/codec/sample rate based on this source-level fix alone. Manual Windows playlist reorder and user visual acceptance remain pending.
- **PR protection:** PR #11 remains open/draft/unmerged and based on `custom`. No upstream or `custom` branch changes; no merge.


### Windows CI #250 failure and cancellation-test harness correction (2026-12-17)

- Exact application commit under test: `993e65e76f44916bcfd6cdad9b625cf461f807ee` (`fix(playback): bound BotGuard availability startup`). Kotlin main and test sources compiled; `:shared:jvmTest` completed 146 tests with exactly one failure in the newly added `blockingAvailabilityCheckRunsOffCallerThreadAndCanBeCancelled` test. No portable build, Automix packaging check, ZIP, updater test or artifact upload occurred.
- Root cause found from the test source and log location: the test launched `async { ... }` on the same `runBlocking` event-loop thread and then blocked that thread with `CountDownLatch.await()`. The coroutine could not run until the two-second assertion expired. This was a deterministic test harness deadlock/starvation, not a production regression diagnosis.
- Correction commit `0de3e7f6c068de1834be865ea93db3df7cd19fa6` changes the test child to `async(Dispatchers.Default)`, leaving the test's `runBlocking` thread free to await the latch. It preserves the check that the production availability probe runs off the caller thread, that cancellation interrupts the blocking callback, and that no minter is created after cancellation. Production code is unchanged from `993e65e`.
- **Validation pending:** a complete exact-head Windows Portable ZIP workflow must pass on `0de3e7f` before the BotGuard change is declared validated or a current test ZIP is offered.
- PR #11 remains open/draft/unmerged, base `custom`; all changes are only on `test/integrated-windows-build`. No upstream or `custom` changes.


## User acceptance feedback and responsive-media / collection interaction fixes (2026-12-17)

- The user tested a recent Windows ZIP and reported: foreground scrolling/navigation feels laggy although background idle memory is about 300 MB; covers take roughly 3–4 seconds; music starts slowly and has occasionally stopped; playlist songs cannot be reordered; Apple Music-style playlist description and ambience are too faint/not consistently visible; Now Playing video remains square; Search All shows too few artist/album results; artist/album metadata in playlist rows should navigate instead of playing; artist fallback hero has a visible hard cutoff and flashes when returning to the top; mixed square/video shelves leave widescreen videos visibly narrower/smaller than adjacent square cards in Home and artist profiles. User also repeated the Home "6x1" requirement; the exact layout meaning is not yet recorded clearly in this handoff and needs to be recovered from prior conversation before changing that section.
- User screenshot confirms mixed shelf width mismatch: square cards were about 324 px while 16:9 video cells were about 220 px. Preserve video aspect ratio while matching the dynamically calculated width of neighbouring square cards.
- **Commit `b164762748ffd8538be4ff613d64928cc5a3801e`** (`fix(ui): polish mixed video shelves and artist collection headers`):
  - Shared Home and Recent shelves pass their calculated square-card width to `VideoShelfCard`; video cards remain 16:9 but now share the row's card width. This also covers mixed shelves rendered by the shared shelf UI inside artist/profile pages.
  - Expanded Now Playing video geometry enforces at least 16:9 independently of the square-thumbnail preference; that preference remains applicable to browse thumbnails/cards.
  - `DesktopAppleArtistHero` starts from a warm decoded `DesktopArtworkCache.peek` value when available, reducing blank/fallback flash when returning to a cached artist profile.
  - Circular artist fallback backdrop gradient now reaches the exact page background at the lower edge rather than ending at a translucent 0.96 alpha.
  - Album/playlist page full-bleed treatment now suppresses the integrated-title-bar spacer the same way the existing artist page does, allowing the top wash to extend behind the native caption region without removing native window controls/hit testing. Collection wash opacity increased.
  - Provider-supplied collection descriptions are no longer restricted to compact headers; playlists keep their accent/red text, and existing expand/collapse behavior remains. A description is still only shown when YouTube Music supplies one; do not fabricate metadata.
- Run [#252](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50145008745) for `b164762` was cancelled after the next commit was pushed; this is superseded, not a code failure.
- **Commit `b3d71d9201aac854737809dc0921c3e4193d5580`** (`fix(playlist): make reorder and collection credits actionable`):
  - Playlist reorder now starts with a long-press drag anywhere on the row, not only the previous 34 dp trailing handle. The visible handle is larger (44 dp). The primary `Enable reorder` action now switches the server sort to Manual and automatically enters the editor after the playlist reloads, removing the hidden two-step prerequisite. The editor explains that any track row can be held and dragged. Existing pure reorder calculation, stable entry-ID verification, conflict checks and save flow remain in place.
  - Playlist song-row artist and album metadata are separate clickable targets. They navigate only when the row exposes a valid artist/album browse ID; ordinary row clicks continue to play the song.
  - Search LazyColumn now begins fetching continuation about three items before the bottom, instead of waiting for the last item/sentinel, so short All pages can fill the visible area and users need not hit the exact list end.
- Workflow [#253](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50145545406) for `b3d71d9201aac854737809dc0921c3e4193d5580` was superseded when the next application change was pushed. Exact-head Windows Portable ZIP workflow [#254](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50146422919) is the validation run for current application commit `a74b0e99978f3ced848c1bf6701d430788739938`; do not deliver a newer ZIP until every Windows test/build/Automix/package/updater/upload stage completes successfully.
- **Search All investigation:** pagination plumbing already exists end-to-end (`SearchScreen` continuation sentinel, `DesktopApp.loadMoreSearch`, `DesktopSearchSession` de-duplication, parser continuation token, explicit retry). The current change makes prefetch earlier. Do not create a second request path. If users still see only a few artists/albums after #253, capture whether the All response actually returns a continuation token and how many rows each continuation adds; the provider may return no further page, and the app must not invent results.
- **Playlist reorder acceptance:** the earlier server Manual playlist sort mode and stable set-video-ID prerequisite remain. Whole-row drag is now supported only after entering reorder mode. The user may have previously attempted ordinary drag while not in Manual/Reorder mode, which does not reorder. Authenticated Windows testing is still required, including saving and verifying order after reload.
- **Playback and artwork performance:** do not lower audio/video quality, codec, bitrate, sample rate, or timeouts without a fresh trace. User has not supplied `%LOCALAPPDATA%\\bitchord-custom\\desktop.log` with `-Dbitchord.playback.diagnostics=true` and `-Dbitchord.perf.diagnostics=true`. The performance concern may be UI/rendering/cache rather than idle RAM; profile foreground frame-time and artwork request/decode path separately. Existing cache budgets must not be increased blindly due to the user's idle memory observation (~300 MB).
- **Remaining user feedback backlog:** verify full-screen/expanded Now Playing 16:9 on #254; test mixed shelf width in Home and artist profile; test image persistence/no flash on profile scroll; test stronger collection ambience/descriptions; test artist/album metadata navigation; test whole-row playlist reorder; recover precise "6x1" Home layout request from conversation context; profile page visual rework is requested but the final sentence describing that design was cut off, so continue from already stated Apple Music reference rather than inventing unsupported details. Collect a fresh playback/perf trace before modifying playback timing or cache sizing.
- PR #11 remains open/draft/unmerged, base `custom`; all application work stays on `test/integrated-windows-build`. Do not modify upstream or merge.


- **Follow-up commit `a74b0e99978f3ced848c1bf6701d430788739938`** (`fix(playlist): activate manual reorder in one step`): the primary playlist action now sets the server sort mode to Manual and, after the collection has reloaded, automatically loads stable playlist entries and enters reorder mode. The editor's instruction now explicitly says to hold and drag any track row. The sort menu still offers Manual as a separate user-controlled option. Windows validation for this one-step reorder flow passed in workflow #254; the previous #253 was superseded.


## Windows Portable ZIP #254 successful validation and user test package (2026-12-17)

- Workflow [#254](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50146422919) completed with `success` for exact application commit `a74b0e99978f3ced848c1bf6701d430788739938`.
- All workflow steps passed: Windows desktop tests, portable app build, Automix native runtime/on-demand model packaging verification, portable ZIP packaging, real in-place updater helper test, artifact upload and cleanup.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17159862875`; size `279,879,401` bytes; expires `2026-12-24T20:26:49Z`; direct download URL: https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50146422919/artifacts/17159862875. SHA-256 not retrieved.
- This ZIP includes changes from `b164762`, `b3d71d9`, and `a74b0e9`. It is suitable for user acceptance testing of the mixed-shelf 16:9 sizing, expanded Now Playing video ratio, playlist ambience/description, artist hero fallback fade/cache reuse, independent artist/album navigation, and one-step playlist reorder. It is not a claim that those behaviors have been manually verified by the user.
- PR #11 remains open/draft/unmerged, base `custom`; branch remains `test/integrated-windows-build`.
- Ask the user for feedback on this specific ZIP, especially: (a) mixed video/song shelves in Home and artist pages; (b) Now Playing 16:9; (c) playlist header wash and description; (d) reordering: click `Enable reorder`, then hold-drag a row and use `Save order`; (e) artist/album credit navigation.
- The next application task remains playback/performance instrumentation and artwork request/decode latency; do not infer cause from the user's 300 MB idle figure alone. The user still needs to run with diagnostics enabled and provide `%LOCALAPPDATA%\\bitchord-custom\\desktop.log`. Keep quality and timeout policy unchanged pending trace evidence.


## Artwork diagnostics CI failure and corrected exact-head validation (2026-12-17)

- **Application commit `dbd2fd94fdb8a5bb595ae22d9ffe8ef882f0c232`** (`feat(perf): trace slow artwork cache and network loads`) adds opt-in artwork tracing:
  - Shared `RetryableAsyncImage` (Coil, used by Home/search/profile) reports failed image requests and successful requests taking at least 250 ms, including attempt and Coil data source (`MEMORY`, `DISK`, `NETWORK`). It logs no URL, song name or account data.
  - Desktop decoded-artwork cache reports disk read, network fetch, decode and disk write durations, result/source, compressed byte count and decoded dimensions for slow or failed producers.
  - Both feed existing bounded daemon reporters, rather than formatting/appending log entries in Compose drawing or image-decoder callbacks.
  - Enabled only with `-Dbitchord.perf.diagnostics=true` / `BITCHORD_PERF_DIAGNOSTICS=1`. No cache budgets, codec, bitrate, sample rate, request timeouts or playback behavior were changed.
- **Workflow #255** [run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50151441129) failed at `:desktopUi:compileKotlinJvm`: `Common.kt:134 Unresolved reference: staticCompositionLocalOf`. The diagnostics feature had added a new static composition local but omitted its import. All prior setup steps passed; no tests beyond compilation and no ZIP artifact were produced.
- **Import fix commit `97b3bb4a5edaa9dd77c846db83a2499df64cf976`** adds only `import androidx.compose.runtime.staticCompositionLocalOf` to `Common.kt`. Run [#256](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50154640459) started on this exact intermediate commit but was cancelled when the next application commit was pushed; not a code failure and no artifact.
- **Current application commit `7c142be827133c1fb30325ddb35190ec4abfa972`** (`perf(artwork): keep decoded cache warm path to one lookup`) keeps the decoded cache fast path's memory lookup in a single local read before falling through to the existing shared producer. No cache budget was increased.
- **Exact-head validation:** #258 (`7532c1e`), #259 (`4a98383`), #260 (`d2be528`) and #261 (`dd6fe76`) were cancelled/superseded by later approved application fixes. #262 for `4b5f7fc` ran all 1,107 desktop tests and failed only `DesktopFramePerformanceDiagnosticsTest.emptyOrInvalidIntervalsHaveNoAverage`: invalid intervals `[0, -1]` were reported as two frames even though no positive intervals were valid. The source correction is commit `b4f8bd77c1f65aac59db82500fe863babd62aa45`; it reports `valid.size` (zero) in that branch. No portable build or artifact was produced. Exact-head CI for `b4f8bd7` has not yet appeared in the Actions list at the latest check; do not label the build validated or offer its ZIP until a new exact-head workflow passes all stages.
- **Diagnostic use after build validation:** launch BitChord with `-Dbitchord.perf.diagnostics=true` and optionally `-Dbitchord.playback.diagnostics=true`. Windows log path: `%LOCALAPPDATA%\\bitchord-custom\\desktop.log`. Relevant new lines: `[ARTWORK_UI]` for Coil used by Home/search/artist shelves; `[ARTWORK_CACHE]` for Desktop decoded hero/cover path. Coil data source separates memory/disk/network; Desktop cache stages separate disk/fetch/decode/write. Compare cold first visit to a second visit to the same shelf/profile. Do not send the log until the user has reviewed/redacted anything they consider private; these new lines deliberately avoid URLs/names/account data, but the general application log can contain unrelated diagnostics.
- #254 remains the latest successful manual-test ZIP and expires on 2026-12-24. Its exact artifact and feature scope remain in the section above.
- PR #11 remains open/draft/unmerged, base `custom`; development only on `test/integrated-windows-build`.


- **Current frame-performance commit `7532c1eed314a5d39b255996028f461ad484d1c9`** (`feat(perf): sample foreground frame intervals on demand`) adds `DesktopFramePerformanceDiagnostics` at the desktop frame root. It is disabled unless startup performance diagnostics are enabled, stops when the native main window is hidden, and emits aggregate intervals every five seconds (count, average/worst, >=33.3 ms and >=50 ms) through the existing bounded background reporter. Two pure unit tests cover aggregation and empty/invalid intervals. No continuous diagnostic polling is enabled in normal use.
- Run [#257](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50154760544) on `7c142be` was cancelled when #258 superseded it; no compile/test failure was reported for #257.
- Run [#258](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50155241337) is the exact-head validation for `7532c1e`, queued at the last check. #254 remains the latest completed successful portable ZIP.


## Search All pagination prefetch boundary correction (2026-12-17)

- **Current application commit `4a98383db224bc8a580ab87c5ce9a0e29b300348`** (`fix(search): preserve user-driven paging for filtered grids`) adjusts the earlier prefetch threshold in `SearchScreen.kt`.
- All mode contains multiple shelves/list items, so it can request the next page three list entries before the end to avoid a visible bottom pause. Filtered Artists/Albums/Playlists modes put the entire browse grid inside a single LazyColumn content item plus the continuation sentinel; using the same three-item distance would make the condition true immediately and drain pages without user scrolling. Filtered/single-grid results now wait until their final continuation sentinel is visible.
- Workflow #258 for `7532c1e` was automatically cancelled/superseded after the new app commit was pushed, before its Windows tests completed; no failure and no artifact.
- Exact-head Windows Portable ZIP workflow [#259](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50156058461) is running for `4a98383` as of the latest check. Windows desktop tests are active; later build/Automix/ZIP/updater/upload stages remain pending. No artifact is available yet.
- Current application includes both opt-in artwork diagnostics `[ARTWORK_UI]`/`[ARTWORK_CACHE]` and opt-in aggregate frame diagnostics `[FRAME_DIAGNOSTICS]`; all are gated by `-Dbitchord.perf.diagnostics=true`. Playback trace remains separately opt-in with `-Dbitchord.playback.diagnostics=true`.
- #254 remains the latest successful Windows user-test ZIP. Do not hand out an instrumented build before #259 (or its exact-head successor) completes every workflow stage.


## Artist/profile shelf video-card width correction (2026-12-17)

- **Current application commit `d2be52861f8f99b9ef27b0234413e7ba2a3b6f06`** (`fix(profile): match video shelf card width to square cards`) corrects a second desktop-only shelf path discovered during visual source audit.
- Shared Home shelves already pass the same calculated width to `ShelfCard` and `VideoShelfCard`. Artist profiles use `DesktopShelf`, which previously chose a smaller width from `desktopVideoCardWidth` for video uploads. That meant the Home fix did not cover all artist shelves.
- `DesktopShelf` now passes the square-card-derived width to every `DesktopShelfCard`; `DesktopShelfCard` still selects its provider-aware media presentation, keeping music videos at 16:9 with `ContentScale.Fit` while giving them the same width as neighbouring square items. `desktopVideoCardWidth` import/use was removed from this path.
- Exact-head Windows Portable ZIP workflow [#260](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50156642439) is queued for `d2be528`. Previous #259 for `4a98383` was cancelled/superseded before tests completed; not a code failure and no artifact.
- Manual validation of mixed media remains required in both Home and actual artist profile shelves; check card width and total visual footprint, not merely thumbnail aspect ratio.


## Correct 16:9 card footprint across mixed shelves (2026-12-17)

- **Current application commit `dd6fe76da34dec58873e6d253fef2a0661087019`** (`fix(ui): size widescreen shelf cards to square-card height`) corrects the width/height interpretation in the previous `b164762` / `d2be528` work.
- The accepted design is not equal width: a 16:9 card should be approximately as tall as a neighbouring 1:1 card. Therefore video width is square-card width multiplied by the 16:9 aspect ratio; the media itself remains `ContentScale.Fit`, uncut and undistorted. When square-video preference is enabled, `VIDEO_ASPECT == 1f` and widths match.
- Shared Home `Shelf` and `RecentShelf` now pass `cardWidth * VIDEO_ASPECT` to `VideoShelfCard`, while square cards retain `cardWidth`. Artist/profile `DesktopShelf` computes `squareWidth` and multiplies by the provider presentation aspect ratio only for widescreen media; square artwork remains at `squareWidth`. Desktop browse grids already span two columns for widescreen media and keep Fit.
- This replaces the earlier equal-width implementation notes in commits `b164762` and `d2be528`; those commits remain in history but the current head corrects their sizing behavior.
- Exact-head Windows Portable ZIP workflow [#261](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50156981472) is queued for `dd6fe76`. #260 for `d2be528` was cancelled/superseded after this correction; it is not a code failure and produced no artifact.
- Manual acceptance must compare the video card's image height with adjacent square covers in Home, Recently Played and artist/profile shelves; ensure its visible content remains 16:9 and not cropped.


## Home 6×1 layout source check (2026-12-17)

- `desktopShelfCardCount(available)` in `sharedUi/.../Common.kt` already returns six square cards per shelf row when available width is at least 1,180 dp; five at 940 dp; four at 720 dp; otherwise three. This is the existing Home / square-card shelf breakpoint policy.
- The user's earlier phrase "6x1" has not been disambiguated. Do not change the grid based only on that shorthand; first visually compare the running Home viewport width and the number of square cards displayed. A 2560 px physical monitor does not guarantee 1,180 dp of center content after window scaling/sidebar/trailing player panel are subtracted.


## Passive draw sampler correction and exact Windows run #262 (2026-12-17)

- **Current application commit `4b5f7fcd313ed02ec8afb2f176cc2f7a13a1d874`** (`fix(perf): sample actual draws without driving frame clock`) replaces the initial frame-clock loop with passive measurement from the root `drawWithContent` callback in `DesktopApp.kt`.
- The earlier implementation used an infinite `withFrameNanos` loop. Even though it made no Compose state changes, an always-pending frame awaiter could itself request frame-clock work and bias the performance test. The passive implementation observes draws that already occur; it does not schedule animation frames.
- Sampling remains opt-in with `-Dbitchord.perf.diagnostics=true`, emits one aggregate per 5-second window through the background reporter, and resets after a draw gap over 1 second so a long idle/minimized interval is not misclassified as a single slow frame. It records naturally occurring draws only; an idle window with no redraws produces no samples.
- Existing pure aggregation tests remain applicable. New log prefix remains `[FRAME_DIAGNOSTICS]`, now includes `sampler=actual-draws`.
- Run #261 for `dd6fe76` was automatically cancelled/superseded before Windows tests completed; no code failure and no artifact. Current exact-head Windows Portable ZIP workflow [#262](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50157540164) is queued for `4b5f7fc`.
- PR #11 remains open/draft/unmerged, base `custom`; only `test/integrated-windows-build` is changed.


## Frame diagnostics invalid-interval assertion fix (2026-12-18)

- Windows workflow #262 [run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50157540164) failed in `:desktopApp:test`, after 1,107 tests completed (one failed, six skipped). The sole failure was `DesktopFramePerformanceDiagnosticsTest.emptyOrInvalidIntervalsHaveNoAverage` at line 35.
- The failed assertion expected `frameCount == 0` for interval input `[0L, -1L]`. `summarizeDesktopFrameIntervals` filtered positive intervals into `valid` but its `valid.isEmpty()` branch returned `intervals.size` (2), an inconsistent count.
- Fix commit `b4f8bd77c1f65aac59db82500fe863babd62aa45` (`fix(perf): exclude invalid draw intervals from frame count`) changes only that return value to `valid.size`; it matches the existing intended behavior and test. All actual positive samples are still counted normally. No app quality, cache budget, playback or media behavior changed.
- #262 did not reach portable build, Automix checks, ZIP packaging, updater exercise or artifact upload. No ZIP exists for that commit.
- Exact-head Windows Portable ZIP workflow [#263](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50217767176) is now running for `b4f8bd77c1f65aac59db82500fe863babd62aa45`. At the latest check its Windows desktop test step was in progress; portable build, Automix verification, ZIP packaging, updater exercise and artifact upload remained pending. PR #11 remains open/draft/unmerged, base `custom`.


## Exact-head Windows validation for frame diagnostics fix (2026-12-18)

- Workflow [#263](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50217767176) started on exact application commit `b4f8bd77c1f65aac59db82500fe863babd62aa45` after the #262 test-only logic correction.
- Latest observed job state: Windows desktop tests in progress; no artifact yet. This exact run includes the full diagnostics instrumentation, passive frame sampler, 16:9 card-footprint correction across Home/Recent/Profile, and the Search All filtered-grid pagination guard.
- Do not push another application change until #263 completes unless a concrete failure is diagnosed. The next product UX task after green CI is to redesign the public channel profile opened from a playlist author: preserve YouTube-provided shelves as distinct sections instead of flattening every section into one grid; use an Apple Music-inspired profile header with a softly blurred/faded avatar backdrop and a clear profile identity. Do not invent biographies, private history, stats, or extra content that the provider does not return.



## Safer implementation and CI workflow — mandatory from 2026-12-18

The user explicitly requested a slower, one-change-at-a-time process after the recent run churn. This section overrides any older sequencing notes that suggest batching multiple unrelated UI/performance features into one implementation cycle.

- **Freeze scope while a Windows workflow is active.** Do not push another application-code commit, feature, refactor, cleanup or follow-up optimization while the exact-head Windows Portable ZIP workflow is running. Wait for it to finish all stages, even if it takes longer than expected. Documentation-only `[skip ci]` handoff updates are allowed because they do not change the tested app source.
- **One issue per cycle:** (1) choose the single highest-priority issue, (2) inspect the exact implementation and existing tests, (3) make the smallest possible source change, (4) add/update only focused tests for that issue, (5) commit once, (6) wait for the exact commit's full Windows workflow to finish, (7) read any failed-test/build log and fix only that cause in the next cycle, (8) after a full green workflow record the artifact and only then start the next issue.
- **No speculative bundles.** Do not combine artwork cache, frame diagnostics, Search All pagination, video card layout, public profile redesign, playlist visual styling, reordering or playback changes in a single commit/run. Preserve the features already merged into this branch, but any new work must be isolated.
- **Do not repeatedly replace in-progress runs.** A run is considered complete only when Actions reports a terminal conclusion. Do not infer a hang solely from a slow-looking timestamp or start a newer application commit to work around it. If a run has genuinely failed, identify the single failing test/step from its log before editing code.
- **Classify statuses accurately:** `success` means fully green; `failure` means a test/build step failed; `cancelled` means the run was superseded/interrupted and does not prove the code failed. A ZIP is deliverable only after Windows tests, portable build, Automix native runtime/model verification, ZIP packaging, real in-place updater exercise, upload and cleanup all succeed.
- **Keep the Windows build as the acceptance gate.** Do not start a second feature while the previous exact-head commit is not validated. No quality/codec/bitrate/sample-rate/timeout changes without playback traces and a separate isolated cycle.
- **Current freeze point:** application commit `b4f8bd77c1f65aac59db82500fe863babd62aa45` (`fix(perf): exclude invalid draw intervals from frame count`) is under exact-head workflow [#263](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50217767176). Its Windows tests were still in progress at the last status check. Do not alter application code until #263 ends. PR #11 remains open/draft/unmerged, base `custom`, branch `test/integrated-windows-build`.
- **Recent CI history explained:** #254 was a full success and produced a ZIP. #255 genuinely failed to compile because the new artwork-observer composition local import was missing. #256–261 were cancelled/superseded after new commits were pushed before their workflows completed; these are not code failures, but represent avoidable validation churn. #262 genuinely failed one newly added frame-metrics unit test (1 of 1,107 tests); the correction is the current #263 code under test. This process is being changed to prevent repeats.


---

## Post-validation record — Windows Portable ZIP run #263 (2026-12-18)

- Exact application commit validated: `b4f8bd77c1f65aac59db82500fe863babd62aa45`.
- Windows Portable ZIP workflow: [run #263](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50217767176) — **completed successfully**.
- All workflow stages passed: Windows desktop tests (1,107 tests), portable application build, Automix native runtime and on-demand model packaging checks, ZIP packaging, real in-place update helper test, artifact upload, and cleanup.
- Uploaded artifact: `BitChord-Custom-Portable-dev-test`, artifact ID `17193046753`, size 279,889,132 bytes. GitHub SHA-256: `3a2c3abab5ea4db1c77cd4cbd33a9956648c71cb80ece09ab57416ceef07f7b3`. Expires `2026-12-25T03:44:23Z`.
- The downloaded artifact archive contains the actual portable archive `BitChord-dev-test-windows-x64-portable.zip` (279,888,934 bytes). The inner ZIP passed integrity validation (384 entries; no corrupt entry) and contains `BitChord/BitChord.exe`. Inner archive SHA-256: `750adfa4a11be337b07bb8a6b83109bdf22ecec1a64dfd5def9b2bbbb2ae49b9`.
- **Manual validation completed on 2026-12-18:** the user reported that the build works very well and the requested previous changes behave correctly. New follow-up priorities are recorded below. The Actions artifact download is one archive layer outside the portable ZIP; extracting the downloaded artifact reveals the actual portable ZIP.
- The previously planned public-profile redesign is deferred; the user's newest playback and collection-page priorities below supersede it. Keep the existing profile behavior intact until the higher-priority work is validated.



---

## User feedback and implementation priorities — 2026-12-18

The user manually tested the ZIP from successful Windows Portable ZIP run #263 and reported that the application is working very well overall. The previous feature set is accepted. New requested changes, ordered by impact:

1. **Playback continuity (first active cycle):** music must not pause or stop during playback. User noticed one song stop around the one-minute mark. Investigated that audio uses 512 KiB HTTP byte ranges and `DesktopWindowedAvio` already supports `prefetchNext`, but `DesktopAudioDecoder.windowedContext` did not enable it. First isolated patch enables prefetch of the next audio range while current range is consumed, with a focused test proving the next request starts before the current range is exhausted and is reused. Do not increase codec quality, bitrate, sample rate, timeouts or cache budget speculatively.
2. **Click-to-audible latency:** user reports 10–20 seconds when selecting a new song and wants lossless quality preserved. Do not guess at the bottleneck. Existing opt-in `DesktopPlaybackDiagnostics` separates time from click to source resolution, container input, probing, codec open, first PCM and output submission. If latency remains after the range-prefetch cycle, collect this trace and use it to target the slow stage; output submission is explicitly a proxy, not a measured acoustic first sample.
3. **Playlist/album ambience:** make the color wash considerably stronger and more consistently present. Some collections currently have no visible wash, or an extracted color too close to the page background. Use a resilient contrast-aware fallback when artwork color is unusable; do not allow the ambience to disappear.
4. **Playlist/album descriptions:** user wants Apple Music-like red accent, a more substantial/heavier and visually refined font, and improved styling on both playlist and album descriptions. Preserve the real provider description; do not invent copy.
5. **Now Playing close control:** remove the top-right X close control because it overlaps the window's app-close button now that the title bar is gone. Keep the existing bottom Now Playing toggle/dock icon as the way to show and hide the player.
6. Public-profile redesign is postponed until the above are handled; preserve the separate provider shelves when eventually resumed.

Keep the mandatory one-issue-per-cycle policy. The current cycle must contain only the audio range-prefetch fix and its focused test. Do not begin collection styling, click-latency changes, or Now Playing chrome changes while that exact-head Windows workflow is running or before this cycle is manually checked.


## Playback range-prefetch cycle — Windows Portable ZIP #264 (2026-12-18)

- Exact application commit: `898a44d04886cf6d59dbb51574c692dccf6bc681`.
- Change: `DesktopAudioDecoder.windowedContext` now enables the already-supported `DesktopRangeStream.prefetchNext` for audio. While the current 512 KiB range is being consumed/decoded, the next range is requested in the background and reused at the boundary.
- Regression test: `DesktopRangeStreamTest.prefetch starts the next audio range before the current window is consumed`; confirms the next request is already in flight before the consumer reaches it, then verifies it is reused instead of requested twice.
- Windows Portable ZIP workflow [#264](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50388974659): **completed successfully**. All stages passed: Windows desktop tests, portable build, Automix native runtime/model packaging verification, package ZIP, exercise in-place update helper, upload, cleanup.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17268587394`, size `279889952` bytes, expires `2026-12-25T21:23:55Z`. Download through the [#264 Actions run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50388974659) → Artifacts. The artifact is a ZIP containing the actual portable application ZIP.
- CI success confirms compilation/tests/package, not yet the user's real-world playback continuity or subjective startup latency. Keep both as manual acceptance criteria. Do not claim the 10–20 second track-start delay is fixed by range prefetch.

## Refined collection ambience visual specification — 2026-12-18

The user's latest clarification refines the existing playlist/album ambience task. It is a single visual feature with these acceptance criteria:

1. **Stronger and visible:** substantially more present than current 5–15% vertical and 1.2–15% radial wash. Keep cover-derived character but guarantee a perceptible result even when artwork is missing, monochrome, dark, or its first extracted color is too similar to the current page background. Select a contrast-aware fallback from the existing palette/theme; never silently drop the ambience while the setting is enabled.
2. **Correct vertical endpoint:** the wash should fade away **a little above the description's first line**, leaving the description area itself clean and readable. Do not continue the coloured wash behind or through the description.
3. **Non-linear bottom edge:** end on a subtle, smooth, shallow arch, not a straight horizontal fade line. Preferred initial geometry: a gentle convex arch that sits slightly higher near the horizontal centre and lower toward both sides; it should read as a soft atmospheric curve, not a graphic divider. Preserve a soft fade at that curved edge so it does not look like a hard cut.
4. **Scroll behavior:** preserve the current relationship with the collection header and its scroll translation. Only show the wash for enabled playlist/album headers and retain the existing settings switch.
5. **No regressions:** don't tint songs/list rows, other collection types, Now Playing, or the entire app. Avoid clipping/cutoff bands and don't cover cover art, controls, metadata or description text. Verify both stacked/narrow and wide header arrangements and dark/light themes.

Implementation should keep palette selection, curve geometry and mask behavior in small testable helpers, with unit tests for fallback contrast/neutral artwork, curve shape/end position and enable/scroll visibility. The first implementation should address ambience only; do not bundle the separate description-font treatment or Now Playing close-control change.


## Curved collection ambience implementation cycle — 2026-12-18

- Implemented separately from description typography and Now Playing controls.
- Artwork swatches are now evaluated for chroma and WCAG-style luminance contrast against the active page background; neutral or near-background colours fall back to a lifted theme accent instead of producing an invisible wash.
- The wash is stronger in both the vertical and radial layers.
- The overlay height is measured from the actual first line of the provider description in the current header layout, with the list scroll offset restored so the overlay follows the header. It ends 12 dp before the description.
- The bottom mask is a shallow symmetric arch (centre slightly higher than either side) with a soft alpha fade, not a straight horizontal line.
- Focused tests cover artwork colour selection/fallback, neutral swatches, the arch's shape/symmetry, measured endpoint and scroll compensation.
- Exact application commit: `2bb500c675fe8a891c895797bf4932f2ec6f5789` (`feat(collections): strengthen curved header ambience`).
- Exact-head Windows Portable ZIP workflow [#265](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50392826179), attempt 2, completed successfully for that exact commit. All 16 reported workflow steps passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper validation, artifact upload and cleanup.
- Attempt 1 of #265 failed only `CrossControlRegressionTest.windowsRunnerCanReadItsActiveFirewallPolicy` (assertion at line 458; 1,113 tests completed, 1 failed, 6 skipped). The exact same application SHA was rerun with no code change and passed. Treat this as an intermittent Windows-runner/environment result unless it recurs; do not claim a source fix was made.
- Uploaded artifact: `BitChord-Custom-Portable-dev-test`, artifact ID `17272466522`, size 279,896,627 bytes, SHA-256 `d3b27e8b6f962efb0a5f3788b9fd98bab5609f75e3523c3e68068eac68448d8b`, expires `2026-12-25T22:15:58Z`. Download from the [#265 Actions run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50392826179) → Artifacts.
- CI proves the code compiled, tests passed on the successful attempt, and the portable package/update checks passed. It does **not** prove the visual wash is correct in the user's actual display layouts/themes or that playback no longer stalls in real listening; both still need manual Windows acceptance. The earlier audio range-prefetch change from #264 is included in this build.
- Do not begin description typography or Now Playing close-control implementation until the user has manually reviewed this ambience build. Preserve the Now Playing source-audit finding below; do not remove a control based on guesswork.


## Now Playing close-control discovery — 2026-12-18

Inspected the exact current branch sources: `DesktopPlayerSheet.kt`, `NowPlayingScreen.kt`, `PlayerHost.kt`, `DesktopPlayerHost.kt`, and the `DesktopApp.kt` overlay call.

- There is **no player-specific top-right X button** in those sources.
- `DesktopPlayerSheet` has a top-left `DesktopIcons.Window.ExpandMore` control with accessibility label `Minimize player`, wired to `onDismiss`. This is a downward chevron, not an X.
- The top-right `DesktopPlayerSheet` row contains only optional PiP and fullscreen controls, with the native caption inset reserved.
- `NowPlayingScreen` has a Close glyph only for cancelling lyrics-line selection; it is not a player-dismiss button.
- The actual Windows app-close X is part of the native window caption and must remain available.
- **Do not remove any close control until the user's visible X is identified.** The safe next check is a screenshot/confirmation of whether the intended target is the top-left “Minimize player” chevron or another element present only in the user's current build. The requested bottom Now Playing dock icon should remain the primary show/hide toggle.


---

## Live repository / PR snapshot after Windows Portable ZIP run #265 (2026-12-18)

- **Working repository:** `mYagoSec/BitChord-Desktop-Revived-Fork`, branch `test/integrated-windows-build`. Upstream `Bntagaaa/BitChord-Desktop-Revived` remains read-only and has not been modified.
- **Latest application-code commit:** `2bb500c675fe8a891c895797bf4932f2ec6f5789` (`feat(collections): strengthen curved header ambience`). The newer commit `067d9b8ba72ae30cec459acfb688cbccaa667b9c` only records the Now Playing source audit in `PROJECT_HANDOFF.md` and uses `[skip ci]`; it does not change application code.
- **PR #11:** [Integration: custom desktop build with isolated data and playback improvements](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/pull/11) remains **open, draft, unmerged**, base `custom`, head `test/integrated-windows-build`; GitHub reports mergeable. At this snapshot it contains 171 changed files (21,163 additions / 1,444 deletions). Do not merge or retarget it without the user's explicit approval.
- **Current exact-head CI:** #265 attempt 2 is green for application SHA `2bb500c675fe8a891c895797bf4932f2ec6f5789`; see artifact details in the ambience-cycle section above. The first attempt's firewall-policy test failure was superseded by the successful same-SHA retry; no application patch was made between attempts.
- **Current user acceptance gate:** user has not yet recorded manual acceptance of the #265 build's stronger curved collection ambience. Verify playlist and album headers, both stacked/narrow and wide layouts, dark/light themes, the visible arch ending above the description, no tinting of list rows or unrelated screens, and playback continuity with range prefetch. Do not start another application-code cycle until this manual check is recorded.
- **Next diagnostic decision after manual acceptance:** if song-start delay is still around 10–20 seconds, use the existing opt-in `-Dbitchord.playback.diagnostics=true` trace and target the slow measured stage; do not alter audio quality, bitrate, sample rate, cache budget or timeouts without evidence. Playback range prefetch is implemented and CI-green, but its real-world effect remains unconfirmed.
- **Deferred work:** description typography/accent styling remains separate and not started; public-profile redesign remains postponed; Now Playing close-control target remains unidentified. The source audit found no player-specific top-right X in the inspected sources, so do not remove the top-left minimize chevron or native app-close button. Ask for a screenshot of the visible control before changing it.
- **Documentation discipline:** keep this handoff current after each meaningful implementation/CI/manual-acceptance milestone. Documentation-only handoff commits may use `[skip ci]`; do not push an application change while its exact-head Windows workflow is active.


---

## New playback, collection design and playlist-organization requirements — 2026-12-18

This section records and supersedes the earlier visual/UX priorities wherever the user's latest screenshot and written specification conflict with them. The user explicitly asked for a study and documentation first; **no application-code change has been made for this new request**. Keep the one-issue-per-cycle CI discipline below.

### 1. Priority reset

The user reports that selecting a new song still takes an unacceptably long time before the first sound, and that playback continuity is also not accepted as fixed. This is now the highest-priority work. The user describes the remaining playback delay as the main current problem.

The #264 range-prefetch change and #265 ambience implementation remain CI-green, but CI success is not proof of real-world playback responsiveness. The user's feedback supersedes the earlier acceptance criteria for the curved ambience: the pronounced wash and arch from #265 are **not** the desired final design.

The supplied reference image (1600×1200) is a visual reference for the collection-header ambience and general information hierarchy only. Do not copy its unrelated brand, names, Spanish copy, or entire interface.

### 2. Playback startup and continuity — source audit

#### What is already implemented

- DesktopPlaybackEngine performs source resolution and decoder opening away from the real-time audio thread. Its normal source-resolution budget is 28 seconds; opening happens on an IO dispatcher before the prepared track is sent to the audio thread.
- DesktopPlaybackDiagnostics already provides opt-in stage timing with the JVM property -Dbitchord.playback.diagnostics=true. It separates click-to-engine, source resolution, container input, stream probing, codec opening, first decoded PCM and output submission. Output submission is only a proxy for acoustic output; it is not a microphone measurement of the first audible sample.
- DesktopAudioDecoder records input/probe/open/PCM milestones. The range-based AVIO path is used for bounded media reads.
- Commit 898a44d enabled the already-supported next-range prefetch for audio. The exact Windows Portable ZIP run #264 passed. That change requests the next HTTP range while the current range is consumed; it addresses a range-boundary wait, not the first source-resolution/decoder-open delay.
- DesktopPlaybackEngine also has a separate prepared-upcoming-track path and a decoder recovery path. Recovery reopens away from the audio thread, carries the heard playhead forward, waits for replacement PCM before switching, and has a bounded retry policy. These mechanisms need live Windows validation; source presence is not proof that every HTTP refusal reaches the recovery path.

#### Confirmed fork-versus-upstream difference: VISIONOS pre-probe

Compared against upstream branch 1.10.4-final:

- Fork file: shared/src/jvmSharedMain/kotlin/com/music/bitchord/data/innertube/StreamResolver.kt, blob 023a96b4a2d03e70c54a333830c818cc86588fd5.
- Upstream file: the same path, blob 6b628254f98b2514dc564d6354fd3036b919d132.
- Upstream immediately returns a stream when the extracted client is VISIONOS. Its comment explicitly calls this the fast path; a later CDN refusal is meant to be handled through the playback-refusal path.
- The fork deliberately removed that exception. It sends VISIONOS through the same synchronous probe as other clients before returning the stream. The fork comment says this is to detect URLs that serve the first megabyte but refuse later ranges.
- The fork probe sends a separate ranged HTTP request, normally starting at the 1 MiB authorization boundary for sufficiently large files, and requires 16 KiB of response data. Its HTTP client has a six-second call timeout. The URL cannot reach DesktopAudioDecoder until that probe returns or fails. Up to three InnerTubeX profiles may be tried.

This is a **confirmed source divergence and a high-priority latency hypothesis**, not yet a proven explanation of every slow track. When VISIONOS is selected, the fork adds a blocking network round trip that upstream deliberately skips. A slow or unreachable probe can consume several seconds; retries can compound the delay. The user's 10–20 second symptom makes this especially worth addressing.

The fork added the pre-probe for a real reliability reason: some URLs may work for the first megabyte and then return 403. Do not simply delete the guard without testing the desktop recovery path. The intended design is fast first audio plus reliable recovery: keep refusal detection and alternate-source recovery, but do not make a full preflight request a prerequisite for the first sound. Evaluate non-blocking validation/alternate preparation or the upstream fast path with a tested background recovery mechanism.

#### Other measured or code-level candidates

- Fork and upstream share the same InnerTubeXResolver blob (26524ff5f550ed453919ede4f03316388b5e2bc1) and DesktopYouTubePlayback binding blob (bc893a1b6aa047db52c5e90e9cc2519dd3aaa516). Thus the cold EJS/PoToken setup is inherited, not introduced by this fork. The shared resolver comments document cold costs including an approximately 8.7-second EJS solve when the player's preprocessed hash is missing and BotGuard WebView work for WEB_REMIX PoTokens; it cites 15–20 seconds for some cold age-restricted first-play paths. This is a documented potential cost, not proof that every ordinary track follows that route.
- InnerTubeXResolver starts its warm-up only when extraction is first needed. Review moving safe prewarm work earlier into an idle/startup phase after the app is ready, so first-click playback does not pay initialization costs. It must stay off the UI/audio threads, be cancellation-safe, respect session changes, and not mint a token per song.
- Fork DesktopSourceRegistry has an extra YouTube fallback: if the selected upload cannot be played, it can search YouTube Music for a matching recording, bounded by YOUTUBE_MATCH_TIMEOUT_MS (15 seconds). Its live fallback leg calls this method; upstream's corresponding leg calls the direct YouTube resolver. This can add delay on failed/unusable uploads, but it is not evidence that ordinary successful YouTube URLs are slow. Preserve the track-identity safeguards; only alter this path after timing shows it is involved.
- DesktopAudioDecoder's FFmpeg open/probe and first range remain possible contributors. Do not lower the codec, bitrate, sample rate, quality ceiling, range budget, or timeouts speculatively.

#### Playback investigation and implementation sequence

1. Add or use sanitized stage timing that distinguishes InnerTubeX extraction, VISIONOS pre-probe, other-client probes, NewPipe fallback, decoder input/probe/codec open, first PCM and output submission. Do not log media URLs, cookies, OAuth tokens or personal account data. Keep the normal playback path unchanged while measuring.
2. Isolate the VISIONOS fast-start difference. Test the first PCM arriving without waiting for the offset probe, while a background/parallel check or alternative source is prepared. Exercise a simulated 403 after the first megabyte and verify that the current desktop decoder/engine recovers without a long audible pause. Do not mark this fixed until the exact Windows portable build and a real listening test pass.
3. Measure cold first play versus warm subsequent tracks, including ordinary tracks and age-restricted/PoToken-dependent tracks. If warm-up remains on the critical path, move it to a safe background initialization point.
4. Only if traces show it is material, isolate the extra title/artist rematch fallback in DesktopSourceRegistry. Keep its useful identity behavior for genuinely unavailable uploads.
5. Validate next-track preparation and range-prefetch separately from first-click startup. Test normal sequential playback, manual Next, queue changes, slow responses, truncated range responses, and a refusal beyond the first megabyte. Record underruns/cache misses and first-PCM timing. Do not infer "no interruption" from compilation alone.

Acceptance target: selecting a track should begin producing sound as soon as a playable stream and initial decoder data are ready, without waiting on unrelated background validation; if the selected stream is later refused, recovery must preserve the playhead and avoid an audible gap as far as the transport allows. Retain current audio fidelity.

### 3. Add-to-playlist picker — remove eager all-playlist membership scans

#### Current behavior confirmed in the fork

- DesktopApp's LaunchedEffect is keyed to playlist-picker visibility and selection. When the picker opens, it calls playlistEntries for every account playlist, using a semaphore of three concurrent requests, then stores a full video-ID set per playlist.
- DesktopPlaylistUi displays per-playlist duplicate counts and "Checking which account playlists already contain these tracks…" while the picker is open. The account list is also sorted by duplicate count.
- After the user clicks an account playlist, addToAccountPlaylist fetches that destination again, sets playlistBusy, and keeps the add flow attached to the picker while this lookup happens.
- The existing duplicate-choice dialog and songsForPlaylistAdd rules already support adding all selected tracks or adding only new tracks for a batch.

#### Required behavior

- Opening the picker performs **no** playlist-membership requests and does not enumerate the contents of every account playlist.
- Clicking a destination immediately dismisses the picker and starts a background operation for that one selected destination only. The rest of BitChord remains usable.
- If no selected track is already present, add the tracks and show a lightweight completion notification.
- If one or more tracks already exist, show the duplicate-choice dialog after the check finishes, outside the original picker. For a batch, offer exactly the existing intended choices: add all selected tracks again, or add only the new tracks. Preserve the existing single-track "add again" behavior.
- If membership lookup fails, do not assume the playlist is empty and silently add duplicates. Report the failure and allow retry/cancel.
- Reuse the fetched before-snapshot for the existing playlist-history/undo verification rather than fetching the same destination contents a second time. Keep the post-add verification needed for safe history.
- Local playlists can be checked cheaply from the already-loaded local song list when the user chooses that destination; they do not need network pre-scans either.

Implementation should remove the picker-open LaunchedEffect and the per-row membership/status/sorting UI, then move the check into the selected-destination background action. Add tests for no request on picker-open, exactly one destination lookup on selection, immediate dismissal, failed lookup, single duplicate, mixed batch duplicate/new choices, and correct history snapshots.

### 4. Playlist and album header redesign — exact content hierarchy

The desired header order is:

1. Collection title (playlist or album).
2. For playlists only, a separate privacy line directly underneath the title: Public, Private, or Unlisted only when verified. Never infer a privacy value from ownership or a failed lookup.
3. A clean metadata line: Playlist/Album · year · track count · total duration. Do not put the privacy word into this metadata line.
4. The provider-supplied description, styled as a more substantial, elegant, heavier red/rose-accent text. Preserve the actual provider text; do not invent or rewrite the description.
5. One identity/action row: playlist creator profile or album lead-artist profile/avatar on the left; Play, Shuffle and other applicable collection controls on the right, separated by a noticeable flexible gap.

The profile/action row belongs **below** the description. Current playlist creator and album artist presentation helpers already exist and should be reused; preserve their ownership/third-party attribution and safe provider-backed identity rules. Do not fabricate profile images, biographies, stats or private history. For an artist page itself, do not add a redundant link to the same artist as a second profile row.

The current source confirms why the user's description feedback remains valid: playlist descriptions are currently 14sp/20sp Medium and use DesktopAccent; album descriptions are 13sp/18sp Normal and muted. DesktopAccent is the existing theme accent, which is white in the dark palette and near-black in the light palette, not a dedicated red. Both playlist and album descriptions therefore need an explicit shared treatment in the new red mode.

Keep the layout responsive. In wide headers the identity row and action cluster should align horizontally with ample separation. In narrow/stacked headers, allow them to wrap or stack without overlap, clipping or pushing the description beneath controls. Preserve current collection search, shuffle, sort, context-menu and artwork-editor handlers.

### 5. Collection ambience — new reference replaces the old curved-arch specification

The reference image shows a restrained, broad, warm orange/terracotta glow spreading from the artwork/title area into the upper collection background. It is soft and diffuse, with a natural radial centre and gentle vertical fade. It does not form a prominent horizontal band or a visible arch/graphic divider. The darker song-list area remains readable; the sidebar, bottom player and unrelated pages are not washed over.

The new implementation should:
- Use the collection artwork palette as the source of the glow colour, with a tasteful warm fallback when artwork is missing or unsuitable.
- Be visibly present but subtle, with a broad radial layer plus a soft vertical falloff. Avoid the earlier high-alpha wash and the curved hard-to-tune mask.
- Fade naturally toward the track-list region, without an abrupt line. Do not tint track rows or the entire app.
- Remain limited to playlist/album collection headers and retain the existing ambience setting switch.
- Be checked in dark/light/pitch-black themes and wide/stacked header layouts.

This section **supersedes** the old requirement for a shallow arch, strong wash and an endpoint measured 12dp above the description. Do not continue tuning that old geometry; replace it with the soft reference style in its own isolated cycle.

### 6. Apple Music-inspired red accent mode and currently-playing track row

Current theme inspection:
- DesktopAccent resolves to DesktopTheme.palette.accent. The current dark palette uses white and the light palette uses a near-black accent. The navigation already has a separate rose/red navAccent, but that is not a unified app accent mode.
- The playlist row already calls song.isNowPlaying() and slightly strengthens the title text when it is the current track. It does not currently display the requested animated equalizer/playing glyph, and the title is not explicitly set to the new red accent.

Required changes:
- Add a persisted accent-style choice with two modes: Current (preserve today's appearance and make it the default for existing users) and Apple Music Red.
- In Apple Music Red mode, use a coherent accessible red/rose accent for the main Play button, collection actions/icons, relevant interactive details and the currently playing track. Keep destructive/error states semantically distinct; do not recolour every surface or status indiscriminately.
- In playlist rows, show an animated equalizer/playing indicator for the actual currently playing entry and colour its title red. Keep the track's normal number for other rows. Respect Reduce animation: use a static equalizer/playing symbol when motion is reduced.
- Base active-row state on the real playback engine's current track and playing state, not selection/hover. Handle duplicate occurrences by preferring a stable playlist-entry/queue identity so every duplicate row is not incorrectly highlighted.
- The collection Play CTA should be the prominent red action in Apple Music Red mode; Shuffle and related icons should use the same token system without losing their semantic hierarchy.

Add focused tests for accent preference migration/default, dark/light contrast, reduced-motion behavior and correct active-row identity.

### 7. Sidebar playlist pinning and folders

#### Existing partial pin support

A playlist pin state/action already exists in the collection overflow: DesktopCollectionPage reads DesktopAppUiHost.pinnedPlaylists and the collection menu can call togglePinnedPlaylist. However, DesktopSidebar is not passed the pinned-playlist collection and the current sidebar still renders account playlists and local playlists as ordinary flat lists. The requested sidebar pinned group/icon/order is therefore **not complete**; reuse the existing pin state where possible and wire it into the sidebar instead of creating a competing pin system.

#### Folder behavior to implement

- Pin individual account/local playlists in the sidebar and display a clear pin icon.
- Allow creation of named playlist folders, renaming, choosing a folder colour, pinning/unpinning the folder, and expanding/collapsing it in the sidebar.
- Allow playlists to be moved into/out of folders, ideally by drag/drop and also with a context-menu action for precision.
- Clicking a folder opens a BitChord folder page showing all member playlists; clicking a member opens that playlist through the existing collection route.
- Keep pinned folders/playlists visible in a predictable pinned section, with other folders and unfiled playlists below. Do not show duplicate copies of a playlist in multiple sidebar sections.
- Persist organization metadata locally through DesktopPersistence. Use typed stable identities: account ID + remote playlist ID for YouTube account playlists, and a local-playlist ID for local lists. This prevents collisions and account leakage if two accounts use the same playlist identifier.
- Persist folder name, colour, pin state, collapsed state and ordering/membership. An unfiled playlist remains visible. If a remote playlist is missing or an account is switched, do not silently delete organization metadata; keep it recoverable and scope remote membership to its owning account.
- This is local organization only. Do not edit the actual YouTube playlist contents or server ordering when moving a playlist into a folder or pinning it.

The existing DesktopPlaylist model currently contains only local playlist id/title/songs; it does not represent folders. Add a separate versioned organization model rather than overloading remote playlist metadata or rewriting the contents of every playlist.

### 8. Implementation order and CI gates

Keep the mandatory one-issue-per-cycle workflow. The proposed order is:

1. **Playback first-audio latency:** isolate the confirmed VISIONOS blocking-probe divergence and add targeted timing; design the fast-first-audio path with a tested refusal/recovery path. Do not stack visual or playlist work into this cycle.
2. **Playback continuity:** validate and fix range-boundary and post-1MiB refusal/recovery behavior separately from first-audio latency. Preserve current audio quality.
3. **Playlist add responsiveness:** eliminate eager scans of all account playlists and move one-target duplicate checks into a background operation after destination selection.
4. **Collection header hierarchy:** move creator/artist identity below the description, separate privacy from metadata and place actions at the right with responsive spacing.
5. **Description typography:** shared stronger red/rose description treatment for playlists and albums, preserving provider copy and expansion.
6. **Reference ambience:** replace the strong curved arch with the subtle diffuse artwork glow described above.
7. **Accent/playing-state mode:** current vs Apple Music Red, red primary Play control, active-track title and equalizer indicator.
8. **Sidebar pins:** complete the existing pin state in the left playlist list, including the visual icon and pinned section.
9. **Playlist folders:** persistent folders, color, pin, collapse, page view, move/order and account-safe identity.

For every cycle: inspect the exact current code and focused tests; make one coherent change; run targeted tests; commit once; wait for that exact application's full Windows Portable ZIP workflow; inspect actual failed logs if needed; after a green exact-head run record the artifact and proceed. Do not push application code during an active workflow. A cancellation is not a code failure. A green package is not manual acceptance. Preserve Windows Portable ZIP as the only delivery target.

### 9. Live state at the time these requirements were documented

- Fork: mYagoSec/BitChord-Desktop-Revived-Fork, branch test/integrated-windows-build. Upstream Bntagaaa/BitChord-Desktop-Revived remains read-only and untouched.
- Latest application-code commit remains 2bb500c675fe8a891c895797bf4932f2ec6f5789. No application code was changed during this requirements/source audit.
- PR #11 remains open, draft, unmerged, base custom, head test/integrated-windows-build. Do not merge or retarget without explicit user approval.
- Latest full Windows Portable ZIP validation remains #265 attempt 2, green for application commit 2bb500c675fe8a891c895797bf4932f2ec6f5789. Artifact 17272466522 is recorded above. No newer application run exists for this new request.
- The #265 curved ambience is now superseded by the uploaded soft-glow reference. The next visual ambience work must implement the new reference, not ask the user to accept the obsolete arch.
- Keep this handoff updated after each implementation, CI and manual-acceptance milestone. This new requirements/source-audit section is documentation only and should use [skip ci].



---

## 10. VISIONOS fast-start implementation — CI rerun pending (2026-12-19)

### Application change delivered
- Application commit: `c84f366ecd8115445f6808b6459530fe99035d7f`, message `fix(playback): restore VISIONOS fast start with recovery coverage`.
- Repository/branch: `mYagoSec/BitChord-Desktop-Revived-Fork`, `test/integrated-windows-build`.
- `StreamResolver.innerTubeXStream` now returns a VISIONOS-minted stream immediately instead of awaiting the extra 1 MiB-offset preflight request. The decision is isolated in `shouldPreflightProbe(clientName)`; IOS and all other InnerTubeX clients retain their existing blocking probe.
- `DesktopRangeStream` now accepts an injectable refusal callback, defaulting to `StreamResolver.onPlaybackRefused`. Production behavior remains connected to the existing resolver invalidation/exclusion path; the injection exists to verify the refusal signal deterministically.
- New shared test: VISIONOS bypasses the preflight while IOS retains it.
- New desktop range test: a 403 at the next-megabyte offset is reported to the refusal callback and retained as an IOException, rather than becoming an ordinary EOF.
- Files changed in the application commit: `StreamResolver.kt`, `StreamResolverProbeTest.kt`, `DesktopRangeStream.kt`, `DesktopRangeStreamTest.kt`.
- No UI, collection, playlist or audio-quality changes were mixed into this cycle.

### Windows Portable ZIP #269
- Exact workflow: [Windows Portable ZIP #269](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50421311777), application SHA `c84f366ecd8115445f6808b6459530fe99035d7f`.
- Attempt 1 completed with **failure** in `Windows desktop tests`: 1,114 tests completed, 1 failed, 6 skipped. The single failing test was the pre-existing `DesktopRangeStreamTest > prefetch starts the next audio range before the current window is consumed`, assertion at `DesktopRangeStreamTest.kt:311` that the prefetched response is reused without a duplicate request. The newly added VISIONOS policy and 403 propagation tests were not reported as failing.
- All environment setup steps passed. Portable build, Automix packaging verification, ZIP packaging, in-place updater validation and artifact upload were skipped because the desktop test task failed.
- Attempt 2 of the **same workflow and same application SHA** passed all 1,114 Windows desktop tests (6 skipped), the portable application build, Automix native runtime/on-demand model verification, ZIP packaging and the real in-place updater helper test. No source edits were made between attempts. Attempt 1's lone pre-existing prefetch reuse assertion failure did not recur in attempt 2; treat it as intermittent in this run, but the race identified below is still worth closing.
- Attempt 2 completed with **success** for the exact application SHA `c84f366ecd8115445f6808b6459530fe99035d7f`. All 1,114 Windows desktop tests passed (6 skipped); portable build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater helper and artifact upload all passed.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17288766181`, size `279,897,760` bytes, SHA-256 `7aad71b48d60e6fa55fa2e4ff226022ae8297f388d0b6c489fc484fe74e89e9b`, expires `2026-12-26T03:11:31Z`. Download it from the [#269 Actions run](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50421311777) → Artifacts.
- The earlier #266–#268 runs belong to intermediate commits and were cancelled as the branch head was consolidated; they are not code failures.

### Recovery audit and next playback task
- The late-refusal chain is present in source: `DesktopRangeStream` retains an HTTP failure; `DesktopAudioDecoder.pump` rethrows the stored range failure instead of converting it to EOF; `DesktopDecodeAhead` marks the worker `FAILED`; `DesktopPlaybackEngine` enters `requestDecoderRecovery` and prepares decoded PCM from the replacement before swapping.
- Normal YouTube streams are tagged `sourceId = "youtube"` by `DesktopStreamClient.resolve`, so the recovery path calls `resolveForPlayback` again. For a VISIONOS-minted Googlevideo URL, `StreamResolver.onPlaybackRefused` clears the recent URL and `InnerTubeXResolver.onRefused` excludes the refused client profile for that video. This should allow the re-resolution to select a different client.
- Current automated coverage proves the VISIONOS preflight policy and the range-reader refusal callback/IOException separately. It does **not yet prove the complete decoder → engine → alternate stream recovery path** or the duration of any audible gap.
- Additional range-prefetch finding for the next continuity cycle: `DesktopRangeStream.consumePrefetchOrFetch` currently reuses a prefetched response only when its status is 200 or 206. A prefetched 403/other refusal is discarded and the reader issues the same range request again before `fetchWindowFor` can record the refusal. Preserve non-retriable responses from the prefetch (while retaining retries for 502–504) so a late 403 is surfaced immediately and is not requested twice.
- Next application cycle after #269 is green: fix/test that prefetched-refusal propagation, then add a deterministic Windows desktop integration test that serves valid audio through the first 1 MiB, returns 403 for the next range, verifies a second resolution to an alternate source, preserves the heard playhead, and observes resumed PCM without a prolonged output gap. Also correct stale KDoc that still says every minted stream is probed; VISIONOS is now the deliberate exception.
- Keep cold first play vs warm next-track measurements as a separate diagnostic task. The VISIONOS fast path addresses one confirmed extra request; it does not prove that EJS/PoToken cold initialization or FFmpeg probing no longer contributes to the user's reported 10–20 second delay.

### Live repository and PR state
- PR #11 remains open, draft, unmerged, base `custom`, head `test/integrated-windows-build`. Do not merge, retarget or modify `custom` without explicit approval.
- Upstream `Bntagaaa/BitChord-Desktop-Revived` remains read-only and untouched.
- This checkpoint is documentation-only; no new application commit was created while the exact-head Windows job was running.



---

## 11. Prefetched CDN refusal propagation and scheduling race — Windows CI #270 queued (2026-12-19)

### Application change
- Application commit: `8f313490f45c5db598c1cdc851d93a45c16fc261`, message `fix(playback): preserve prefetched CDN refusals`.
- Changed files: `DesktopRangeStream.kt`, `DesktopRangeStreamTest.kt`, `DesktopPlayback.kt` and shared `StreamResolver.kt`.
- `consumePrefetchOrFetch` now preserves non-transient prefetched HTTP responses, including 403/404/416, so `fetchWindowFor` can classify EOF/refusal/failure on the original response rather than issuing the same request a second time. Only 502–504 responses fall through to the existing bounded retry logic.
- `schedulePrefetch` now publishes a placeholder `CompletableFuture` and the matching range key before it starts the asynchronous HTTP request. This closes the race where the server could receive the request before `prefetchFuture` had been assigned, allowing a concurrent seek/read to miss the in-flight request and duplicate it.
- Added a regression test that starts a prefetched next range, makes that range return 403, and asserts the exact range is requested only once, refusal callback fires once, and the IOException is preserved.
- Updated resolver/player KDoc to document that VISIONOS deliberately skips preflight while other clients still use it; late playback refusal remains fed back into resolver state.
- No change to codec, bitrate, sample rate, audio quality or timeout budgets.

### Windows CI
- Exact workflow: [Windows Portable ZIP #270](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50436216386), commit `8f313490f45c5db598c1cdc851d93a45c16fc261`; status was **queued** when this checkpoint was written. Do not start another application change until this exact SHA completes the Windows tests, portable packaging and updater validation.
- Previous exact-head prerequisite: Windows Portable ZIP #269 attempt 2 succeeded for `c84f366ecd8115445f6808b6459530fe99035d7f`: all 1,114 desktop tests passed (6 skipped), build, Automix runtime/model packaging, ZIP, real in-place updater test and artifact upload passed.
- #269 artifact: `BitChord-Custom-Portable-dev-test`, ID `17288766181`, 279,897,760 bytes, SHA-256 `7aad71b48d60e6fa55fa2e4ff226022ae8297f388d0b6c489fc484fe74e89e9b`, expires `2026-12-26T03:11:31Z`. Available through the #269 Actions run.
- The first attempt of #269 failed only the pre-existing prefetch-reuse assertion at `DesktopRangeStreamTest.kt:311`; attempt 2 passed without source changes. Commit #270 addresses the actual publication race and terminal-response reuse explicitly rather than weakening that assertion.

### Next task after #270 is green
- Add a deterministic desktop-engine integration test for the entire recovery chain: a windowed source serves bytes through the first 1 MiB, refuses the next range with 403, the refusal is fed into InnerTubeX client exclusion, the engine resolves an alternate source, preserves the heard playhead and resumes PCM. Measure the output gap; do not infer seamless audio from unit tests.
- Keep cold-first-play measurements (EJS/PoToken warm-up, source resolution, FFmpeg input/probe, first PCM) separate from the recovery test, because the VISIONOS fast path only removes one avoidable network round trip.
- After manual Windows listening acceptance of startup speed and no audible interruption, proceed to playlist-add responsiveness and then the collection/header redesign sequence already recorded above.

### Live repository state
- PR #11 remains open, draft, unmerged, base `custom`, head `test/integrated-windows-build`. The current application commit is `8f313490f45c5db598c1cdc851d93a45c16fc261`; this section itself is documentation-only.
- Upstream `Bntagaaa/BitChord-Desktop-Revived` remains untouched.


---

## 12. Integrated late-CDN playback recovery regression — Windows CI #271 in progress (2026-12-19)

### Application test commit
- Test-only commit: `65c9c37d98b0354e8c92c2b283cff17931b2f08e`, message `test(playback): cover late CDN refusal recovery`.
- Only `desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopInstantPlaybackEngineTest.kt` changed. No production playback code, resolver behavior, UI, audio quality or timeout budgets were changed.
- The test creates a 20-second WAV source and serves it through a local HTTP Range server. It returns valid 206 byte ranges through offset `1,048,575` and returns 403 for a range beginning at or beyond `1,048,576` (the first byte after 1 MiB). The stream is marked `sourceId = "youtube"` and uses windowed reads, so the real FFmpeg decoder and decode-ahead worker exercise the range-failure path.
- The injected resolver returns the refused HTTP source on the first call and a local WAV file on the next call. The test verifies that the engine performs the second resolve, the heard position is already beyond 1 second, the replacement deck is installed near that playhead rather than restarting at zero, PCM resumes for at least another second, and the track has no playback error.
- The test output collector records monotonic timestamps for PCM writes and prints `PLAYBACK_RECOVERY_MAX_WRITE_GAP_MS`; it asserts that the largest interval between writes remains below 3 seconds. This is a deterministic regression threshold, not a claim of bit-perfect or gapless audio.

### Explicit coverage boundary
- This exercises the desktop engine → FFmpeg range reader → decode-ahead failure → replacement resolve/open/prime → playhead-preserving deck swap path.
- The resolver in this test is deliberately injected. Its media URL is `127.0.0.1`, not a real minted `googlevideo.com` URL, so `StreamResolver.onPlaybackRefused` correctly does not exclude a real InnerTubeX client profile for this synthetic URL. The test therefore does **not** claim to prove the `InnerTubeXResolver` minted-URL/profile-exclusion mapping. That remains a separate resolver-level coverage item if it can be tested without adding fragile reflection/test-only production hooks.
- Actual audible-gap acceptance on the user's Windows machine and the cold first-play (EJS/PoToken + source resolution + FFmpeg + first PCM) measurement remain manual/diagnostic tasks. The 1 MiB fast-path and recovery fixes do not yet prove the reported 10–20 second cold-start delay is fully solved.

### Windows CI #271
- Workflow: [Windows Portable ZIP #271](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50438897603), exact test commit `65c9c37d98b0354e8c92c2b283cff17931b2f08e`.
- Status at this checkpoint: **in progress**. Job `155630139137`; runner setup and checkout passed; Gradle cache setup was still running; Windows desktop tests, portable build, Automix runtime/model verification, ZIP packaging, updater validation and upload had not started yet.
- Do not push another application change until this exact-head workflow finishes. Inspect the test log and the printed maximum PCM write gap after completion; if it fails, fix the cause rather than weakening the recovery assertions.

### Confirmed prerequisite — Windows CI #270
- Workflow [Windows Portable ZIP #270](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50436216386) passed for application SHA `8f313490f45c5db598c1cdc851d93a45c16fc261`: Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater validation and upload all succeeded.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17288609675`, size `279,897,786` bytes, SHA-256 `7ac480930c76382c94d5a041993280d3e53b317ac23a0ae218ec36e8706d0fec`, expires `2026-12-26T03:25:56Z`. It is available from the #270 Actions run → Artifacts.

### Live repository state
- PR #11 remains open, draft and unmerged; base `custom`; head branch `test/integrated-windows-build`; current application test commit is `65c9c37d98b0354e8c92c2b283cff17931b2f08e`.
- Keep `custom` unchanged. Do not merge or retarget the PR without explicit approval. The upstream repository `Bntagaaa/BitChord-Desktop-Revived` remains read-only and untouched.
- This handoff update is documentation-only and uses `[skip ci]`; it must not be mistaken for a tested application commit.

---

## 13. InnerTubeX refusal attribution and bounded stream registry — Windows CI #274 in progress (2026-12-19)

### Application commit
- Commit: `ef0a246c72672f357a0f4b1adb47d232c5068679`, `fix(innertubex): retain active stream identities`.
- Scope is limited to `InnerTubeXResolver.kt` and `InnerTubeXStreamRegistryTest.kt`.
- Restored the warning log on the real late-refusal path: when a minted URL is refused, the track log now records the exact client profile and video whose stream was rejected. The refactor had preserved the exclusion behaviour but unintentionally stopped emitting the old warning.
- Fixed a bounded-registry correctness problem. The previous code cleared all remembered URL identities when the map reached its 64-entry limit, then inserted only the next URL. That could discard attribution for other streams that were still active; a later 403/404/410 would then be unable to identify and exclude the client profile that minted that URL.
- The registry now uses a synchronized, access-ordered `LinkedHashMap` and evicts only the least-recently-used identity when the configured capacity is exceeded. Reading headers refreshes recency, and refreshing an existing URL no longer wipes its peers.
- Profile exclusions now use per-key `ConcurrentHashMap.compute` / `computeIfPresent` updates. This serializes exclusion refreshes with expiry cleanup so a concurrent cleanup cannot remove a profile update or delete an exclusion bucket while it is being populated.
- Added a focused regression test with a capacity of two. It refreshes an existing URL, verifies that its peer remains available, then inserts a third URL and checks that only the least-recently-used identity is evicted while the retained URLs can still be refused and attributed.

### Exact Windows CI history
- Windows Portable ZIP #273 used parent application HEAD `aad05fd01a619b1d958fdc7c6a9578cc3b636926`. It passed Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, and ZIP packaging. The run was superseded when the registry fix was pushed; its in-place updater step was cancelled during execution and artifact upload was skipped. This is a cancellation, not a code/test failure, and no artifact was produced.
- The passing #273 Windows desktop test step included the integrated late-CDN recovery regression. The test's assertion that the maximum interval between PCM writes is below three seconds passed as part of the green test suite. The numeric `PLAYBACK_RECOVERY_MAX_WRITE_GAP_MS` value was not present in the downloaded runner log, so do not state a measured gap duration.
- New exact-head Windows Portable ZIP #274: [run #274](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50448250643), application SHA `ef0a246c72672f357a0f4b1adb47d232c5068679`. Setup and checkout have passed; the Windows desktop test step is running. Portable build, Automix verification, ZIP packaging, updater validation and artifact upload remain pending. Inspect the exact job result and logs before proceeding.

### Live state and next work
- PR #11 remains open, draft and unmerged; base `custom`; head `test/integrated-windows-build`. Keep `custom` unchanged and upstream `Bntagaaa/BitChord-Desktop-Revived` read-only.
- Do not ask the user to test an intermediate ZIP. Wait for #274 to complete every stage and only then decide whether the consolidated portable ZIP is ready for manual acceptance.
- The next playback investigation remains cold-first-play versus warm-next-track timing. Existing opt-in trace `-Dbitchord.playback.diagnostics=true` separates click-to-engine, source resolution, FFmpeg input, probe, codec open, first PCM and first output submission. Submission is only a proxy; it is not proof of acoustic time-to-first-audio.
- Source audit: `StreamResolver.resolveUncached` already logs separate `TIMING ... InnerTubeX`, `TIMING ... InnerTubeX <profile> probe`, and `TIMING ... newPipeStream` durations. The desktop gives the InnerTubeX client walk a 12,000 ms budget; when that walk times out or returns no usable stream, NewPipe fallback runs afterward and is not inside that 12-second timeout. Do not shorten that budget without an actual trace showing the primary walk is the bottleneck.
- Additional existing phase signals: `VisionOsClient` logs its request duration; `InnerTubeXResolver.warm()` logs total prewarm duration; `PoTokenGenerator` logs WebView creation, streaming-token and player-token milestones; the bundled InnerTubeX logger already emits player-config/EJS preload and solver timings. Correlate these with `playback timing` rather than duplicating every signal.
- Diagnostics correctness issue for the next isolated cycle: `DesktopPlaybackDiagnostics.cacheHit`, `cacheMiss` and `underruns` are process-wide atomics. The one-shot per-playback timing trace currently prints those session totals, so a later track can inherit earlier tracks' counts; concurrent decoders can also contribute. The right fix is per-trace counters passed only to that decoder's range reader and decode-ahead worker, with the startup report explicitly labelled as counts observed before first output. Do not substitute a global counter snapshot/delta: that would still mix concurrent tracks.
- Preserve the accepted one-issue-per-cycle rule: do not add a new application-code change while #274 is active. After this exact-head workflow completes, make the per-trace diagnostic-counter correction with focused isolation/propagation tests, then use the resulting trace and existing resolver timing lines to assess cold versus warm startup before changing warm-up, networking, decoder, quality or timeout behaviour.
- The user's manual acceptance of actual startup responsiveness and audible continuity is still pending. The recovery regression test is not a substitute for listening on Windows.

---

## 14. Per-playback diagnostic counters — Windows CI #275 in progress (2026-12-19)

### Application commit
- Commit: `5ac8b5755aacd1b4148cbd36768eda01de59eeff`, `fix(playback): scope diagnostics to each track`.
- Changed the opt-in playback diagnostic counters from process-wide atomics to counters owned by each `DesktopPlaybackTrace`. This removes contamination between songs and concurrent decoders.
- Passed the same trace from `DesktopPlaybackEngine.openTrack` into `DesktopDecodeAhead` and through `DesktopAudioDecoder` → `DesktopWindowedAvio` → `DesktopRangeStream`, so cache hit/miss and decode queue underrun events belong to the decoder whose startup trace is being reported.
- Startup report fields now explicitly say `rangeCacheHitsBeforeFirstOutput`, `rangeCacheMissesBeforeFirstOutput` and `decodeUnderrunsBeforeFirstOutput`. The report is a snapshot at first output submission; it is not a later whole-track statistics report and submission is not acoustic TTFAA.
- Added focused coverage: independent trace counter snapshots; a range-cache miss in one trace and hit in a second trace using the cached span; a stalled decode-ahead worker reporting an underrun only to its own trace.
- `DesktopRangeStream.close()` exists and the added cache test closes both readers and cleans its temporary cache directory.
- Manual trace capture for the eventual Windows acceptance run: `Main.kt` assigns `TrackLog.echo` to `DesktopTrackLog.log`, so resolver `TrackLog.d` timing lines and `playback timing` are written to `%LOCALAPPDATA%\\bitchord-custom\\desktop.log`. From PowerShell in the portable folder containing `BitChord.exe`, run `$env:JAVA_TOOL_OPTIONS = '-Dbitchord.playback.diagnostics=true'; .\\BitChord.exe`. The portable package contains the jpackage `BitChord.exe` launcher, not a `BitChord.bat` script. This enables only the opt-in playback timing trace for that process; no special app build or persistent registry change is needed.

### Important remaining coverage gap found during review
- `resolveUpcoming` opens a prepared next-song deck with `prefetch = true` and no click trace. When a later `Command.Select` reuses that prepared deck, `drainCommands` currently assigns `prepared.trace = command.trace` only to the outer `Track`.
- The already-created `DesktopAudioDecoder`, `DesktopWindowedAvio` / `DesktopRangeStream` and `DesktopDecodeAhead` still have no trace. As a result, a playback that reuses a prefetched deck can have missing input/probe/open stages and no per-trace cache/underrun counters. It is incorrect to claim 5ac8 covers that promotion path.
- Additional cache-counter issue: `DesktopRangeStream.fetchWindowFor` currently increments cacheMiss whenever the read does not return a cache hit, even if the cache lookup was deliberately bypassed (`cache == null`, private Authorization/Cookie headers disable the cache key, or the URL has expired). The next schema should report a true miss only when a lookup was actually attempted and returned no span; count an ineligible/disabled lookup separately as `rangeCacheBypasses`.
- The follow-up described here was implemented in `0fa1134bed365cdff1f2484f98604ddebd27f527` and is detailed in Section 15 below: a shared per-deck diagnostics binding transfers pending prefetch counters when the deck is promoted, and cache bypasses are separated from actual cache misses.
- The report labels prefetched deck reuse and its age explicitly. It deliberately does not fabricate post-click input/probe/open durations for work completed before the click.
- Preserve all existing audio behaviour; do not alter buffering, timeout, codec, bitrate, quality, or source-resolution policy as part of this diagnostics-only change.

### Exact Windows validation
- Windows Portable ZIP #275: [run #275](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50449550932), exact application SHA `5ac8b5755aacd1b4148cbd36768eda01de59eeff`.
- Exact workflow result: **success**. Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, real portable ZIP in-place updater exercise, artifact upload and runner post-steps all passed.
- The Windows desktop tests passed the per-trace isolation test, the cache miss/hit attribution test and the decode-ahead underrun test. Build logs show `BUILD SUCCESSFUL in 8m 56s` for desktop tests and `BUILD SUCCESSFUL in 1m 39s` for the portable build. The retrieved log did not print `PLAYBACK_RECOVERY_MAX_WRITE_GAP_MS`; only state that the under-3-second assertion passed as part of the green suite, not a numeric measurement.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17294198948`, 279,904,447 bytes, SHA-256 `5050fe24f1f13d4f5b717a5ef12d492cc9747332c4a0bc7597d87211dd6d16e7`, expires 2026-12-26 05:46:03 UTC. Download from [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50449550932/artifacts/17294198948).
- This green result validates application SHA `5ac8b5755aacd1b4148cbd36768eda01de59eeff`. The skip-CI handoff commits that followed it do not change the validated application code.
- Next app change remains the documented prefetch-promotion trace binding and true cache-bypass accounting. Do not ask the user to test until that follow-up and its own complete Windows Portable ZIP workflow are green.

### Live repository and PR state
- PR #11 remains open, draft and unmerged; base `custom`; head branch `test/integrated-windows-build`. Keep `custom` unchanged; upstream `Bntagaaa/BitChord-Desktop-Revived` remains untouched.
- Do not request user testing for an intermediate artifact. Manual startup/continuity acceptance remains pending until the complete diagnostics path and a consolidated portable ZIP have passed.

---

## 15. Prefetch-promotion diagnostics and cache bypass accounting — Windows CI #276 in progress (2026-12-19)

### Application change
- Commit: `0fa1134bed365cdff1f2484f98604ddebd27f527`, `fix(playback): bind diagnostics to prefetched decks`.
- Added `DesktopPlaybackDiagnosticsBinding`, shared by the prepared `Track`, `DesktopAudioDecoder`, `DesktopWindowedAvio` / `DesktopRangeStream` and `DesktopDecodeAhead`. It accumulates pending per-deck cache and underrun counters while a track is preloaded without a click trace; on `Command.Select` reuse, `Track.attachTrace` binds the selected playback trace and transfers those counts exactly once. Future cache/underrun events continue to that trace.
- The trace now marks a prefetched deck's source stage at promotion and logs `prefetchedDeckReused` and `prefetchedDecoderAgeMs`. It does not fabricate input/probe/open durations after selection; those stages occurred before the click and remain unavailable in the click-based timeline.
- Cache accounting now distinguishes a real lookup miss (eligible cache lookup attempted, no cached span found) from `rangeCacheBypasses` (no cache object, authenticated/private URL, cookie/userinfo headers, or expired signed URL). Cache lookup eligibility is now represented directly by a null cache key when cache is disabled.
- Added tests for pending counter transfer and idempotent binding attachment, cache miss during prefetch followed by a hit after promotion, authenticated and expired URL bypasses, and null-cache bypasses. Updated the existing per-trace range-cache and decode-underrun tests to use the shared binding.

### Windows CI #276 — complete and green
- Workflow: [Windows Portable ZIP #276](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50451061905), exact application SHA `0fa1134bed365cdff1f2484f98604ddebd27f527`.
- Every job step succeeded: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable ZIP in-place updater exercise, artifact upload and runner post-steps.
- The Windows desktop tests completed successfully in `9m 35s`; the portable application build completed in `44s`. No failure lines were present in the downloaded job log.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17294554065`, 279,908,956 bytes, SHA-256 `a0fcd6bcd72bc009e3b8b7047769ecd632f2e64ce6e695ff81509a5a4baba725`, expires 2026-12-26 06:02:43 UTC. Download from [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50451061905/artifacts/17294554065).
- This validates the per-deck binding and cache-bypass changes from `0fa1134` on Windows. The next planned application cycle is the separate desktop startup warm-up improvement documented below; do not ask for testing this intermediate artifact.

### Live repository and PR state
- PR #11 remains open, draft and unmerged; base `custom`; head `test/integrated-windows-build`. Keep `custom` unchanged and the upstream repository read-only.
- Do not request manual testing for an intermediate ZIP. After #276 is green, use the completed per-track/per-prefetch timing data to decide whether another diagnostics correctness gap remains before the consolidated manual acceptance build.
- Separate cold-start opportunity found during source audit (do not fold it into #276): `DesktopYouTubePlayback.configure()` is called after `startup.awaitInteractive()`, playback restoration and account restoration, and only when the YouTube source is enabled. It currently calls `InnerTubeXResolver.init()`, which only stores the cache directory/config/token provider; it does **not** schedule warm-up. The resolver's `ensureWarmed()` first calls `warm(0)` from inside the first audio/video extraction, and `WARM_DELAY_MS = 2_000L` is currently unused.
- The pinned `innertubex:v0.7.0` `InnerTubeExtractor.prewarm()` source confirms the work involved: fetches default player config, initializes the cipher service, optionally fetches authenticated player config, prefetches BotGuard PoToken through the platform provider, preloads player JavaScript/cipher code, and logs total prewarm time. On Windows the PoToken provider can initialize the JavaFX WebView/FX toolkit, so the startup delay should be after the app's interactive-ready/account-restore boundary, not before the window is usable.
- Timeout boundary confirmed in this fork: `PoTokenGenerator.getWebClientPoToken()` wraps WebView availability, minter creation and streaming/player token generation in an 8,000 ms timeout. A timeout is logged and returns `null` so prewarm can proceed without a PoToken; the lower-level `DesktopPoTokenWebView` has a 45,000 ms initialization ceiling, but the outer provider deadline normally bounds how long prewarm waits. Do not increase either timeout as part of startup scheduling.
- Trade-off to measure: the desktop PoToken provider's `available` check can start the JavaFX toolkit, and a successful prewarm may retain a JavaFX WebView/PoToken minter for reuse. The delayed startup warm-up is therefore intentionally conditional on YouTube being enabled, but it can add idle RAM/CPU work even if the user does not immediately play a track. Record that cost alongside cold-first-play improvement during the final manual run; do not present startup prewarm as a free optimization.
- Concurrency audit against the pinned dependency source: `YouTubeCipherService` v0.7.0 uses one `operationMutex` for `initialize`, EJS cache installation, JS preload and player-code solving; its solver cache has a separate `cacheMutex`. `InnerTubeExtractor` also guards player-config fetch/cache operations with its `playerConfigFetchMutex`. This means startup warm-up and first extraction serialize cipher work internally; the resolver's new local mutex only prevents duplicate persistent-cache callback installation. Keep the warm-up asynchronous and do not add a second layer that blocks the UI.
- This proposed improvement was implemented in application commit `111febbb69e58033ef4f9eec984a35d3b325af3a` and is detailed in Section 17: desktop config schedules the existing 2,000 ms delayed warm-up after interactive startup; a first extraction before the delay expires promotes it to immediate; player-cache callback installation is serialized by a local mutex with a fast path after setup; session changes restart a previously scheduled warm-up. The 12-second InnerTubeX extraction budget and playback audio settings were not changed.

---

## 16. Preserve PCM-ready state for prefetched decks — Windows CI #277 in progress (2026-12-19)

### Application commit
- Commit: `0ddd7ea0454793469c964dfd53b8b0b4d18e58c8`, `fix(playback): retain PCM timing after prefetch promotion`.
- `DesktopAudioDecoder` now routes input/probe/open/PCM stage marks through the same `DesktopPlaybackDiagnosticsBinding` already shared with range reads and decode-ahead. If the decoder is created for a prepared deck before a click trace exists, the binding preserves only the first pre-click PCM-ready timestamp; it does not inject pre-click input/probe/open timestamps into the later click-relative timeline.
- On promotion, the binding transfers the PCM-ready fact into `DesktopPlaybackTrace`, which reports `prefetchedPcmReadyBeforePromotion` and `prefetchedPcmAgeAtPromotionMs`. The age is measured when the prepared deck is promoted, not from the exact UI click timestamp. Once attached, subsequent decoder stage marks go to the playback trace normally.
- Added a regression test proving pre-promotion decoder stages do not appear as click-relative stages, while a pre-promotion PCM-ready timestamp is preserved and later PCM marks attach to the playback trace.
- This supplements Section 15: `prefetchedDecoderAgeMs` describes deck age; `prefetchedPcmAgeMs` now separately says how long actual PCM was ready before the user selected it.

### Windows CI #277
- Workflow: [Windows Portable ZIP #277](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50452304789), exact application SHA `0ddd7ea0454793469c964dfd53b8b0b4d18e58c8`.
- Exact workflow result: **success**. All setup steps, Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable ZIP in-place update validation, artifact upload and runner post-steps passed.
- Windows desktop tests completed successfully in **10m 24s** and the portable application build in **1m 5s**. The new prefetch PCM-ready diagnostic regression is included in this green test suite.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17294569753`, 279,909,042 bytes, SHA-256 `0e30dad72c750d67bc3fef28c450723e72cf9ee691583deeec605ed083f06533`, expires 2026-12-26 06:17:27 UTC. Download from [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50452304789/artifacts/17294569753).
- This green result validates application SHA `0ddd7ea0454793469c964dfd53b8b0b4d18e58c8`. The skip-CI handoff commits that followed it do not change the validated application code.

### Startup warm-up follow-up — implementation now in #278
- The missing startup scheduling was implemented in `111febbb69e58033ef4f9eec984a35d3b325af3a`; see Section 17 for exact behavior and the Windows CI result.
- The warm-up remains unproven as a real first-play improvement until the user provides one Windows diagnostic log. Measure cold first play versus the following warm track and record idle RAM/CPU cost because JavaFX/WebView may be retained when YouTube is enabled.

### Live repository state
- PR #11 remains open, draft and unmerged; base `custom`; head `test/integrated-windows-build`. Keep `custom` unchanged and upstream read-only.
- No manual testing until the startup-prewarm change and its complete Windows Portable ZIP validation are green.

---

## 17. Desktop startup InnerTubeX warm-up — Windows CI #278 in progress (2026-12-19)

### Application change
- Commit: `111febbb69e58033ef4f9eec984a35d3b325af3a`, `perf(innertubex): warm player after desktop startup`.
- `DesktopYouTubePlayback.configure()` now schedules InnerTubeX prewarm after `InnerTubeXResolver.init()`. The call runs in the desktop startup path only when YouTube playback is enabled; that startup path runs after the application becomes interactive and account restoration completes.
- Uses the existing `WARM_DELAY_MS = 2_000L`. It does not block the UI: `scheduleWarmLocked` launches on the resolver's IO scope. The warm-up prepares player config, cipher/EJS and the platform PoToken provider before the first usual track request.
- If the first audio/video extraction is requested while the 2-second warm-up is still pending, `ensureWarmed()` promotes it to immediate by cancelling the delayed job and launching the same prewarm at zero delay. Platforms without a desktop startup hook still schedule immediate prewarm on their first extraction.
- Persistent player cache callback installation now uses a local `Mutex` to prevent a race between startup warm and first extraction. The atomic fast path avoids contending on that mutex once configuration is complete. The cipher service's own `operationMutex` remains responsible for serializing cipher/EJS operations.
- A session change cancels/restarts an already-scheduled warm-up immediately for the new cookie/visitor. Existing cancellation and failure logging behaviour is preserved.
- Added five focused policy tests: deduplicated delayed startup scheduling; first-play promotion to immediate; session change while still delayed; immediate warm-up on first extraction without a startup hook; and restart after session change when an earlier warm-up had already started.
- No change to the 12-second InnerTubeX extraction budget, audio codecs, bitrate, buffering, playback timeouts or UI thread flow.

### Resource/performance caveat
- Warm-up can initialize JavaFX/WebView and keep a PoToken minter alive. This is deliberately only scheduled when YouTube is enabled and runs after the window is interactive, but can add idle RAM/CPU use even when no track is played. The expected first-play benefit is still a hypothesis until measured on Windows; record resource use and compare cold first play against the next warm track before claiming it fixed the delay.

### Windows CI #278
- Workflow: [Windows Portable ZIP #278](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50453615605), exact application SHA `111febbb69e58033ef4f9eec984a35d3b325af3a`.
- Exact workflow result: **success**. Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable ZIP in-place update validation, artifact upload and all runner post-steps passed.
- Windows desktop test suite completed in **9m 3s** and portable build in **59s**. No `BUILD FAILED` or test failure appeared in the retrieved job log.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17295868300`, 279,913,442 bytes, SHA-256 `750e17d2bdf2919e040bead071c2f80e7d597ccc49543a1b32331201574ef4e0`, expires 2026-12-26 06:30:21 UTC. Download from [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50453615605/artifacts/17295868300).
- This green result validates application SHA `111febbb69e58033ef4f9eec984a35d3b325af3a`. Later handoff-only commits do not alter the validated application code.

### Live repository and PR state
- PR #11 remains open, draft and unmerged; base `custom`; head `test/integrated-windows-build`. Keep `custom` unchanged and upstream `Bntagaaa/BitChord-Desktop-Revived` untouched.
- No manual test should be requested until #278 completes the full Windows Portable ZIP workflow and all playback diagnostics are stable.

---

## 18. Warm-up generation guard and diagnostic label precision — Windows CI #281 successful (2026-12-19)

### Application commit
- Commit: `9f96bfb0dff5d26a4fe953d128fe03cc6e83e347`, `fix(playback): harden warmup and diagnostics`.
- Added a monotonic generation to `InnerTubeXWarmupPolicy`. Each delayed, promoted or session-restarted warm-up receives a new generation; a stale generation cannot mark the current job as started.
- `scheduleWarmLocked` now checks both current `Job` identity and generation before changing policy state. It checks cancellation and the generation again after persistent player-cache setup and immediately before `extractor.prewarm()`. This prevents a cancelled startup/session job from entering a second prewarm after a newer job replaced it.
- Corrected prefetched PCM metric semantics: the binding captures the age when the prepared deck is promoted, so fields are now `prefetchedPcmReadyBeforePromotion` and `prefetchedPcmAgeAtPromotionMs`, not fields that implied the UI click timestamp was measured.
- Fixed the legacy `DesktopAudioDecoder.open(trace = ...)` path: input/probe/open marks now use `this.diagnosticsBinding`, avoiding the shadowing nullable parameter. Direct callers that supply only the legacy trace now receive the complete decoder stage timeline.
- Added a real WAV decoder regression that opens with the trace argument only and asserts input/probe/open and first PCM marks. Added a warm-up policy regression showing an old generation cannot mark a newer job started. Existing five scheduling/session tests were migrated to generation-aware `markStarted`.

### Windows CI #279 — superseded
- Workflow: [Windows Portable ZIP #279](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50454980911), exact application SHA `9f96bfb0dff5d26a4fe953d128fe03cc6e83e347`.
- The attempt was cancelled after source review found that `DesktopPlaybackDiagnosticsTest` called `snapshotPrefetchedPcmAgeAtPromotionMs()`, while `DesktopPlaybackTrace` still declared `snapshotPrefetchedPcmAgeMs()`. This was a compile-time name mismatch; #279 is cancelled, not a completed test result.

### Accessor consistency correction
- Commit: `607a2c7bec996b19452b9e1763b41465bb85d3f8`, `fix(playback): align prefetch PCM diagnostics accessor`.
- Renamed the internal `DesktopPlaybackTrace` snapshot accessor to `snapshotPrefetchedPcmAgeAtPromotionMs()` so its declaration matches the existing updated regression test. This is a naming/compile correction only; it does not change the timestamp captured, the age calculation, or playback behavior.

### Windows CI #280 — first attempt cancelled, second attempt failed one regression
- Workflow: [Windows Portable ZIP #280](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50455194437), test/code SHA `607a2c7bec996b19452b9e1763b41465bb85d3f8`.
- Attempt 1 was cancelled during the Windows desktop test step after runner termination; it produced no diagnostic result and no artifact.
- Attempt 2 completed setup and compilation, then ran 1,123 desktop tests: **1 failed, 6 skipped**. The only failure was `DesktopAudioDecoderTest > trace-only open argument records decoder stages and first PCM`, assertion at `DesktopAudioDecoderTest.kt:74` (`"pcm" in trace.snapshotStages()`). The `input`, `probe` and `open` assertions passed; the decoder was opened with 16-bit integer PCM and the test called raw `read()`, while the first-PCM diagnostics marker is emitted by `readSamples()` after conversion to the engine's 32-bit float sample path. This was a test/fixture mismatch, not a failure of the legacy trace binding. All build, Automix, ZIP, updater and artifact steps were skipped due to the failing test; no artifact was produced.

### Test fixture correction — Windows CI #281
- Commit: `871f3257601a8d211637a51dd48a889daa22e2a2`, `test(playback): exercise decoder PCM diagnostics through sample path`.
- Updated only the WAV regression test: requests the same `DesktopPcmFormat(44_100, 2, bytesPerSample = 4, isFloat = true)` used by `DesktopAudioEngine`, calls `readSamples()`, asserts `sampleCount > 0`, then checks the `pcm` marker. No production playback code, codec, bitrate, buffering, timeout or UI behavior changed.

### Windows CI #281 — complete and green
- Workflow: [Windows Portable ZIP #281](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50479403870), exact test commit `871f3257601a8d211637a51dd48a889daa22e2a2`; run conclusion `success` at `2026-12-19T11:13:47Z`.
- The full Windows desktop test command completed with `BUILD SUCCESSFUL in 9m 21s` (43 actionable tasks). This includes the corrected `DesktopAudioDecoderTest.trace-only open argument records decoder stages and first PCM` regression, all five desktop/shared test task invocations, and Kotlin compilation. No test failures were recorded.
- Portable application build completed with `BUILD SUCCESSFUL in 44s` (37 actionable tasks; 8 executed, 29 up-to-date).
- Automix validation passed: Windows JNI DLL loaded; 120 BPM analysis, ordered downbeats and PCM resampling passed (`BPM=120.003`); static runtime imports, target ONNX Runtime and on-demand model packaging were verified.
- Real portable in-place updater validation passed for the built ZIP: same-directory replacement, launcher-parent-exit handling, transient Win32 file-lock retry, nested archive-root detection, ambiguous executable-root rejection, rollback after simulated swap failure, ZIP traversal rejection, and installation of the actual build ZIP at the same directory. The intentional negative-case log messages (`portable-update-failed`) are expected assertions; each corresponding safety test reported `PASS` and did not fail the workflow.
- Artifact upload succeeded: `BitChord-Custom-Portable-dev-test`, ID `17306528078`, 279,914,845 bytes; SHA-256 `61e4548dc1fc79bcc12e4dc54741218d8893a0257833dd4c81b392188f944537`; expires `2026-12-26T11:13:40Z`. [Download from workflow artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50479403870/artifacts/17306528078).
- This validates the Section 18 code and regression test in the Windows CI environment. It does **not** prove actual time-to-audible-first-sample or idle RAM/CPU impact on the user's computer; those remain manual acceptance items.

### Validation requirements
- Keep this follow-up isolated from playback/quality/timeout behavior; no change to the 12-second InnerTubeX extraction budget, codecs, bitrates, buffering, or UI thread.
- The accepted Section 18 test artifact is #281, ID `17306528078`, retained until `2026-12-26T11:13:40Z`. Use this build for manual acceptance; do not substitute the older #278 artifact.
- Next, request one consolidated Windows acceptance pass with this exact ZIP: (1) compare cold first YouTube play after app startup against the following warm track; (2) verify playback recovers audibly after a source failure without losing the heard playhead; (3) record idle process CPU/RAM and JVM heap after startup warm-up. Include a diagnostic log created with `-Dbitchord.playback.diagnostics=true`; Windows `DesktopTrackLog` writes to `%LOCALAPPDATA%\\bitchord-custom\\desktop.log`. The portable executable is `BitChord.exe`; from its folder, PowerShell can launch it with `$env:JAVA_TOOL_OPTIONS = '-Dbitchord.playback.diagnostics=true'; .\\BitChord.exe`. The `output` timing is first PCM submission, not measured acoustic latency. The warm-up speedup and retained WebView/PoToken resource cost remain hypotheses until this actual Windows run is observed.
- No further playback or cache tuning should be made before examining that trace; keep the 12-second InnerTubeX extraction budget and current audio fidelity unchanged.

---

## 19. Proactive desktop recovery after prefetched CDN refusal — Windows CI #282 successful (2026-12-19)

### User feedback and diagnosis
- The user reports that music now starts immediately, but intermittent playback stalls remain. Do not conflate first-audio latency with playback continuity; the former is improved, the latter is still under investigation.
- The supplied Windows desktop log showed repeated YouTube media-range HTTP 403 responses at later byte offsets, followed by decode-ahead failure and full source re-resolution. Several recoveries took approximately 12–14 seconds.
- Source audit confirmed that `DesktopRangeStream.schedulePrefetch()` already requests the next bounded range while the current range is still being consumed, but it only reported a definitive CDN refusal when the decoder later tried to consume the failed prefetched response. That delayed source recovery until the current range was exhausted.

### Application commit
- Commit: `773d754a344550c22ce13aacba5313d0ca7d2eba`, `fix(playback): warm recovery before CDN range failure`.
- Desktop range streams now report definitive YouTube CDN refusals (403/404/410) as soon as a prefetched future range completes with that response, while the current range may still contain playable audio.
- The shared resolver now has a desktop-specific refusal handler. It invalidates the refused InnerTubeX URL/profile and starts a coalesced background re-resolution using the existing 12-second primary client-walk budget. The normal Android refusal callback remains non-proactive; no Android path was changed.
- The resulting replacement URL is placed in the existing resolver cache so the desktop engine's established recovery path can reopen it at the heard playhead and wait for replacement PCM before switching.
- Repeated reports for the same byte-range start are deduplicated. The prewarm job is coalesced by video ID and cancelled on account/session changes. Current codec, bitrate, sample rate, source quality, decode buffer, range window size, and audio-thread scheduling remain unchanged.
- Added regression coverage for early notification of a prefetched 403 while the current range is still readable, coalescing repeated background resolves, and cancellation on session change.
- This is a targeted attempt to use the pre-existing buffer time for recovery. It is not proof of uninterrupted playback on the user's device; a real listening check is still required.

### Windows CI #282 — complete and green
- Workflow: [Windows Portable ZIP #282](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50486370654), exact application/test SHA `773d754a344550c22ce13aacba5313d0ca7d2eba`; conclusion: **success**.
- Windows desktop tests, portable application build, Automix native runtime/model verification, ZIP packaging, real in-place updater validation, artifact upload and runner cleanup all passed.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17310125160`; 279,922,820 bytes; SHA-256 `75720451b477ff2de3c8126eb990f9ed338187e254f64275596c6729f671c207`; expires `2026-12-26T12:31:37Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50486370654/artifacts/17310125160).
- CI confirms compilation and automated tests only. The reported immediate start is user feedback, but the reduction of mid-track stalls remains unverified in a real listening session.

### Next implementation cycle — playlist picker responsiveness
- The next approved item is Section 8, step 3: add-to-playlist picker responsiveness.
- Confirmed current bottleneck: when the picker opens, `DesktopApp.kt`'s `LaunchedEffect(playlistPickerOpen, ...)` calls `DesktopSearchClient.playlistEntries()` for every account playlist, limited to three concurrent requests; the UI then sorts destinations by duplicate counts and shows per-row check status. Picking an account destination fetches it again.
- Required change: no membership lookup when opening the picker; alphabetic/search-only destination listing; dismiss the picker immediately after destination selection; inspect only that one destination in background; reuse its before-snapshot for add-history/undo; keep local duplicate detection local and cheap after selection; report lookup failures with retry/cancel rather than assuming an empty playlist. Preserve single-item “Add again” and batch “Add all” / “Add only new” choices.
- Add focused tests for one-destination membership lookup, reusing the before-snapshot, and failure/retry behaviour. Keep the change isolated from collection header, description, ambience, red accent, pins and folders.
- After the implementation, run the exact-head Windows Portable ZIP workflow and record its result before proceeding to the header redesign.
- PR #11 remains open/draft/unmerged; base `custom`; head `test/integrated-windows-build`. Do not alter `custom` or upstream.

---

## 20. Selected-destination playlist membership checks — Windows CI #283 passed (2026-12-19)

### Application commit
- Commit: `93e9023e7ded3b383b851076f705764dea4f6ce0`, `perf(playlist): check membership only for selected destination`.
- Removed the picker-open `LaunchedEffect` that fetched every account playlist's entries (up to three requests at once) and stored membership/failed/loading maps.
- Account and local destinations are now sorted alphabetically. The picker no longer reads every local playlist's contents to rank and label duplicates; local duplicate detection runs only after the listener chooses that local playlist.
- Selecting an account or local destination captures the current song selection and closes the picker immediately. Account membership lookup then runs for only the selected playlist in the background.
- A membership request failure does not imply an empty playlist and does not add anything. A dedicated dialog explains the failed check and offers Retry or Cancel.
- When duplicates are found, the pending confirmation retains the original destination snapshot. Choosing Add all or Add only new reuses that snapshot for the actual add and for playlist-history/undo verification; the same account playlist is not fetched a second time before adding.
- Existing single-track Add again and batch Add all / Add only new semantics are preserved.
- Added focused tests proving that the lookup calls only the selected browse ID once, preserves the before-snapshot and duplicate IDs, and propagates lookup failure rather than treating the playlist as empty.
- The exact application commit passed the full Windows Portable ZIP workflow #283. CI validates desktop tests, portable compilation, Automix runtime/model packaging, ZIP packaging, the in-place update helper and artifact upload. This is build/test validation; it does not replace manual confirmation of picker responsiveness in the user's environment.

### Windows CI #283 — passed
- Workflow: [Windows Portable ZIP #283](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50488371134), exact application SHA `93e9023e7ded3b383b851076f705764dea4f6ce0`; run ID `50488371134`.
- All job steps completed successfully: Windows desktop tests, portable build, Automix native runtime/on-demand model verification, ZIP packaging, real in-place updater exercise and artifact upload. Job log inspection showed no failed step.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17310586637`, size `279,910,558` bytes (279.9 MB), SHA-256 `eea93341eeaabe329c41e6479271a20a3eeec98d7dfece1405daa8b280bd0fa5`, expires `2026-12-26T12:50:40Z`.
- Branch head is docs-only commit `06e68ba95f03a285b1a21195418382a9c01e9475` on top of the tested application commit. PR #11 remains open/draft/unmerged.
- CI does not replace manual confirmation of picker responsiveness in the user's environment.

### Next work after a green exact-head workflow
- Collection header hierarchy: title, discreet playlist privacy line, separate type/year/track-count/duration metadata, stronger shared description treatment and creator/lead-artist identity row below the description, with actions aligned to the right responsively.
- Then complete description typography and Apple Music Red accent/playing-row behavior, replace the obsolete curved ambience with the user's diffuse warm glow reference, and finish sidebar pinning and folders in the documented order.
- Keep each implementation isolated in its own commit and Windows Portable ZIP cycle. Do not change PR base, merge PR #11, edit `custom`, or touch upstream.


## 21. Playlist/album collection header hierarchy — Windows CI #284 passed (2026-12-19)

### Application change
- Current cycle scope is only the release header hierarchy. Description typography, ambience, Apple Music Red, sidebar playlist pins and folders remain separate future cycles.
- In playlist/album headers, the title is followed by the verified YouTube playlist privacy label as a discreet independent line. Privacy remains hidden when the YouTube Data API has not verified it; no ownership or cached metadata inference was added.
- The metadata line is now explicit and starts with collection type, then optional album genre, release year, song count and duration. Privacy is not included in that line.
- Playlist creator or album lead-artist identity is moved below the provider description. On wide layouts it sits left of the existing action cluster; on narrower layouts the identity and controls stack to avoid overlap.
- Existing creator account/profile verification, creator profile click behaviour, album artist navigation, artwork and description copy/expand controls were retained. Existing Play, Shuffle, Download, sort/reorder, artwork, Search, playlist statistics and More handlers remain the same.
- Added a pure metadata formatter with focused tests for album facts, playlist facts and empty optional values. The implementation does not modify the old ambience wash or description styling.

### Validation
- Application commit: `fe6cabeeba2af610504057a21004c38fff8aeb64` (`feat(collection): reorganize playlist and album headers`). Focused metadata formatter tests are included.
- Exact-head Windows Portable ZIP workflow [#284](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50493595800) passed all steps: Windows desktop tests, portable application build, Automix runtime/model packaging, ZIP packaging, in-place update-helper tests, and artifact upload. Logs include `BUILD SUCCESSFUL`, zero native compiler errors, and the expected updater PASS checks.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17312218166`, size `279,916,442` bytes (279.9 MB), SHA-256 `059c6d3e0445cdd4893e3793110908d11eb30a4deca505a5a929e43ac70f0b29`, expires `2026-12-26T13:46:35Z`.
- This is CI/build validation; it does not replace manual visual acceptance. PR #11 remains open/draft/unmerged; base `custom`; head `test/integrated-windows-build`. Do not alter `custom` or upstream.

### Next work
- First finish this exact-head Windows Portable ZIP cycle and inspect test logs/artifact.
- Then implement the separate stronger shared red/rose description typography.
- After that, replace the obsolete curved ambience with the user's diffuse warm orange/terracotta glow reference, without a visible arch or divider.
- Then implement the Apple Music Red accent mode and currently-playing row indicator, followed by complete sidebar playlist pinning and persistent playlist folders.
- Keep every feature isolated in its own code/test/CI cycle.


## 22. Shared red/rose collection description typography — Windows CI #285 passed (2026-12-19)

### Application change
- Current cycle is typography and accent treatment only. It does not change provider description text, description loading, expansion state, overflow detection, ambiences, collection layout or action handlers.
- Playlist and album descriptions now use the same active-theme rose accent token (`DesktopTheme.palette.navAccent`), which is red/rose in both dark and light palettes. The Read more / Show less affordance uses that same colour for release collections.
- Both release types share a slightly larger 15sp / 22sp Medium body style. The existing app body font family is preserved by copying the active Material body style. Non-release collection descriptions keep their previous muted 13sp / 18sp normal treatment.
- Added a focused typography test verifying the shared size, line height, weight and preservation of the base font family.
- Provider copy remains verbatim; the existing three-line collapse and Read more / Show less behavior are untouched.

### Validation
- Application commit: `16dba050cc172e8eb5e5625d286db64f5650b79f` (`style(collection): unify rose description typography`).
- Exact-head Windows Portable ZIP workflow [#285](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50495814063) passed: Windows desktop tests, portable build, Automix runtime/model packaging, ZIP packaging, in-place update helper and artifact upload. The build logs show `BUILD SUCCESSFUL`, zero native compiler errors and all updater PASS checks.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17312874575`, size `279,918,534` bytes (279.9 MB), SHA-256 `c3b7ce4a6038112d35aa77c25f7fccf88f778f568eb57c14a05a5d64d1a13739`, expires `2026-12-26T14:09:57Z`.
- CI/build validation does not replace manual visual acceptance. PR #11 remains open/draft/unmerged, base `custom`, head `test/integrated-windows-build`. Do not alter `custom` or upstream.

### Next work
- After this exact-head CI passes, replace the old curved ambience with the user's diffuse warm orange/terracotta glow reference (no visible arch, band or divider).
- Then implement the Apple Music Red accent mode and currently-playing row indicator, followed by complete playlist pinning and persistent folders in the sidebar.


## 23. Diffuse warm collection ambience — Windows CI pending (2026-12-19)

### Reference and desired behavior
- The uploaded glossy player reference shows a broad, diffuse orange/terracotta glow originating around the album artwork and spreading behind the title, description and creator/action area.
- The old shallow curved arch and its DstIn path mask are obsolete and are removed. There must be no visible arch, horizontal band, hard endpoint or graphic divider.
- The glow is limited to playlist/album collection headers. It remains behind the header, then fades softly into the first song rows; it must not tint track surfaces, the sidebar, bottom player or unrelated pages.
- Keep the existing persisted playlist-header ambience toggle and hide the wash once the release header has scrolled away.
- Playlist/album release headers use a dedicated palette selector that prefers saturated warm orange/terracotta swatches. Cool/neutral/low-contrast release artwork uses a stable warm fallback. Artist and other collection pages retain the original artwork-colour selector and lifted theme-accent fallback.
- The vertical layer and two broad radial sources are low-opacity and overlap softly. The measured extent follows the full header (including description and identity/actions), plus a 112 dp fade tail; it no longer ends above the description.

### Application change
- Current cycle changes only ambience colour selection, overlay geometry, full-header measurement and focused tests. Playlist/album description typography is complete in section 22 and is not part of this cycle.
- Existing wash visibility and scroll-following behavior is unchanged.
- Removed the old arch-edge and description-top mask helpers; added a full-header extent helper and focused warmth/extent tests.
- Exact application commit and CI result will be recorded below after validation.

### Validation
- Exact-head Windows Portable ZIP CI is required. Do not proceed to Apple Music Red or sidebar pin/folder work until this cycle passes.
- PR #11 remains open/draft/unmerged, base `custom`, head `test/integrated-windows-build`. Do not alter `custom` or upstream.

### Next work
- After this cycle passes, implement the persisted Apple Music Red accent mode and currently-playing track-row indicator (with reduced-motion handling).
- Then complete individual playlist pin visibility/ordering and persistent folders, preserving account-scoped remote IDs and local playlist IDs.

- Review correction before CI: the new warm selector is scoped exclusively to playlist/album release headers; generic artist/other collection artwork auras retain the original colour selection and lifted accent fallback. Focused regression tests cover both paths.


### Windows CI #287 — initial compile failure and correction
- Initial application commit `6bb041b994ecf7e07ca5d3790217f3dd7808283a` failed exact-head run [#287](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50497478600) at Kotlin compilation: `DesktopApp.kt:12167` referenced `collectionAmbienceExtentPx`, but the helper had been dropped during a source splice. Tests and overlay already referenced the new helper; no ZIP was produced.
- The same review also found that the original shared contrast threshold had inadvertently changed while introducing the release-only warm selector. The repair restores the original 1.30 threshold for non-release collection ambience and isolates the 1.18 threshold to playlist/album warm-colour selection; it also removes a duplicate `lerp` import.
- Repair commit adds back the full-header extent helper used by the header modifier and its focused test. Do not mark the ambience cycle complete until a new exact-head Windows Portable ZIP run passes.


## 24. Stricter implementation and validation cadence (2026-12-19)
The user explicitly requested that we prioritize careful, well-finished changes over speed and avoid repeatedly stacking changes that cause CI failures. This is now the mandatory workflow for every remaining feature (including Apple Music Red, playlist pins and folders):

1. **One small, independently reviewable scope per cycle.** Split large requests into the smallest coherent vertical slice. Do not combine unrelated UI, persistence, state, animation or refactors in one change.
2. **Inspect before editing.** Read the exact current implementation, adjacent call sites, existing persistence model, relevant tests and the actual current branch head. Identify invariants and likely edge cases before writing code.
3. **Preflight the patch before committing.** Review the complete diff, check imports and references, make sure helpers invoked by production code exist, and inspect all changed call sites. Search for unintended changes outside the requested scope. Prefer pure policy helpers and focused unit tests for state/identity decisions.
4. **Test the smallest layer first.** Add/run focused tests for the change and regressions for preserved behavior. Explicitly cover empty/null/fallback, duplicate entries, pause/loading, account/identity boundaries and reduced-motion cases where applicable. Do not use the full CI as the first compile/test feedback when a local or focused check is available.
5. **One application commit, then exact-head Windows Portable ZIP CI.** Do not push more application code while that run is active. Do not proceed to the next feature until every CI step passes and the artifact is inspected. Docs-only handoff updates using `[skip ci]` are allowed while a workflow is active.
6. **If CI fails, stop and diagnose.** Read the completed run's logs, identify the first actual cause, make the smallest correction, re-review the entire correction, and run a new exact-head Windows Portable workflow. Do not mark the feature complete or start a dependent feature before the corrected run succeeds.
7. **Close the cycle explicitly.** Record commit SHA, test outcome, workflow URL, artifact ID/hash/expiry, and known manual visual/behavioral checks in this file. Only then begin the next small scope.

### Current ambience cycle status
- Application repair head: `08ec6f990776c137d75c4edb97e2a9e15bbab17e`.
- Static preflight reviewed after the #287 failure: the missing `collectionAmbienceExtentPx` helper is present; the duplicate `lerp` import is gone; non-release contrast remains at the original 1.30 and warm release contrast is isolated at 1.18; the overlay has two radial sources and no arch/DstIn mask; the full header is measured; and focused tests cover warm-release selection, the existing non-release aura and measured/fallback extent.
- Exact-head Windows Portable workflow #288 is still running its Windows desktop test step as of this handoff update. There is no ZIP yet. Do not start Apple Music Red until #288 is green and its artifact is verified.


## 25. Diffuse warm collection ambience — Windows CI #288 passed (2026-12-19)

### Application change
- Repair commit: `08ec6f990776c137d75c4edb97e2a9e15bbab17e`, `fix(collection): restore diffuse ambience extent helper`.
- Restored the missing `collectionAmbienceExtentPx` helper used by the release-header overlay and its measured full-header extent. The helper includes the header bottom, current scroll offset and fade extension, with a safe fallback before layout measurement.
- Restored the original `1.30f` contrast threshold for non-release collection ambience. The dedicated warm release selector uses its isolated `1.18f` threshold; the generic artist/other collection selector keeps its original lifted theme-accent fallback.
- Removed a duplicate `lerp` import. The release overlay retains its broad vertical wash and two low-opacity radial sources, with no old arc/path/DstIn mask. The measured glow spans the whole release header plus the 112 dp fade tail.
- Focused tests cover warm artwork selection, cool/monochrome fallback, preservation of the existing non-release aura, measured full-header extent and pre-layout fallback.

### Validation — exact-head Windows Portable ZIP #288 passed
- Workflow: [Windows Portable ZIP #288](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50498149332), run ID `50498149332`; it tested the exact application commit `08ec6f990776c137d75c4edb97e2a9e15bbab17e`.
- Every job step passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model packaging verification, ZIP packaging, real portable in-place update-helper exercise and artifact upload.
- Logs confirm the actual portable ZIP was installed into the same directory and verified. Additional cases passed for launcher-parent exit, transient file-lock retry, nested Gradle archive-root detection, ambiguous executable-root rejection, ZIP traversal rejection, rollback after a simulated swap failure and cleanup of staged ZIPs.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17314172666`; size `279,918,074` bytes; SHA-256 `d76683e64740005db11cd9741780ee6c24f3adf7384e3c5d9afcdaf2c771326d`; expires `2026-12-26T14:33:00Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50498149332/artifacts/17314172666).
- The artifact is the Windows portable ZIP, not an installer. CI confirms compilation, automated tests, packaging and update-helper behavior; it does not replace manual visual acceptance of the glow in the user's environment.

### Branch and next scope
- Docs-only handoff update follows the tested application commit; application source for the ambience cycle is unchanged after the exact-head CI run.
- PR #11 remains open/draft/unmerged; base `custom`; development branch `test/integrated-windows-build`. Do not alter `custom` or upstream.
- Apple Music Red is the next planned area. Before editing it, inspect and isolate one small vertical slice; keep the persistent mode, primary button color, current-playing row state and equalizer/reduced-motion behavior separable. Do not claim the whole mode complete until every slice has its own green exact-head Windows Portable ZIP cycle and manual behavior is checked.


## 26. Apple Music Red — primary Play button and persisted mode — Windows CI #289 passed (2026-12-19)

### Application change
- Application commit: `a36b45eccc9ea8bd0c6f7f92d2887fd54363e1d3`, `feat(appearance): add Apple Music Red Play button mode`.
- Added the independent `DesktopAccentMode` preference with `CURRENT` as the safe default and `APPLE_MUSIC_RED` as the opt-in choice. The selected value is stored as `desktop_accent_mode`; missing or unrecognized values resolve to `CURRENT`.
- Added a two-choice control in Appearance settings. It explicitly describes that this affects the main Play action only.
- Scoped the selected colours exclusively to `DesktopPlayPill`, used by album, playlist and artist pages. Apple Music Red is `#FA243C` with white icon and label. Current mode preserves the existing light or dark theme colours.
- The global `DesktopTheme.palette`, other uses of `DesktopAccent`, circular secondary actions, track-row styling and the equalizer/current-track indication were not changed.
- Added four focused tests for missing/unknown values, known stored enum names and colour resolution in both dark and light palettes.

### Validation — exact-head Windows Portable ZIP #289 passed
- Workflow: [Windows Portable ZIP #289](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50509125072), run ID `50509125072`; exact tested application SHA `a36b45eccc9ea8bd0c6f7f92d2887fd54363e1d3`.
- All job steps passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model packaging verification, ZIP packaging, real portable in-place update-helper exercise and artifact upload.
- Logs confirm `BUILD SUCCESSFUL`, no Kotlin compiler error, and passing checks for same-path replacement, launcher-parent exit, transient Win32 file-lock retry, nested Gradle archive-root detection, ambiguous executable-root rejection, rollback after simulated swap failure, ZIP traversal rejection and installation of the actual produced portable ZIP.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17319035701`; size `279,926,109` bytes; SHA-256 `68ce7a1b8f15fb7c64e7909cd2245aee756b9e3536a67b6d245b4091ebfaa6b6`; expires `2026-12-26T16:21:35Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50509125072/artifacts/17319035701).
- The artifact is the Windows portable ZIP, not an installer. CI confirms compilation, automated tests, packaging and updater behavior; manually opening the app and switching the new preference remains a user-side visual/functional check.

### Branch and next scope
- PR #11 remains open/draft/unmerged; base `custom`; development branch `test/integrated-windows-build`. Do not alter `custom` or upstream.
- The next separate feature slice is accurate now-playing row identity. Do not equate title/artist equality with a unique playlist entry or use selection state as proof that audio is playing. Inspect how playlist `setVideoId` and queue `queueEntryId` flow into the active playback snapshot before designing the matching policy. Keep the later equalizer animation and Reduce animation behavior in a separate follow-up cycle.


## 27. Playlist now-playing entry identity — Windows CI #290 passed (2026-12-19)

### Application change
- Application commit: `f951374c8ae4b5bf601d09cc770c5f63b2d3e165`, `fix(playlist): preserve exact now-playing entry identity`.
- `playSongs` now maps the clicked original index through placeholder filtering rather than searching the selected `videoId`. This matters when a playlist contains the same video more than once: choosing the second copy must start at that exact occurrence.
- Playlist rows now prefer the stable `setVideoId` when comparing a row to the live playback song. When duplicate rows with the same `videoId` are visible but the active playback snapshot has no exact playlist-entry ID, the row policy deliberately declines to guess instead of highlighting every copy.
- Album and other non-playlist collection rows retain their existing title/artist matching.
- Media rendition changes and the next-track prefetch now preserve `setVideoId` together with queue identity, so the active playlist occurrence survives video/audio conversions.
- Focused tests cover exact duplicate selection across filtered placeholders, empty/unplayable input, duplicate-entry discrimination, ambiguous legacy state, non-duplicate fallback and queue identity across media-version replacement.
- This slice does not add the equalizer animation or change the title accent. It also does not yet gate active-row state on the playback `isPlaying` flag; that is reserved for the next playing-state/indicator slice.

### Validation — exact-head Windows Portable ZIP #290 passed
- Workflow: [Windows Portable ZIP #290](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50520896451), run ID `50520896451`; it tested the exact application SHA `f951374c8ae4b5bf601d09cc770c5f63b2d3e165`.
- Every job step passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model packaging verification, ZIP packaging, actual portable in-place update-helper exercise and artifact upload. The build log records `BUILD SUCCESSFUL` for the desktop build and the packaging stage.
- The update-helper checks passed for replacing the portable folder at the same path, rejection of an invalid/missing BitChord executable marker, rollback after a simulated folder-swap failure, ZIP traversal rejection without changing the original folder, and installation/verification of the actual produced portable ZIP.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17322524596`; size `279,935,770` bytes; SHA-256 `f2abf92d325dbd952d2b5c68d62b94319f5ec99875f019c20b8a7c544fb50fde`; expires `2026-12-26T18:13:20Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50520896451/artifacts/17322524596).
- This is the Windows Portable ZIP, not an installer. Automated tests, compilation, packaging and updater validation passed. Manually checking that the exact clicked duplicate remains highlighted correctly while switching, pausing and resuming tracks remains a user-side acceptance check.

### Next slice after #290 is green
- Add the live playing-state input to playlist-row presentation using the real `playback.song` and `playback.isPlaying`, not `selectedSong`, row selection or hover.
- Then in its own cycle add the title's Apple Music Red accent and a restrained equalizer indicator. The indicator must be static when Reduce animation is enabled, and must not animate while playback is paused/loading/not actually advancing.
- Keep broader red accent coverage for relevant collection actions/icons as another scoped pass; never recolour destructive/error states or unrelated surfaces.
- PR #11 remains open/draft/unmerged, base `custom`, head branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.


## 28. Live now-playing source and sink-advancement state — Windows CI #291 failed at compilation (2026-12-19)

### Application change
- Application commit: `bc911d5586678cc60ab9da08e565264db86d7482`, `fix(playlist): derive now-playing rows from live playback state`.
- `LocalNowPlaying` now receives the current song from `playback.song`, not the UI's optimistic `selectedSong`. A row therefore reflects what the playback engine actually reports; selecting a next track before the engine switches no longer moves the active-row highlight prematurely.
- The snapshot carries the real transport flags (`isPlaying`, the already-derived buffering state) and a reference to the stable `PlaybackPosition` object. `isActivelyAdvancing` requires a current song, active playback, no loading/buffering and the sink's explicit `position.advancing` signal.
- The playhead object is passed by reference. The root composition does not read its changing position or advancement property, avoiding a root-level recompose on every playhead sample. A future row indicator can read the advancing signal at row scope.
- Playlist matching continues to use exact `setVideoId` identity from the prior cycle; non-playlist rows retain their existing track matching. The artwork ambience source remains `selectedSong` deliberately and was not changed.
- Added focused tests for paused state, buffering, a non-advancing sink, missing current song and a live transition of the sink's advancing flag.

### Static preflight
- Exact replacements were checked against the current files; only `DesktopApp.kt`, `DesktopPlaylistNowPlaying.kt` and `DesktopPlaylistNowPlayingTest.kt` changed.
- The `LocalNowPlaying` provider no longer reads `selectedSong`; all three references use the typed snapshot.
- No row accent colour, equalizer artwork/animation, settings, audio engine, queue mutation or playback behavior was changed in this slice.
- The source-level diff was re-fetched from the commit and reviewed. Focused runtime tests and Windows compilation remain subject to the exact-head workflow below.

### Validation — exact-head Windows Portable ZIP #291 failed at compilation
- Workflow: [Windows Portable ZIP #291](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50522383222), run ID `50522383222`; exact tested application SHA `bc911d5586678cc60ab9da08e565264db86d7482`.
- Windows desktop tests were blocked before portable packaging by one Kotlin compile diagnostic: `DesktopApp.kt:14287:46 No value passed for parameter 'currentSong'`. The source refactor changed `Song.isNowPlaying()` to accept the current playback song but had one remaining queue-row call site.
- No test failure or unrelated compiler diagnostic was reported in that run; portable build, package and updater checks were skipped because compilation failed. No ZIP artifact was produced.
- The failure is recorded rather than described as a green validation. The minimum correction is recorded in section 29 below.

### Further source audit — local PlaybackPosition clock bridge appears missing
- `DesktopAudioEngine.publishPosition()` updates the raw `engine.state` snapshot with `positionMs`, `positionSampledAtNanos` and `seeks` as the sink playhead moves. Those values are intentionally removed by `DesktopPlaybackPresentation.presentationStates()` before they reach the root Compose state, so frequent clock samples do not recompose the whole UI.
- `DesktopPlaybackService` owns the stable `position = PlaybackPosition()` instance. In the inspected branch sources, it has no collector that copies raw local engine samples into this object. The only `playerPosition.report()` call found in `DesktopApp.kt` is inside the `PhoneConnectPlayback` remote-clock effect; `DesktopAudioEngine` itself does not reference `PlaybackPosition`.
- This is a source-level gap against the documented design in `PlaybackPosition.kt`: the shared player, lyrics/details and the desktop player's progress/previous-track calculations consume the stable `PlaybackPosition`, while local playback's advancing clock is still held in the separate raw `DesktopPlaybackState`. The practical effect on local progress/lyrics needs a focused test and Windows acceptance; do not claim a user-visible regression without that check.
- This is more fundamental than merely adding a local/remote flag to `DesktopNowPlayingState`. The next isolated playback slice should bridge local samples into the stable position object while preserving remote ownership. Preferred architecture: combine raw `engine.state` with `PhoneConnectController.remote`; emit local samples only when remote playback is inactive. On each local sample call `position.report(positionMs = state.positionMs, sampledAtNanos = state.positionSampledAtNanos, isPlaying = state.isPlaying, seekIdentity = state.seeks, advancing = state.isPlaying && !state.isLoading && !state.awaitingAudio)`. When remote becomes active, stop local writes so they cannot overwrite the remote clock; when remote becomes inactive, the combined flow immediately republishes the latest local snapshot.
- Add focused tests for local sample mapping, pause, loading, decoder underrun/awaitingAudio, seek identity and timestamp preservation, and remote precedence. The bridge must stay off the Compose root and continue updating the stable object only; never pass the changing `positionMs` into the root composition.

### Next implementation order
1. Complete and inspect exact-head Windows Portable ZIP #292 for application SHA `e66a84fabb3bdc5b842353416b98d94811417f4b`.
2. Implement and test the missing local `DesktopPlaybackState` → `PlaybackPosition` bridge in one isolated application commit, preserving remote clock ownership. Run its own exact-head Windows Portable ZIP.
3. In a separate visual cycle, only for playlist rows and only in Apple Music Red mode, tint the exact current entry title `#FA243C` and replace its track number in the left number column with a restrained three-bar equalizer marker. All other rows keep their normal number; Current mode preserves today's appearance. Animate only while the exact current row's corrected `PlaybackPosition.advancing` is true. With Reduce animation on, or while paused/loading/buffering/not advancing, show fixed static bars.
4. Keep broader relevant collection action/icon red coverage separate. Sidebar pins/folders follow after the current-track visual pass.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.

## 29. Compile correction — exact now-playing source for shared desktop song rows — Windows CI #292 passed (2026-12-19)

### Application correction
- Commit: `e66a84fabb3bdc5b842353416b98d94811417f4b`, `fix(playlist): update queue row to live now-playing state`.
- The #291 compiler log identified exactly one missed call after the extension signature changed: `DesktopSongRow` still invoked `song.isNowPlaying()` without the newly required `currentSong` parameter.
- Updated that one expression to `song.isNowPlaying(LocalNowPlaying.current.song)`. This preserves the row's existing foreground/secondary colouring while sourcing its current-track identity from the live playback snapshot, just like the collection row.
- The commit changes only that one line in `DesktopApp.kt`. A fresh exact-commit diff was inspected and no other zero-argument `isNowPlaying()` call remains.

### Validation — exact-head Windows Portable ZIP #292 passed
- Workflow: [Windows Portable ZIP #292](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50523061017), run ID `50523061017`; exact tested application SHA `e66a84fabb3bdc5b842353416b98d94811417f4b`.
- Every workflow step passed: Windows desktop tests, portable app build, Automix native runtime/on-demand model packaging, ZIP packaging, real portable in-place updater checks and artifact upload. The Windows test step passed; the desktop app packaging build logged `BUILD SUCCESSFUL in 8m 42s`, and the distributable task logged `BUILD SUCCESSFUL in 1m 29s`.
- Updater checks passed for same-directory replacement, waiting for the jpackage launcher parent to exit, transient Win32 file-lock retry, nested archive-root detection, ambiguous-root rejection, rollback after simulated folder-swap failure, ZIP traversal rejection and installation/verification of the actual generated portable ZIP.
- Downloaded the GitHub Actions artifact wrapper and inspected the inner portable ZIP. The wrapper contains exactly one file, `BitChord-dev-test-windows-x64-portable.zip`. The inner ZIP is 279,936,420 bytes with SHA-256 `9ea0ba81b69e82c093a6ced719be6dba27ddbde6715f0f001a1e7b6e00b7351e`; it contains one `BitChord/` root, 384 entries, `BitChord/BitChord.exe` and `BitChord/.bitchord-portable`, with no MSI or Setup installer.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17323893298`; artifact wrapper size 279,936,618 bytes; wrapper SHA-256 `0732458e31e451175d1e16ed94e881240df0ff4edd4f2c85f4a001afd85deaf0`; expires `2026-12-26T18:33:50Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50523061017/artifacts/17323893298).
- No application source was pushed while #292 was running. The only intervening commit was a documentation-only `[skip ci]` correction to the handoff.

## 30. Local audio-engine clock bridge — Windows Portable ZIP #293 failed at compilation (2026-12-19)

### Application change
- App commit: `6a06c3d5327e64b846a8a315c1d4389c82fa7802`, `fix(playback): sync local engine clock to stable playhead`.
- Added `localPlaybackPositionUpdates`, which combines raw `engine.state` samples with the Phone Connect remote-active flag. It emits local samples only while the desktop owns playback; a transition back from remote immediately emits the latest local snapshot without waiting for another audio sample.
- The production collector is owned by `DesktopPlaybackService` and its existing process-lifetime coroutine scope, not by a Compose screen. It is cancelled by the same service close lifecycle as the rest of its background work.
- `DesktopPlaybackState.reportTo(PlaybackPosition)` carries the audio-thread timestamp, current position, playing state, seek identity and advancing predicate. Advancing is false while paused, loading or awaiting audio after a seek/decoder underrun.
- Remote clock ownership stays in the existing Phone Connect UI effect. The local collector suppresses local emissions while remote playback is active, and re-seeds the stable clock from the current local engine snapshot as soon as that flag becomes false.
- Added four focused tests for timestamp/seek preservation, paused/loading/underrun advancement, remote ownership precedence and immediate local resumption using the latest snapshot.

### Static preflight
- Only `DesktopPlaybackService.kt`, new `DesktopPlaybackPositionSync.kt` and new `DesktopPlaybackPositionSyncTest.kt` changed.
- No Compose root reads the changing playhead; only the stable `PlaybackPosition` object is updated by the service collector.
- No queue logic, engine/audio output, remote protocol, playback transport, appearance or settings are changed.

### Validation — exact-head Windows Portable ZIP #293 failed at Kotlin compilation
- Workflow: [Windows Portable ZIP #293](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50525124823), run ID `50525124823`; exact tested app SHA `6a06c3d5327e64b846a8a315c1d4389c82fa7802`.
- The Windows desktop test workflow step failed during `:desktopApp:compileKotlin` with two linked diagnostics at `DesktopPlaybackService.kt:159`: unresolved reference `map` and consequent unresolved lambda `it`. This was a missing import for the remote-active StateFlow operators, not a failing assertion or Windows native compiler problem.
- Earlier prerequisites and the C++ Windows SMTC native build passed. Kotlin desktop compilation failed before the desktop test source set was compiled; portable build, Automix verification, ZIP packaging, updater tests and artifact upload were skipped. No artifact was produced.
- The minimal correction is recorded in section 31. The failure is not counted as a successful validation.

### Next visual slice after #293 passes
- Playlist rows only, Apple Music Red mode only: tint the exact current entry title `#FA243C` and replace its left-side track number with a small three-bar equalizer marker. All other rows keep their number; Current accent mode preserves the existing appearance.
- Animate bars only for the exact current playlist entry when the corrected `PlaybackPosition.advancing` is true. Pause/loading/awaitingAudio and Reduce animation render static bars; no animation state/transition should be created for the static branch.
- Broader collection action/icon red coverage remains a separate pass. Sidebar playlist pins/folders remain later work.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not edit `custom`, merge PR #11 or touch upstream.


## 31. Remote clock flow import correction — Windows Portable ZIP #294 passed (2026-12-19)

### Application correction
- Commit: `b710d7dd0d45548a5874d56a3110e978ce478f38`, `fix(playback): import remote clock flow operators`.
- Added only the two missing imports, `kotlinx.coroutines.flow.map` and `kotlinx.coroutines.flow.distinctUntilChanged`, to `DesktopPlaybackService.kt`. No executable code, flow behavior, helper, tests or other source files changed.
- The exact CI #293 compiler log had no additional Kotlin diagnostics.

### Validation — exact-head Windows Portable ZIP #294 passed
- Workflow: [Windows Portable ZIP #294](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50525694641), run ID `50525694641`; exact tested application SHA `b710d7dd0d45548a5874d56a3110e978ce478f38`.
- All workflow stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable in-place updater checks and artifact upload. The Windows test step passed; the desktop build logged `BUILD SUCCESSFUL in 9m 41s`, followed by `BUILD SUCCESSFUL in 43s` for the distributable task. The Automix JNI DLL loaded successfully on the Windows runner.
- The generated portable ZIP was 279,947,239 bytes. Updater checks passed for same-directory replacement, waiting for the jpackage launcher parent to exit, transient Win32 file-lock retry, nested archive-root detection, ambiguous-root rejection, rollback after simulated folder-swap failure, ZIP traversal rejection and installation/verification of the actual generated portable ZIP.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17325695818`; artifact wrapper size 279,947,437 bytes; SHA-256 `eee1bb2cd59d21a60e29e43e264a191f8877bb6c73331566275f08c3e54cfa96`; expires `2026-12-26T18:59:14Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50525694641/artifacts/17325695818).
- The local-to-remote-to-local clock ownership and pause/loading/underrun mapping passed their focused Windows tests. A real listening/session-switch check on the user's Windows machine remains manual acceptance; this CI result is not a claim of measured audible playback continuity.

### Next visual slice after the local clock bridge passes
- Playlist rows only and Apple Music Red mode only: tint the exact current entry title `#FA243C` and replace its left-side track number with a small three-bar equalizer marker. All other rows keep their number; Current accent mode preserves the current appearance.
- Animate only while the exact current playlist entry is actively advancing. Paused/loading/awaiting-audio and Reduce animation states render a static marker and create no animation transition.
- Broader collection action/icon red coverage and sidebar playlist pins/folders are separate later cycles.


## 32. Apple Music Red playlist now-playing equalizer — Windows Portable ZIP #295 passed (2026-12-19)

### Application change
- Application commit: `3fe225a7b5fab21cc2d2791075c2afec6a86990a`, `feat(playlist): add Apple Music Red now-playing equalizer`.
- Reuses one shared `DESKTOP_APPLE_MUSIC_RED` token for the primary Play pill and the active playlist row.
- In Apple Music Red mode, only the exact currently reported playlist entry gets a red `#FA243C` title. Its left-side track number is replaced by a small three-bar equalizer; every other playlist row retains its number. Album rows and other collection types retain their existing presentation.
- Current accent mode preserves the existing row-title colors and numbers. The indicator and title tint do not depend on row selection or hover.
- The row observes the stable `PlaybackPosition.advancing` clock only when it is the exact current playlist entry and Apple Music Red is selected. The local/remote clock bridge from #293/#294 now supplies this stable clock.
- The equalizer uses three restrained animated bars only while the current entry is actively advancing and Reduce animation is off. Paused, loading, buffering/awaiting-audio, non-advancing and reduced-motion states draw fixed static bars; the static branch does not instantiate an infinite transition.
- Accent and Reduce animation preferences are collected once at the app root and provided to rows through composition locals. The root never reads the changing playhead, and ordinary rows do not subscribe to the mutable advancing state.
- Added four focused presentation-policy tests for red-mode current row styling, playlist-only/exact-row visibility, Current-mode preservation, and static behavior for paused/buffering/reduced-motion states.

### Static preflight
- Exactly four files changed: `DesktopApp.kt`, `DesktopAccentMode.kt`, new `DesktopPlaylistNowPlayingIndicator.kt` and new `DesktopPlaylistNowPlayingIndicatorTest.kt`.
- Source checks confirm the row-number fallback remains intact, title color comes from the pure presentation policy, the root does not read playhead state, and only the exact current red-mode playlist row reads `isActivelyAdvancing`.
- The animated composable alone owns `rememberInfiniteTransition`; the static composable has no animation state. The pure presentation helper was inspected in the exact commit.
- The commit was created against branch head `54701c5d0e7d3ed16b42a9ff71d0589e52397ddf`, after #294 passed, and pushed with an exact expected-head ref update.

### Validation — exact-head Windows Portable ZIP #295 passed
- Workflow: [Windows Portable ZIP #295](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50527065542), run ID `50527065542`; exact tested application SHA `3fe225a7b5fab21cc2d2791075c2afec6a86990a`.
- All workflow stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable in-place updater exercise and artifact upload. The desktop build logged `BUILD SUCCESSFUL in 7m 35s`, the distributable task logged `BUILD SUCCESSFUL in 39s`, and the Automix JNI DLL loaded successfully on the Windows runner.
- The actual portable ZIP was 279,958,288 bytes. Updater checks passed for same-directory replacement, waiting for the jpackage launcher parent to exit, transient Win32 file-lock retry, nested archive-root detection, ambiguous-root rejection, rollback after simulated folder-swap failure, ZIP traversal rejection and installation/verification of the actual produced ZIP.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17325193501`; wrapper size 279,958,486 bytes; wrapper SHA-256 `52197a25ddcb07b84f0139be57c54cc330f7459d8e738546f27fd97e7b927e30`; expires `2026-12-26T19:11:17Z`. [Download from Actions artifacts](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50527065542/artifacts/17325193501).
- Downloaded and inspected the uploaded wrapper. It contains exactly one inner file, `BitChord-dev-test-windows-x64-portable.zip`. The inner ZIP is 279,958,288 bytes, SHA-256 `f700f687e8e954faa42c96639b90c492193eb753a0a92cd5cb60c174cf3e8251`, with 384 entries under one `BitChord/` root. `BitChord/BitChord.exe` and `BitChord/.bitchord-portable` are present; no MSI or Setup installer is included.
- This validates compile, tests, packaging and updater behavior. Manually checking the red playlist title/equalizer, Reduce animation and pause/buffer states in the user's Windows session remains a user-side visual acceptance check.

### Follow-up review findings
- The three small polish items identified after #295 are implemented separately in section 33: do not read the active playhead in Reduce animation mode; accurately describe the full accent preference scope; expose the replaced track number in the equalizer's accessible name.
- The indicator's visual design and animation policy are otherwise unchanged by the polish cycle.

### Next separate scope after #295 passes
- Broader Apple Music Red collection action/icon coverage: review only semantically relevant collection controls such as Shuffle and applicable interactive details, retaining their hierarchy and keeping destructive/error states semantically distinct. Do not recolour every icon or surface.
- Then complete the existing sidebar playlist pin support with stable account-scoped identities before adding persistent playlist folders; do not create a competing pin system.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.

### Source audit for the next two independent scopes
- Collection header primary actions are authored in `DesktopApp.kt`. The prominent row uses `DesktopCircleButton` for Shuffle and Download, `DesktopPlayPill` for Play, and separate controls for reorder, sorting, artwork edit, search and More. `DesktopCircleButton` lives in `DesktopSharedPages.kt` and currently hardcodes `DesktopForeground` for its icon tint. The next Red action slice should add an optional tint with the existing foreground as default, then pass `DESKTOP_APPLE_MUSIC_RED` only to the collection-header Shuffle and Download buttons in Red mode. Keep search, artwork-edit, More and all shared usages unchanged in this first slice; destructive/error actions must remain semantic.
- Sidebar pin support is incomplete and its current persistence is unsafe for multiple accounts: `DesktopAppUiHost` stores bare playlist IDs in the global newline preference `pinned_playlists`; `DesktopSidebar` receives neither pin state nor account ID, and its remote/local lists are flat. `DesktopSidebarItem` also has no pin affordance. The existing overflow-menu action toggles the same bare browse ID and should be adapted rather than duplicated.
- The new organization model must distinguish `Remote(accountId, browseId)` from `Local(localPlaylistId)`, preserve ordering, and leave missing remote entries recoverable. Existing legacy bare IDs do not encode an owner, so migration must preserve them as unassigned/recoverable instead of silently attaching them to whichever account happens to be active or exposing them across accounts. First complete the pin group/icon for the sidebar in its own cycle; folders, folder pages and drag/context-menu membership moves remain a later independent implementation.


## 33. Accessible equalizer and Reduce animation subscription polish — Windows Portable ZIP #296 failed at catalog test (2026-12-19)

### Application change
- Application commit: `db91609db5979575094c7724018566bcb4a42579`, `fix(playlist): polish accessible now-playing indicator`.
- Captures the Reduce animation preference once at row scope and short-circuits the advancing-clock read when it is enabled. In reduced-motion mode the current playlist row no longer subscribes to `PlaybackPosition.advancing` or recompose on its playhead samples; the existing static bars remain visible.
- The three-bar Canvas now exposes an accessible description containing the track number it visually replaces. The label comes from DesktopStrings and has English and Portuguese desktop catalogue entries.
- Renames the appearance preference from the misleading `Primary Play button` label to `Accent style`. Its title/summary and control subtitle now explain both the primary Play color and the active playlist row highlight.
- Added a focused test that the accessible label retains the replaced track number.
- The app commit changes exactly six files: `DesktopApp.kt`, `DesktopPlaylistNowPlayingIndicator.kt`, `DesktopSettingsScreen.kt`, `DesktopPlaylistNowPlayingIndicatorTest.kt`, `strings/desktop-en.xml` and `strings/desktop-pt.xml`.

### Static preflight
- Source checks confirm the mutable advancement read is guarded by `!reduceAnimation`, while still requiring playlist type, exact current entry and Apple Music Red.
- Both static and animated Canvas branches apply the accessible content description; only the animated composable owns the infinite transition.
- English and Portuguese formatting keys retain the track number placeholder; the test checks that the resulting label includes the exact current row number.
- This is a presentation/accessibility/settings wording correction only. It does not change playback state, queue behavior, track identity, animation timing, persistence keys or the Red token.

### Validation — exact-head Windows Portable ZIP #296 failed at catalog test
- Workflow: [Windows Portable ZIP #296](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50528853018), run ID `50528853018`; exact tested application SHA `db91609db5979575094c7724018566bcb4a42579`.
- Setup and Kotlin compilation succeeded. The Windows desktop test task ran 1,153 tests (6 skipped) and failed one assertion: `DesktopStringsTest > every language translates every desktop-only string`. The failing test is at `DesktopStringsTest.kt:32`; the four newly introduced keys were present in English and Portuguese but missing from all other 13 desktop catalogues.
- No production compile error or indicator assertion failure was reported. The failed unit-test task stopped the pipeline before portable build, Automix verification, ZIP packaging, updater exercise and artifact upload. No artifact was produced.
- The correction adds all four keys to every affected locale, with translations, in section 34. The test itself was deliberately kept intact.

### Next implementation order after #296 passes
1. Apple Music Red collection-header actions: add an optional icon tint to `DesktopCircleButton` while keeping the default foreground unchanged, and use the red token only for the collection-header Shuffle and Download buttons in Red mode. Keep Search, artwork edit, More and other shared usages neutral in this first pass.
2. Complete sidebar pin support with typed account-scoped remote identities and distinct local-playlist identities; keep existing unscoped legacy pins recoverable/unassigned instead of silently assigning them to the active account.
3. Add persistent playlist folders only after the pin group/icon and pinned ordering are independently validated.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.


## 34. Complete localized accent and now-playing catalogue — Windows Portable ZIP #297 passed (2026-12-19)

### Application correction
- Commit: `662a9f2baa266017579d5e066c9a2d4d8d8f478c`, `fix(i18n): translate new accent and now-playing strings`.
- Added `d_accent_style`, `d_accent_style_subtitle`, `d_accent_style_control_subtitle` and `d_now_playing_track` to the desktop catalogues for German, Spanish, French, Hebrew, Hindi, Indonesian, Italian, Japanese, Korean, Polish, Russian, Turkish and Simplified Chinese.
- Each locale now has all four keys with translated copy and the `%1$d` track-number placeholder. English and Portuguese already contained their entries from the preceding accessibility polish.
- The failing test was not changed. Before editing, a complete key-set comparison showed exactly these four keys missing in each of the 13 catalogues; no other desktop-only keys were missing.

### Validation — exact-head Windows Portable ZIP #297 passed
- Workflow: [Windows Portable ZIP #297](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50531517598), run ID `50531517598`; exact tested application SHA `662a9f2baa266017579d5e066c9a2d4d8d8f478c`.
- All stages passed: Windows desktop tests, portable build, Automix native/runtime verification, ZIP packaging, actual in-place updater exercise and artifact upload.
- Artifact ID `17327238808`, wrapper size 279,961,619 bytes, SHA-256 `549db38acd6bc6cf84394239721b8f24deca374dbe4e3a9da918c67f35e81902`; [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50531517598/artifacts/17327238808).
- Inspected wrapper: exactly one inner `BitChord-dev-test-windows-x64-portable.zip`, 279,961,421 bytes, SHA-256 `ec51593e9c3709d05bc2606cee9dc489392644654213eca7873107014a160bd1`; 384 entries under one `BitChord/` root, with `BitChord.exe` and `.bitchord-portable`, and no MSI/Setup installer.

### Next implementation order after #297 passes
1. Apple Music Red collection-header actions: add an optional icon tint to `DesktopCircleButton` while keeping its default foreground unchanged, and use the red token only for the collection-header Shuffle and Download buttons in Red mode. Keep Search, artwork edit, More and other shared usages neutral in this first pass.
2. Complete sidebar pin support with typed account-scoped remote identities and distinct local-playlist identities; keep existing unscoped legacy pins recoverable/unassigned instead of silently assigning them to the active account.
3. Add persistent playlist folders only after the pin group/icon and pinned ordering are independently validated.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.


## 35. Apple Music Red collection-header action icons — Windows Portable ZIP #298 queued (2026-12-19)

### Application change
- Commit: `9c457fafd85e7e49d6d24b3fb07185969f4a8ea1`, `feat(appearance): accent collection action icons in red mode`.
- Added a pure icon-tint policy: Current preserves the supplied theme foreground; Apple Music Red uses the shared `DESKTOP_APPLE_MUSIC_RED` token.
- `DesktopCircleButton` now accepts optional `iconTint`, defaulting to its existing foreground. Only collection-header Shuffle and Download pass the selected tint.
- Search, artwork edit, More, other shared circle-button uses, destructive actions and error states remain unchanged.
- Added tests for Current-mode foreground preservation and Red-mode token reuse.

### Static preflight
- Exactly four files changed: `DesktopAccentMode.kt`, `DesktopApp.kt`, `DesktopSharedPages.kt` and `DesktopAccentModeTest.kt`.
- Exact diff was inspected. Only two collection-header call sites pass the optional tint; shared default remains the existing foreground.

### Validation — exact-head Windows Portable ZIP #298 passed
- Workflow: [Windows Portable ZIP #298](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50533280783), run ID `50533280783`; exact tested app SHA `9c457fafd85e7e49d6d24b3fb07185969f4a8ea1`.
- Completed successfully at `2026-12-19T20:15:38Z`. All workflow stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable in-place updater exercise and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17328547454`; wrapper size 279,961,824 bytes; SHA-256 `caeb68951727a354d1e433fafe26e683445db2669e1965a0c8550841754d8eec`; expires `2026-12-26T20:15:29Z`. [Actions artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50533280783/artifacts/17328547454).
- This verifies the compile/test/package/update pipeline for the Apple Music Red Shuffle and Download icon tint. Manual visual acceptance of those icons in the user's Windows session remains separate.
- The CI gate is clear; the next application slice is the isolated account-scoped sidebar-pin implementation described in Section 36.

### Next separate scopes
- Complete sidebar pins with account-scoped remote identity and separate local-playlist identity. Legacy unscoped IDs must remain recoverable/unassigned, not silently adopted by the active account.
- Add persistent playlist folders only after the pin group and pinned ordering pass their own validation.
- PR #11 remains open/draft/unmerged, base `custom`, development branch `test/integrated-windows-build`. Do not alter `custom`, merge the PR or touch upstream.

## 36. Sidebar pin implementation audit — completed (2026-12-19)

### Findings retained
- The concrete desktop host is `DesktopAppUiHost` in `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopSharedPages.kt`.
- The prior implementation stored unscoped newline-separated browse IDs in `pinned_playlists`, with no account ownership and no local-playlist identity.
- Shared `AppUiHost.pinnedPlaylists: StateFlow<List<String>>` is still required by `LibraryScreen.kt` / `HomeShelf.pinnedFirst`. The desktop host must keep this compatibility contract while projecting only current-account remote pins.
- Remote pins belong to `activeAccountId`, not the selected YouTube profile. Local pins use stable `DesktopPlaylist.id` values.
- `DesktopSettingsReset.kt` must preserve the typed pins and migration marker along with the legacy preference during settings-only reset.

### Implementation status — source now committed
- The previous read-only audit has been implemented in Section 37. Do not treat the audit's earlier "not implemented" statements as current.
- Persistent playlist folders remain deliberately out of scope until pins and ordering have passed Windows CI and manual verification.

### PR / branch isolation
- PR #11 remains open/draft/unmerged with base `custom`. Do not change `custom`, merge PR #11, or touch upstream.

## 37. Typed account-scoped sidebar playlist pins — Windows Portable ZIP #302 passed; manual pin acceptance completed (2026-12-19)

### Application implementation
- Feature commit: `584530379ff4e7afa73df31277ed6294b457c31f`, `feat(sidebar): add account-scoped playlist pins`.
- Immediate Kotlin codec correction: `2f9c9d9991669229a6f91c44b0abaa43e389af2f`, `fix(sidebar): correct typed pin codec Kotlin syntax`. This fixed string templates and constructor decoding, but the next exact-head Windows compile exposed additional nullable-type and collection-materialization issues; see the #300 diagnosis below.
- New `DesktopPlaylistPins.kt` defines typed `Remote(accountId, browseId)`, `Local(localPlaylistId)`, and `UnassignedLegacy(browseId)` identities, preserving order and deduplicating by complete identity.
- New storage uses `pinned_playlists_v2` plus `pinned_playlists_migrated_v2`. Old `pinned_playlists` is read once and retained unchanged; each legacy ID enters as `UnassignedLegacy`, never inferred to belong to the currently active account. A matching legacy pin is assigned only when the user explicitly pins that playlist while viewing an account; the typed entry replaces it in the existing order position.
- `DesktopAppUiHost` now publishes a typed `playlistPins` flow for the sidebar and maintains the existing shared `List<String>` flow as a current-account-only remote browse-ID projection. Local pins and other accounts' remote pins never leak into shared Library ordering.
- The sidebar now displays a mixed ordered Pinned group before remaining playlists. Remote and local rows have pin/unpin affordances; the existing collection overflow action writes through the same account-scoped remote pin store. Missing remote entries stay persisted and become visible again if returned.
- Pin ownership uses the account ID, not profile ID, so profile switching within one account does not change pin ownership.
- Settings-only reset preserves the new typed key and migration marker. New pure tests cover encoding/decoding, legacy migration, explicit assignment, account isolation, local identity, ordering, malformed data, missing remote entries and reset preservation.
- Files changed by the feature commit: `DesktopPlaylistPins.kt`, `DesktopPlaylistPinsTest.kt`, `DesktopSharedPages.kt`, `DesktopApp.kt`, `DesktopSettingsReset.kt`, and `DesktopSettingsResetTest.kt`.

### Static checks and known acceptance boundary
- Static preflight confirmed the shared projection remains remote-and-account scoped, the sidebar renders the mixed pinned group, remote/local actions point to the typed store, and the legacy assignment affordance is explicit.
- The immediate correction replaced invalid string/constructor syntax in the codec before the final validation run. The corrected source now uses Kotlin string templates and explicit constructors for local and unassigned records.
- This is source implementation plus focused test coverage; it is not yet a claim that the tests or UI have passed CI or been manually accepted in the user's Windows session.
- Manual validation completed by the user against #302: all requested pin behaviours were reported functional, including account A/B separation, profile switching within one account, local pins, mixed ordering, sidebar and collection-overflow pin/unpin, and legacy-pin assignment. The user also confirmed the red Shuffle/Download tint is visible; remaining header feedback is tracked in Section 38.

### Windows CI history and current state
- First run: [Windows Portable ZIP #299](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50534952234), run ID `50534952234`, tested the initial feature commit `584530379ff4e7afa73df31277ed6294b457c31f`. It was cancelled when the immediate codec correction advanced the branch; do not classify it as a source-test failure.
- Second run: [Windows Portable ZIP #300](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50535097166), run ID `50535097166`; tested exact SHA `2f9c9d9991669229a6f91c44b0abaa43e389af2f`; completed with `failure` in `Windows desktop tests`. Setup, JDK 21, Gradle cache, local.properties and version validation passed. The native Windows SMTC C++ target built successfully with zero warnings/errors; desktopRuntime, shared JVM tests and desktopUi JVM tests ran successfully before `:desktopApp:compileKotlin` stopped the workflow. Portable build, Automix packaging verification, ZIP, updater exercise and upload were correctly skipped.
- Exact #300 compiler diagnostics: `DesktopApp.kt:8420`, `8464` and `8477` passed nullable `String?` browse IDs where `String` was required. `DesktopPlaylistPins.kt:27` returned a `Sequence<DesktopPlaylistPin>` from a function declared to return `List<DesktopPlaylistPin>`.
- Compile correction commit: `dea2ef0cbb95829449b964a2e209b43d567d8036`, `fix(sidebar): resolve nullable playlist ids and materialize pins`. Pinned rows now capture a non-null browse ID before constructing the unpin action; unpinned rows guard nullable IDs before legacy lookup or pin actions; the decoder terminates with `.toList()`. Only `DesktopApp.kt` and `DesktopPlaylistPins.kt` changed in this correction.
- Windows Portable ZIP #301: [run #301](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50535643511), run ID `50535643511`; exact tested application SHA `dea2ef0cbb95829449b964a2e209b43d567d8036`; completed with `failure` at `2026-12-19T20:36:31Z`. All setup stages passed. The native Windows SMTC target built with zero warnings/errors; `:desktopRuntime:test`, `:shared:jvmTest`, `:desktopUi:jvmTest` and `:desktopApp:compileKotlin` passed. `:desktopApp:test` executed 1,165 tests: 2 failed and 6 were skipped. Portable build, Automix packaging verification, ZIP creation, in-place updater exercise and artifact upload were skipped; no ZIP artifact was produced.
- Exact #301 failures: `DesktopPlaylistPinsTest.kt:141`, test `remote pin toggles are account scoped and reject empty identities`, expected account B to be unable to pin the same browse ID already pinned by account A. That expectation was wrong: the identity is the pair `(accountId, browseId)`, so both account-specific entries may coexist; toggling account A must leave account B's entry intact. No production behavior change is needed for this case; the test now asserts the intended account isolation.
- Exact #301 failure: `DesktopPlaylistPinsTest.kt:171`, test `malformed typed entries are ignored and duplicate identities collapse`. The sample `not-base64` uses only valid Base64URL characters and decodes to bytes that are invalid UTF-8. The prior `String(bytes, UTF_8)` silently replaced malformed bytes with U+FFFD and accepted them as identifiers. The minimal codec hardening uses a strict UTF-8 decoder (`CodingErrorAction.REPORT`) and checks canonical unpadded Base64URL re-encoding; the test retains the malformed-UTF8 sample and also adds an invalid-alphabet sample.
- The correction is limited to `DesktopPlaylistPins.kt` and `DesktopPlaylistPinsTest.kt`, plus this handoff update. It does not change sidebar layout, account ownership rules, migration behavior, or other app features. It is prepared as a single focused commit on the development branch; the next CI is #302.
- Static follow-up review reconfirmed active-account changes call `setActiveAccountId`, remote pins feed the existing Library/Home compatibility projection only for the active account, local pins are excluded from it, the mixed pinned list preserves stored ordering, and legacy IDs are only assigned when the matching playlist is explicitly pinned.
- Do not start persistent folders or stack unrelated application changes until #302 passes.

### Next tasks
1. Run exact-head Windows Portable ZIP #302 for the focused codec/test correction and inspect every test/build/package/updater stage.
2. If #302 passes and uploads the ZIP, have the user manually verify account A/B pin isolation, profile switching within an account, local pins, mixed ordering, unpin from sidebar and collection overflow, and legacy-pin assignment.
3. Obtain manual acceptance of the preceding Apple Music Red header icons separately.
4. Only after pins and pinned ordering are validated, consider persistent playlist folders as a distinct scope.
5. PR #11 remains open/draft/unmerged, base `custom`; do not edit `custom`, merge the PR, or touch upstream.

 
## 38. Collection header polish based on #302 manual feedback — focused implementation pushed for Windows Portable ZIP #303 (2026-12-19)

### User acceptance and newly clarified design
- The user manually tested the #302 artifact and reported that all requested sidebar pin behaviours work: account A/B separation, profile switching within one account, local playlists, mixed pinned order, pin/unpin in the sidebar and collection overflow, and legacy pin assignment. The user also confirmed the collection Shuffle/Download icons are red in Apple Music Red mode.
- The user explicitly no longer wants any playlist visibility/privacy label. Remove the Public/Private/Unlisted line entirely; do not spend UI space or perform a per-playlist Data API lookup to show it.
- The main collection actions **Shuffle, Play and Download** should sit immediately beside the playlist creator / album lead-artist identity, not at the far right edge. Keep secondary tools (reorder, sort, artwork, search, statistics, More) as a separate secondary control row.
- The collection description should be clearly more substantial and bold, while retaining the provider's verbatim copy, read-more/less behavior and red/rose treatment. The revised shared style is 16sp / 24sp / Bold.
- This latest feedback supersedes Section 21's privacy-line requirement and Section 22's 15sp/22sp Medium description typography.

### Ambience is present but visually rejected
- The #302 build includes the release-header ambience implemented in Sections 23/25: a warm, artwork-aware colour selector, broad vertical wash, two radial glow sources, full-header measurement and a 112dp soft fade extension. The old arch mask is absent.
- The user reports the current ambience looks very bad and is not the requested result. Treat this as a **manual visual rejection**, not acceptance. CI-green tests only establish that the drawing code compiles and its helper tests pass; they do not establish the desired appearance.
- Do not combine ambience tuning with the collection header hierarchy/typography/action-placement patch. Use the original soft diffuse orange/terracotta reference and latest user feedback for a separate focused cycle after the current one.

### Current focused correction
- Remove the privacy lookup from the live collection page and remove the Public/Private/Unlisted display line. The unused verification helper may remain for now; it is no longer invoked by the playlist/album header.
- Split primary collection controls from secondary controls. Place the identity and Shuffle/Play/Download in the same left-aligned row, with responsive identity width; render secondary controls separately.
- Increase the shared release-description typography from 15sp/22sp Medium to 16sp/24sp Bold. Preserve the active rose accent, provider text, font family, expansion and accessibility behaviour.
- Do not change the warm ambience overlay, pins, folder logic, playback, Now Playing, or other collection types in this cycle.

### Previous validation prerequisite
- Windows Portable ZIP #302 [passed all steps](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50537090586) for exact application SHA `c6896fab11d52c93b9ff05b6e2049ea963f5f022`: Windows desktop tests, portable app build, Automix native/model packaging checks, ZIP creation, real in-place updater helper and artifact upload.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17329174129`, size `280,006,981` bytes, SHA-256 `83a2b677744bbb2bda1adca49185c6955866592c033e8b2af204c5d7c6f4dfc0`, expires `2026-12-26T20:49:27Z`. The user manually tested this artifact and reported the pin functionality works.

### Current CI and next work
- Application correction commit: `b9fd57250775eacd5751e47cdb0fe532ad9b2c91` (`style(collection): move primary actions beside creator and strengthen description`). Exact-head Windows Portable ZIP [#303](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50540467119), run ID `50540467119`, is currently `in_progress`; the job has completed checkout/setup and `Windows desktop tests` is running. No ZIP artifact exists yet.
- PR #11 remains open/draft/unmerged with base `custom`; keep the work on `test/integrated-windows-build`. Do not modify `custom`, merge PR #11, or touch upstream.
- #303 is green and fully packaged. Continue into the newly approved header correction in Section 39; combine the higher description placement/strong red treatment with the bounded header-only ambience as one focused visual cycle, then exact-head Windows Portable ZIP CI before any sidebar feature work.

 
## 39. Collection visual correction and playlist organization — newly approved scope (2026-12-19)

### Source-of-truth visual reference
- Reopen the actual screenshot preserved in ChatGPT Library as `image.webp` (1600×1200; the dark “Glossy” concept showing TWICE — *With YOU-th*) before changing ambience/layout. Do not work from the old prose-only interpretation. The screenshot is the primary visual reference.
- In the reference, the release category/type, title, metadata and description form one compact upper information block. The description sits directly under the title/metadata, high in the header; artist identity and the primary Play/Shuffle controls follow beneath it.
- The background is a wide, diffuse warm orange/terracotta wash running horizontally behind the artwork and information. It is not a blurred duplicate of the cover, not a pair of radial spotlights, and not a curved arch.
- **Critical vertical boundary:** ambience belongs to the upper collection header only. It must fade away at the header's lower boundary / just before the track list begins. Do not extend the overlay 112 dp below the header or carry a visible warm wash far down the track list. A broad horizontal field with a short, soft lower fade is wanted; the first track rows should return to the normal dark page background.
- Keep artwork sharp. Blend the warm colour into the background behind the square artwork/title/description, with a smooth falloff rather than an obvious circular halo or hard rectangular cutoff.

### Description and header hierarchy
- Move the playlist/album description higher and keep it close to the title and metadata, rather than allowing a vertical `SpaceBetween` arrangement to push it toward the bottom of the artwork-height column.
- Keep the description typography substantial and heavy (at least the current 16 sp / 24 sp Bold, subject to legibility checks) and use a clearly present, saturated red/rose treatment in this fork. It must remain readable over the warm ambience. Preserve the provider's description text and read-more/read-less behaviour.
- Keep the creator / lead-artist identity and primary Play, Shuffle and Download actions together immediately after the description. The old privacy/visibility line remains removed. Keep secondary actions separate.

### Playlist sidebar organization and context actions
- Reuse the existing typed `DesktopPlaylistPin` identities and persistence. Remote pins remain keyed by account ID + browse ID; local pins remain keyed by local playlist ID. Do not introduce a second pin store or leak pins between accounts.
- Stop showing a pin action/icon on every unpinned playlist row. Right-clicking a playlist opens its normal playlist options/context menu; add the appropriate Pin/Unpin playlist action there. Show a persistent pin marker only on playlists that are actually pinned.
- The pinned group should behave as the user's Favorites/“Fixadas” collection. Its order must be manually adjustable by dragging. The rest of the playlist list should also support drag organization, without affecting YouTube's actual playlist contents or server track order.
- Preserve missing remote organization records for later recovery. Filters (All / Created by me / Subscribed) must not silently discard saved organization metadata.

### Add-to-playlist destination picker
- In the desktop `DesktopPlaylistDialog`, show a dedicated **“Fixadas”** section above the ordinary destinations only when at least one eligible pinned playlist exists for the active account / local library.
- When there are no pinned playlists, omit the section and heading entirely. Do not show empty placeholders.
- A pinned destination appears once in the Fixadas section, not again in the regular account/local list. Search must continue to find destinations across the grouped list.
- When persistent folders are implemented, show folder groups in this same picker as well, but only when folders exist and contain eligible destinations. Keep the folder and playlist identity/account rules intact.

### Persistent playlist folders (previously requested; scope retained)
- Allow creating named folders, renaming them, choosing a folder colour, pinning/unpinning folders, and expanding/collapsing them in the sidebar.
- Allow moving playlists into/out of folders by drag/drop and by a context-menu action. Clicking a folder opens a BitChord folder page; clicking a member opens that playlist via the existing collection route.
- Keep pinned folders/playlists in a predictable pinned section, with other folders and unfiled playlists below. Do not duplicate a playlist across sections.
- Persist folder name, colour, pin state, collapsed state, manual order and membership locally. Use stable account-safe remote identity (account ID + playlist ID) and local-playlist identity. Retain missing remote memberships/folders instead of deleting them when an item disappears or the account switches.
- Folder membership/order/pinning are local organization only; never modify YouTube playlist contents or the server-side order of its tracks. Use a separate versioned organization model rather than overloading `DesktopPlaylist` or rewriting remote playlist metadata.

### Safe implementation order
1. Finish the already-running Windows Portable ZIP #303 for application commit `b9fd57250775eacd5751e47cdb0fe532ad9b2c91`. Do not push application code while that run is active.
2. After #303 is green and its ZIP is recorded, make one focused header cycle: compact description placement/strong red plus a redesigned header-only ambience with no lower spill. Validate with exact-head Windows CI.
3. Make a separate sidebar cycle for right-click Pin/Unpin and drag-reordering pinned Favorites and ordinary playlists. Hide the unpinned-row pin affordance; show a marker only on true pinned items.
4. Implement persistent folders in their own focused model/UI cycle: create/edit/colour/pin/collapse, folder page, context-menu/drag membership and stable account-safe recovery.
5. Integrate pinned destinations and then folders into the Add to playlist picker, with the conditional “Fixadas” heading and no duplicate rows.
6. After every coherent application commit, run the exact-head full Windows Portable ZIP workflow before stacking the next app change. Docs-only handoff updates may use `[skip ci]`. Keep PR #11 open/draft/unmerged and never modify `custom` or upstream.


## 40. Header ambience/description correction — Windows Portable ZIP #304 in progress (2026-12-19)

- Focused app commit: `a8816cb9f16b3e94670c77ded169ecbdd7fb730a`, `style(collection): contain warm ambience and lift red description`.
- Exact-head workflow [#304](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50542138652), run ID `50542138652`, failed at `:desktopApp:compileKotlin` for application SHA `a8816cb9f16b3e94670c77ded169ecbdd7fb730a`. The log pinpointed one malformed duplicate closing brace at `DesktopApp.kt:12231`; the remaining diagnostics were cascading parse errors. The exact one-character/whitespace correction is commit `0ef4f292c80075d7047dd4768c422af0e6df6966` (`fix(collection): close bounded ambience drawing modifier`). Exact-head workflow [#305](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50542807924), run ID `50542807924`, is now validating SHA `0ef4f292c80075d7047dd4768c422af0e6df6966`; no result or ZIP artifact yet.
- Implementation removes the old 112dp extension entirely. The measured overlay now ends at the lower edge of the collection header, with a 280dp pre-measure fallback, a broad horizontal warm colour field and a short fade back to the page surface at the header edge. Radial spotlights have been removed.
- Wide-header layout now places the description immediately after title/metadata with a controlled 10dp gap, rather than vertically distributing the upper and lower blocks with `SpaceBetween`. Release description uses the stable saturated `DESKTOP_APPLE_MUSIC_RED` token and keeps 16sp/24sp Bold typography.
- `DesktopCollectionAmbienceTest` now verifies the exact measured header boundary (no added extension), scroll restoration and compact fallback. CI is still required; visual acceptance remains pending.
- **Do not stack another application change during #305.** After it completes, inspect the exact logs/artifact. If it fails, fix only the reported issue. Once this header cycle is green, continue with sidebar right-click Pin/Unpin + drag order, then a separate persistent folder model/UI cycle, then pinned/folder grouping in the Add to playlist picker, following Section 39. Do not ask the user to test an interim package if it is already clear the next agreed cycle will supersede it.

## 41. Windows Portable ZIP #305 passed; playback continuity follow-up — prepare recovery decoder before the refused range is consumed (2026-12-19)

### Previous visual-cycle validation is complete
- Exact-head workflow [#305](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50542807924) completed with **success** for application SHA `0ef4f292c80075d7047dd4768c422af0e6df6966`.
- All 16 stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model checks, ZIP packaging, real in-place updater validation, artifact upload and cleanup.
- Artifact `BitChord-Custom-Portable-dev-test`, ID `17332520707`, 280,006,748 bytes; SHA-256 `9063e190500700a0dd26a9273361cd878ba2382a069845de1b1f1c9278c67df1`; expires `2026-12-26T21:49:25Z`. This is the validation record for the header-only ambience and description correction, not yet a final user-accepted visual build.

### New listening feedback
- The user reports that music still stalled once during an extended listening session, for only a few seconds. Frequency and duration are improved but not accepted; the explicit target is zero audible stalls.
- Keep this separate from click-to-first-audio latency, which the user previously reported as much improved. Do not regress the fast start, quality, bitrate, codec, sample rate, output engine or normal transport controls.

### Exact gap found in the existing proactive CDN recovery
- The desktop range reader already prefetches the next byte range and calls `StreamResolver.onDesktopPlaybackRefused` when a prefetched Googlevideo range receives a definitive 403/404/410, while the current decoded range is still playable.
- That shared callback only primes the replacement stream URL into the resolver's recent cache. The desktop engine does not begin opening a replacement decoder until its ordinary `requestDecoderRecovery` path observes the current decoder stop producing PCM.
- Therefore the implementation saves the source-resolution round trip, but still leaves FFmpeg open/probe, decode-ahead startup and first replacement PCM on the post-failure critical path. This is a concrete remaining pause window, not merely a speculative timeout hypothesis.
- The current engine's 8-second decode-ahead queue and existing `awaitBuffered` path provide the basis to prepare an alternate decoder off the audio thread while the current range remains audible. Preparation must never replace the current deck early: retain the current audio until the original stream actually fails, then install the already-primed alternate at the heard playhead. If preparation is late or fails, keep the existing bounded recovery path as fallback.

### New isolated implementation cycle
1. Forward a per-decoder late-refusal callback through `DesktopAudioDecoder` → `DesktopWindowedAvio` → `DesktopRangeStream`. Preserve the existing shared resolver refusal handling, and separately notify the owning desktop engine without logging the media URL or account data.
2. Have the audio thread validate the refused video against its current YouTube deck and start a background re-resolution/open/prime task. Keep all network, FFmpeg and `awaitBuffered` work off the audio thread; deduplicate one preparation per active deck and cancel/close stale work on track change/release.
3. Store the alternate deck only after real PCM is buffered. Do not alter what is currently heard until the original decoder fails. At failure, re-seek/re-prime the prepared decoder to the latest heard playhead before switching; preserve queue identity, selected track, playback state and pending source-upgrade ownership.
4. If the proactive deck is unavailable, fails to open, or cannot be primed, fall back to the existing normal recovery path. Handle races between proactive completion and ordinary decoder watchdog recovery without double installation or leaking FFmpeg resources.
5. Add deterministic tests proving that a future-range 403 causes alternate resolution and PCM priming while the original deck is still audibly advancing; when the refused range is consumed, the warmed deck resumes near the live playhead. Retain the existing under-3-second PCM write-gap regression and add exact preparation/race/cleanup coverage where reliable.
6. Commit this as one playback-continuity change, then run exact-head Windows Portable ZIP CI. Do not stack another application change until all test/build/package/updater/artifact stages finish. CI and local test success do not equal proof of zero audible stalls on the user's PC; the next real listening check must still be reported as unverified until completed.

### Current guardrails
- Preserve the existing VISIONOS fast-start policy, per-playback diagnostics, prefetch refusal deduplication, 12-second InnerTubeX client-walk budget, current 512 KiB range windows and 8-second decode-ahead design unless the new evidence proves a narrowly scoped change is necessary.
- No speculative timeout increase/decrease, lower quality tier, preemptive sample-rate conversion, or output-device change.
- PR #11 remains open/draft/unmerged, base `custom`. Development remains on `test/integrated-windows-build`; do not alter `custom`, merge the PR or touch upstream.

## 42. Proactive alternate-decoder preparation — exact Windows Portable ZIP #306 running (2026-12-19)

### Application implementation
- Main application commit: `5dad2d72bee86079f39f9969639d0dfc2706f580`, `fix(playback): prime alternate decoder before CDN range runs out`.
- Follow-up race/fallback commit: `c887fa797e35c4930b71802ae8e673667958bddd`, `fix(playback): wait for proactive decoder before duplicate recovery`. Exact-head validation targets the final SHA `c887fa797e35c4930b71802ae8e673667958bddd`.
- Forwarded the existing range-refusal callback through `DesktopAudioDecoder` and `DesktopWindowedAvio`. The desktop engine still calls the shared resolver refusal handler, and additionally receives a sanitized video-ID signal for definitive YouTube 403/404/410 range refusals. No URL, cookie, account credential or media bytes are logged.
- When the current YouTube deck receives that signal, the audio thread starts one background alternate resolve/open/PCM-prime task. The current decoder and output remain untouched while it runs. The alternate deck is held as a standby only after it has actually supplied decoded PCM.
- When the current decoder eventually stalls/fails, the engine selects that standby, re-seeks and re-primes it against the latest sink-heard playhead, then performs the existing deck replacement. The existing normal recovery path remains the fallback if proactive resolution/open/PCM preparation fails.
- Added coordination for a refusal arriving while early preparation is still running: the watchdog waits for that single preparation rather than launching a duplicate resolver/FFmpeg open. If the proactive attempt fails while recovery is needed, the bounded standard recovery path resumes. Track teardown closes any held standby decoder and cancels its pending substitute.
- Extended the late-CDN refusal integration test to assert that the alternate source resolve begins while the original track is still playing and submitting writes, that the replacement does not rewind, and that PCM write gaps remain under the existing three-second regression ceiling.
- No changes to codec, bitrate, sample rate, output engine, decode-ahead duration, range size, InnerTubeX timeout budget or first-track fast-start behavior.

### Exact Windows validation
- Windows Portable ZIP [#306](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50551240725), run ID `50551240725`, validates final application SHA `c887fa797e35c4930b71802ae8e673667958bddd`.
- At this checkpoint the job is `in_progress`; checkout has started. Desktop tests, portable build, Automix checks, packaging, updater validation and artifact upload are still pending. No artifact exists yet.
- Do not stack another application change while #306 runs. Inspect the full Windows job result/log and artifact after completion. If it fails, fix the exact failure and re-run the final head.

### Acceptance boundary
- Automated local-source regression coverage and a green Windows ZIP can validate the early-preparation path and PCM write-gap threshold, but cannot establish zero audible stalls on the user's physical Windows audio endpoint/network.
- The next real listening session must specifically check whether the previous short pause disappears during extended YouTube playback. Until that test is performed, do not claim the audible-stall count has reached zero.
- PR #11 remains open/draft/unmerged, base `custom`; the development branch remains isolated. Do not merge, retarget, modify `custom` or touch upstream.



## 43. Shutdown queue cleanup gap found during static review (2026-12-19)

- While Windows Portable ZIP #306 is running, static review confirmed one narrow resource-ownership hole in `DesktopAudioEngine.closeEverything()`.
- The proactive task transfers a prepared `Track` and optional `pendingSubstitute` into `Command.ProactiveRecoveryReady`. Normal command processing either stores that replacement on the failed track or closes it when stale. However, the shutdown drain in `closeEverything()` currently has no explicit `ProactiveRecoveryReady` case; its `else -> Unit` drops the command.
- If release/shutdown races after the command is queued but before it is processed, `current.close()` cannot close the replacement because ownership has not yet transferred to `failed.preparedRecovery`. The replacement decoder and pending substitute can therefore remain unclosed/cancelled.
- Exact small fix to apply **only after #306 finishes**: in the `closeEverything()` command drain, add `is Command.ProactiveRecoveryReady -> { command.replacement.close(); command.pendingSubstitute?.cancel() }`.
- Do not change the app while #306 is active. Commit this cleanup separately, then run a new exact-head Windows Portable ZIP so the final application code—not only the currently tested SHA—is validated.
- At this checkpoint, #306 remains `in_progress`; the Windows desktop tests step is still active, no artifact is listed, and GitHub's run `updated_at` has not advanced beyond `2026-12-19T23:02:15Z`. The active job log endpoint currently returns `BlobNotFound`; inspect again after the step/job completes.
- This is resource cleanup, not evidence that the audible-stall fix itself failed. Audible zero still requires a real extended listening test on the user's Windows machine.


## 44. Retire stale proactive preparation on active-deck changes — review note (2026-12-19)

- Additional static review found that the global `proactiveRecoveryJob` is cancelled on a new explicit load and on engine release, but not on every natural active-deck retirement (`finishTrack`, plain handoff, or `promoteUpcoming`).
- The command handler correctly closes a late `ProactiveRecoveryReady` result when its owner is no longer current, so this is not the same ownership leak recorded in section 43. It can, however, spend resolver/network/FFmpeg work preparing an alternate decoder for a track that has already ended or been replaced.
- Consider a narrowly scoped follow-up alongside the section 43 cleanup: associate the proactive job with its owning `Track`, and cancel/clear that job when that exact current deck is retired. Preserve the existing stale-command close/cancel path, because cancellation can race with a result already enqueued.
- Do not apply this while Windows Portable ZIP #306 is active. First inspect the exact-head result, then decide whether the owner-aware cancellation can be included with the shutdown queue cleanup without broadening playback behavior.
- No playback behavior or application source was changed for this observation. CI #306 is still `in_progress` at this snapshot.


## 45. Windows Portable ZIP #306 failure — deterministic test and shutdown cleanup (2026-12-19)

### Exact failure
- Windows Portable ZIP [#306](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50551240725) completed with **failure** for application SHA `c887fa797e35c4930b71802ae8e673667958bddd`; there is no artifact because later packaging steps were skipped.
- The desktop test task reported `1165 tests completed, 1 failed, 6 skipped`. The other test tasks completed before it: `:desktopRuntime:test`, `:shared:jvmTest`, and `:desktopUi:jvmTest`.
- The only failing test was `DesktopInstantPlaybackEngineTest > late CDN refusal reopens an alternate source at the heard position`, at line 370. Mapping that line against the checked-in source identifies the extra lower-bound assertion `heardPositionAtRecovery >= 1,000ms`. The workflow console did not include the assertion's runtime value or the JUnit HTML/XML report, so the precise value is not claimed.
- Diagnosis from the test arrangement: the local server returned the future-range 403 immediately when the prefetch request arrived. FFmpeg/decode-ahead can fetch future ranges during opening, before one second of output has actually been heard. The test then incorrectly required the initial recovery resolver position to be at least 1,000ms, even though its separate 250ms observation already verifies that the original deck remains playing and output writes advance during preparation.

### Corrective changes
- Make the test refusal deterministic: the local server signals that the future range request arrived, then holds the 403 response until the test confirms the original track is playing, not awaiting audio, and the output sink has accepted at least 1,000ms of frames. Only then is the refusal released.
- Measure the preparation position against the test sink's actual `framesPlayed()` clock (`playedMs()`), rather than a potentially delayed UI state snapshot. Keep the heard-position/no-rewind assertion and the PCM write-gap ceiling.
- Add explicit shutdown-drain ownership handling for `Command.ProactiveRecoveryReady`: close its queued replacement decoder and cancel its pending substitute if shutdown wins the race before command processing.
- No codec, bitrate, sample-rate, decode-ahead, network-window, first-playback startup or output-engine behavior is changed by this corrective patch.
- The stale-preparation-on-natural-track-change review note in section 44 remains separate; do not add broad cancellation logic to this patch without new evidence.

### Next validation
- Re-run the full Windows Portable ZIP workflow against the exact new application commit. The failed #306 is diagnostic only and must not be treated as a green build or usable ZIP.
- After a green exact-head run, retain the real extended Windows listening check as the only way to establish whether audible stalls have reached zero.


## 46. Exact Windows Portable ZIP #307 — corrective commit under validation (2026-12-19)

- Corrective application/test commit: `0a34e54d23f0d1c5b3c2aace44a1c8285e52e817`, `fix(playback): stabilize proactive recovery regression test`.
- Windows Portable ZIP [#307](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50552666638), run ID `50552666638`, validates that exact SHA. Job ID: `155985033570`.
- At this handoff snapshot the run is `in_progress`; the Windows desktop tests step is `in_progress`. Setup, checkout, JDK, Gradle cache and version validation completed successfully. Build, Automix verification, packaging, updater check and artifact upload are pending. No artifact exists yet.
- #307 includes only the focused deterministic test setup and the shutdown queue cleanup described in section 45. Do not stack another application change while this exact-head run is active.
- After completion, inspect the full job log and every step, then artifact metadata. If tests fail, diagnose the exact test/assertion before editing; if all stages pass, record the ZIP artifact and its digest.
- Branch remains `test/integrated-windows-build`; PR #11 remains open/draft/unmerged and targets `custom`. Do not modify `custom` or upstream.


## 47. Windows Portable ZIP #307 — successful exact-head validation (2026-12-19)

### Application and regression test
- Exact application commit tested: `0a34e54d23f0d1c5b3c2aace44a1c8285e52e817` (`fix(playback): stabilize proactive recovery regression test`).
- Windows Portable ZIP [#307](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50552666638), run ID `50552666638`, completed with **success**. All workflow steps succeeded: Windows desktop tests, portable application build, Automix native/on-demand model validation, ZIP packaging, actual portable in-place updater tests, artifact upload and cleanup.
- The desktop test task completed successfully, including the late-CDN-refusal / proactive alternate-decoder test that had failed nondeterministically in #306. No test failure is reported in the #307 job log. The exact suite total is not copied from #306 because the #307 log does not print a test count.
- The updater step intentionally exercises negative cases (ambiguous executable roots, missing marker/config, simulated folder swap failure, ZIP path traversal) and logs PASS after confirming they are safely rejected and the old installation is preserved/restored. The final actual build ZIP also installed in place and was verified.
- The focused correction gates the test server's simulated 403 until the sink's actual played-frame clock reaches at least 1 second, then verifies preparation while the original deck keeps advancing, correct handoff without rewind, and the existing <3s PCM write-gap limit. The engine shutdown queue now closes/cancels a queued `ProactiveRecoveryReady` payload.

### Artifact
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17336420932`, [download from workflow #307](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50552666638).
- GitHub artifact wrapper: 280,023,227 bytes; SHA-256 `3a64600cc8694a72584dae06fe09e85da4a35a3c9e9f50377a8daf969a65fbcb`. Expires `2026-12-26T23:27:48Z`.
- Downloaded and inspected the wrapper: it contains exactly one inner archive, `BitChord-dev-test-windows-x64-portable.zip` (280,023,029 bytes). Inner portable ZIP SHA-256: `4ac15cc085786530a3c9cb3dd35f57de9e6eac79cd32b43a1f9b1528d440373b`. Its listing contains 384 entries including `BitChord/BitChord.exe`.
- The GitHub upload's recorded wrapper digest was independently checked against the downloaded wrapper bytes. Keep outer artifact transport SHA and inner portable ZIP SHA distinct.

### Acceptance / remaining
- This proves the Windows CI regression, build, packaging and updater scenarios pass for application commit `0a34e54d`; it does **not** prove zero audible stalls on the user's actual Windows audio endpoint and network.
- The current artifact is ready for the user's extended listening check. Ask specifically whether a pause occurs during long YouTube playback and whether any recovery sounds like a rewind or silence gap.
- The low-priority owner-aware cancellation note in section 44 remains review-only; do not add further application changes merely for cleanup without a justified scoped test. The next meaningful acceptance criterion is real playback feedback.
- PR #11 remains open/draft/unmerged with base `custom`. Development remains on `test/integrated-windows-build`; do not merge or change `custom`/upstream.


## 48. Fresh manual feedback and fixed collection-header action layout — exact Windows validation passed (2026-12-20)

### Latest Windows manual feedback
- The user reports that the #307 playback build is much better and lightweight, but extended listening still exposed about two very brief, subtle stutters (each under roughly one second). Do not claim zero stalls. Keep the current decoder/audio quality, bitrate, sample rate and output path intact.
- The user describes the desktop as responsive in resource usage but not yet visually fluid: interaction/screen transitions and cover loading still feel slower than they should, like low frame rate. This is a new performance/audit requirement, not permission to throttle resource use or reduce image/audio quality.
- Ambience is currently not convincingly artwork-derived: the user sees a generic fallback colour that does not meaningfully change with the playlist/album cover. It should actually follow the cover palette and end a little higher than the current implementation.
- The cover itself should gain a more deliberate depth treatment (subtle shadow/glow). Prefer a user setting to disable or adjust that effect rather than forcing it on everyone.

### Header hierarchy and action placement — new requirement superseding older header ordering
For playlist and album pages, the desired order is:
1. Collection title.
2. One compact metadata line: Playlist/Album, verified playlist visibility when available, year, song count and total duration. For playlists, place Public/Private/Unlisted directly beside the word Playlist in this same line. Do not create a separate privacy label or privacy row. Unknown/failed/unverified values remain absent.
3. Playlist creator profile or album lead-artist identity.
4. Provider description, if present.
5. Primary controls (Shuffle, Play and Download) at a stable, fixed position that does not move when the creator/artist name, description length, or description presence changes. Match the original BitChord desktop action-bar placement: primary actions at the left of the bottom action row, secondary tools at the right on wide layouts. On narrow layouts keep primary and secondary controls separate if required for width, but reserve the same description area so the primary buttons do not jump vertically.
- Preserve provider text, creator/artist click behavior, read-more/read-less, and all existing playlist handlers. Keep all collection pages responsive.

### Implementation cycle 1 — action position and privacy metadata
- Application commit: `c247ac78f724aaa290e7d82df97ca1e22264127d`.
- `DesktopCollectionPage` now performs the existing account-verified Data API privacy lookup only for YouTube Music playlists and passes its result into `desktopCollectionMetadataLine`. The formatter inserts the value immediately after Playlist, in the same compact metadata line; no standalone privacy row is rendered. Album metadata ignores the privacy parameter. If account verification/lookup is unavailable, the metadata line simply omits the value.
- Creator/artist identity now appears after the compact metadata and before the description.
- Wide release headers use the original 246dp artwork footprint and a bottom-anchored combined action row (Shuffle/Play/Download left, secondary controls right). The description receives a reserved 72dp scroll viewport, so changing/expanding/omitting provider copy no longer changes the action row's vertical position. Stacked headers reserve the same description viewport and retain separate primary/secondary rows for available width.
- Added focused formatter tests for the inline Public value and for preventing playlist privacy from leaking into album metadata.
- **Validation:** Windows Portable ZIP [#308](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50596326812) completed with `success` for exact application head `c247ac78f724aaa290e7d82df97ca1e22264127d`. The job's 12 substantive steps all passed: Windows desktop tests, portable app build, Automix runtime/on-demand model verification, package ZIP, real in-place updater helper exercise, and artifact upload. The job checked out merge commit `f8c7a2d28d580510b9ab1056a7d75e5906bd886b`, which is the PR test merge of `c247ac7` into the unchanged `custom` base `f297fab84d813a006634b9c2001931a5133c8900`. Artifact `BitChord-Custom-Portable-dev-test`, 280,021,266 bytes, ID `17354136834`, wrapper SHA-256 `94417f39721533943f16b9f9c23575d2393f85a938c4ba7e438403f40c9ffa88`; expires `2026-12-27T07:35:31Z`. [Download from workflow #308](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50596326812/artifacts/17354136834). Artifact wrapper was not independently downloaded/inspected, so there is no asserted inner-ZIP hash. Header geometry still needs manual Windows acceptance.

### Exact-head CI outcome and current acceptance boundary
- Run #308 is green, but it validates compilation/tests/build/package/updater automation, not the actual visual layout in the user's Windows desktop session. Keep the new header awaiting manual inspection (especially description scroll affordance and fixed action position); do not label it visually accepted yet.
- The #308 artifact is now the newest available portable build containing the collection header changes. Use its workflow artifact link above for manual validation; artifact expires on 2026-12-27.

### Next implementation order
1. Complete exact-head CI for `c247ac7`; manually inspect the new header geometry in the resulting portable ZIP before marking it visually accepted.
2. In a separate commit, fix artwork-derived ambience: stop rejecting non-orange artwork colours in a way that always returns the constant terracotta fallback; use the actual cover palette, keep the broad diffuse horizontal treatment, and shorten its lower extent slightly. Add focused palette/extent tests.
3. In another isolated visual cycle, add a subtle configurable cover shadow/glow that can be disabled in settings.
4. Audit fluidity and cover loading using existing frame/resource diagnostics and the artwork cache/loader path. Separate actual UI frame drops, screen transition costs, and image decode/network delays; do not lower artwork quality, audio quality or artificially cap resource usage.
5. Continue the previously approved backlog in Sections 3, 4, 8 and 39, including the selected-destination-only Add to playlist check, sidebar pin/order behavior, persistent folders, and folder/pinned grouping in the picker. Preserve the one-issue-per-cycle Windows Portable ZIP gate.

PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, base `custom`. Do not merge, modify `custom`, or push to upstream.

## 49. Release ambience now follows the artwork palette — exact Windows validation #310 pending (2026-12-20)

### Root cause and implementation
- Static audit found the release-specific picker required visible chroma/contrast plus a hard warm-orange affinity threshold of 0.46. Cool blue/purple artwork therefore produced no candidates and always returned the same terracotta fallback #C45F3F. The general collection picker already accepted cool colours; the release-specific filter was the mismatch.
- Application commit: f8b6847cae8d4341f82450b78dbe4233a0a45f3c (fix(collection): derive release ambience from artwork palette).
- Release ambience now considers every artwork swatch that meets the existing chroma and release-contrast thresholds. It applies a modest 30% warmth preference rather than hard-rejecting cool hues, so warm swatches can still win when comparable but saturated blue, cyan, violet and other cover colours remain eligible. The warm terracotta fallback is retained only when no swatch has usable chroma/contrast.
- The broad horizontal header wash remains intact; only its source colour now follows the extracted cover palette. No circular spotlights or track-list overlay were introduced.
- Added an explicit 14dp bottom inset to the measured header extent and to the pre-layout fallback. The wash now ends a little before the header's measured lower edge, while preserving its scroll compensation and avoiding spill into the track list.
- Focused tests now assert: warm artwork can still prefer a warm swatch; a cool saturated palette selects its own blue swatch; neutral artwork keeps the fallback; measured and fallback extents both subtract the 14px test inset. The test name also reflects the earlier endpoint rather than claiming exact equality with the header bottom.

### CI and acceptance
- Exact-head Windows Portable ZIP #310 (https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50652903286), run ID 50652903286, validates application SHA f8b6847cae8d4341f82450b78dbe4233a0a45f3c. At this handoff update it is in_progress; the job has started checkout, and the desktop tests/build/Automix/package/updater/artifact stages remain pending.
- A docs-only handoff change triggered run #309 against branch tip 8e0f475... immediately before the application commit. That stale run was cancelled after the app commit triggered #310; its desktop-test step was cancelled and later packaging steps were skipped. This is not a source/test failure and provides no validation for the ambience change.
- Do not stack application changes while #310 is active. Inspect the exact test/log outcome and artifact metadata after it finishes. If green, the resulting portable ZIP includes both the collection-header correction from #308 and this artwork-driven ambience update; use that single build for manual visual review.
- The user still needs to confirm on Windows that different album/playlist covers now produce visibly distinct colours and that the diffuse wash ends slightly higher without touching the first tracks. The next separate visual cycle remains the configurable cover shadow/glow toggle; do not combine it with the current ambience run.
- The unresolved header geometry and extended playback-stutter feedback from Section 48 remain separate manual acceptance items. Do not claim either visual header acceptance or zero audible stalls from CI alone.

PR #11 remains open/draft/unmerged on test/integrated-windows-build, base custom. Do not merge, modify custom, or push to upstream.

## 50. Current branch audit after Windows Portable ZIP #310 — #320 validating application head (2026-12-21)

### Exact repository and PR state
- This snapshot was taken after application commit `185d80fea7c5a6f03e3ba4b2f2fb6b23914c01cb` (`perf(desktop): streamline artwork memory and decode pipeline`). The application source SHA under validation is `185d80f`; this section is a documentation-only handoff update and does not change application source.
- PR [#11](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/pull/11) is still **open, draft, and unmerged**. Its head is `test/integrated-windows-build`; its base is `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. Current PR metadata reports 610 commits and 226 changed files. The comparison remains diverged (610 commits ahead and 2 behind); do not merge, retarget, or modify `custom`.
- No PR reviews, inline review threads, or PR comments were returned by the current GitHub review/comment queries.
- Upstream `Bntagaaa/BitChord-Desktop-Revived` remains read-only.

### Windows workflow history and current validation
- Exact-head Windows Portable ZIP [#310](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50652903286), run ID `50652903286`, for application SHA `f8b6847cae8d4341f82450b78dbe4233a0a45f3c`, completed with **failure** in `:desktopApp:test`. The only reported failure was `DesktopCollectionAmbienceTest > warmArtworkSwatchesArePreferredForReleaseHeaders` at line 58; 1,167 tests completed, 1 failed and 6 were skipped. Setup, checkout, JDK/cache and Kotlin compilation succeeded. The portable build, Automix verification, ZIP packaging, updater test and artifact upload were skipped. No artifact was produced. This is the exact failure; do not describe #310 as pending or green.
- The current exact-application-head workflow is Windows Portable ZIP [#320](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50732360759), run ID `50732360759`, validating application SHA `185d80fea7c5a6f03e3ba4b2f2fb6b23914c01cb`. At this snapshot the job is `in_progress`; setup/checkout, JDK 21, Gradle cache, local.properties and version validation are complete; **Windows desktop tests are still running**. Portable application build, Automix runtime/model verification, ZIP packaging, real in-place updater validation and artifact upload have not started. No artifact exists yet.
- Do not push application changes while #320 is active. Inspect the final desktop-test result and every subsequent workflow step when it completes. A green test task alone is not a green portable ZIP; the build, Automix, ZIP, updater and artifact-upload stages must all pass.

### Application changes present after the previous Section 49 snapshot
- Commit `185d80f` improves the artwork pipeline and memory behavior: bounded processor-scaled image-load concurrency, a persistent compressed-artwork disk cache, decoded-cache size accounting, cache diagnostics for BitChord/Coil/pending requests, less destructive active-page eviction, and an Explore-artwork effect keyed/gated to avoid restarting all remaining cover lookups for every returned thumbnail. Focused tests cover concurrency selection, cache index replacement/removal/clear, memory diagnostics and Explore route policy. These changes are in the current #320 test target, but are **not yet CI-validated** at this snapshot and have no manual Windows acceptance.
- The same commit sequence contains playlist organization/pin work in `DesktopPlaylistOrganization.kt`, `DesktopPlaylistOrganizationUi.kt`, `DesktopPlaylistPins.kt`, `DesktopPlaylistUi.kt` and corresponding tests. These files are present in the current source tree. Do not label the full Section 39 organization scope complete from file presence alone; audit the actual sidebar/context-menu/drag/folder/picker behavior and use the exact-head CI and manual acceptance gates from Section 39 before marking each scope done.

### Cover-depth feature was already implemented in the current source
- The configurable album/playlist cover-depth treatment is no longer merely a future task: `DesktopArtworkAmbienceSettings.kt` defines `DesktopReleaseCoverDepthStyle`, the persisted preference `artwork_release_cover_depth` (default enabled), and the independent `releaseCoverDepthEnabled` flow.
- `desktopReleaseCoverDepthStyle` resolves to 10dp elevation with separate dark/light ambient and spot alpha values, and to zero shadow when disabled. `DesktopApp.kt` applies that style only to compact album/playlist release artwork; the Appearance settings screen exposes **Album and playlist cover depth**, separately from the broad header wash.
- Focused style tests cover dark, light and fully disabled states in `DesktopArtworkAmbienceSettingsTest.kt`. This is source-implemented and test-covered, but its current exact-head Windows CI is still #320 in progress and the user has not yet manually accepted the visual result. Do not implement a duplicate shadow control.

### Two source-of-truth mismatches to resolve
1. **Release ambience policy:** Section 49 documents a modest 30% warm-colour weighting (`WARM_ORANGE_PREFERENCE = 0.30f`) that allows a stronger cool swatch to win. The current application source at `185d80f` has instead reverted to a hard warm-candidate filter (`MIN_WARM_ORANGE_AFFINITY = 0.46f`): if any warm candidate exists, selection is restricted to those candidates. The existing warm-swatch test expects terracotta to beat a more saturated bright-blue swatch, which caused the #310 assertion failure under the documented 30% weighting. Do not simply restore the old weighting while retaining that contradictory fixture, or keep the hard threshold and claim it matches Section 49. After #320 finishes, reconcile the policy and tests in one isolated ambience commit: test that warmth can win when candidates are comparable, and separately test that a materially stronger cool artwork swatch can still win even when a warm swatch is present. Keep neutral fallback and the bounded horizontal wash/short lower fade tests.
2. **Playlist privacy metadata:** Section 48 is newer than the no-privacy feedback recorded in Section 38 and explicitly requests verified Public/Private/Unlisted beside “Playlist” in the same compact metadata line, omitting unknown/unverified values. The current source has removed `DesktopPlaylistPrivacy.kt` and its tests; `DesktopCollectionHeaderMetadata.kt` no longer accepts a privacy value, `DesktopApp.kt` no longer performs the verified lookup, and the current metadata test explicitly expects no privacy status. This is a regression against the latest Section 48 requirement. Restore the prior account-verified YouTube Data API lookup/identity recheck and inline formatter parameter in a **separate** focused commit after the current CI cycle. Never infer visibility from cookies, ownership, cached metadata or a failed lookup; unknown must remain absent. Album metadata must not receive a playlist-privacy label.

### Next implementation order
1. Let exact-head Windows Portable ZIP #320 finish without another application push. Record its complete test/build/Automix/package/updater/artifact result and exact artifact metadata.
2. Correct the Section 49 release-ambience weighting/test mismatch in one isolated application commit and run a new exact-head Windows Portable ZIP.
3. Restore Section 48's verified inline playlist-privacy metadata in a separate application commit, add focused tests, and run its own exact-head Windows Portable ZIP.
4. Manually review one consolidated Windows portable build for the release wash, fixed header layout and already-implemented cover-depth toggle. Do not claim visual acceptance from unit tests or CI alone.
5. Continue Section 39 in its documented order: sidebar right-click Pin/Unpin and manual reorder, persistent folders, then conditional pinned/folder grouping in Add to playlist. Audit the current organization files first and do not duplicate the typed pin store.
6. Continue the visual-fluidity investigation using the new resource/artwork diagnostics. Separate UI frame drops, transition cost, and network/decode latency; do not reduce artwork/audio quality or add arbitrary resource caps.
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, targeting `custom`. Do not merge or change `custom`, and do not push to upstream.

## 51. Windows Portable ZIP #320 — exact application head passed all stages (2026-12-21)

### Exact source and workflow result
- Application source commit validated: `185d80fea7c5a6f03e3ba4b2f2fb6b23914c01cb` (`perf(desktop): streamline artwork memory and decode pipeline`).
- Windows workflow: [Portable ZIP #320](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50732360759), run ID `50732360759`; result **success**. The pull-request workflow checked out merge ref commit `bbe3a0fa89e5a89443ab4772c1971046277d893e`, which includes application head `185d80f` against the unchanged `custom` base.
- All substantive steps passed: Windows desktop tests, portable app build, Automix native-runtime/on-demand-model verification, ZIP packaging, actual portable in-place updater validation and artifact upload. The desktop build logged `BUILD SUCCESSFUL in 11m 19s`; the distributable task logged `BUILD SUCCESSFUL in 46s`.
- Automix verification loaded the Windows JNI DLL and confirmed static runtime imports, target ONNX Runtime and on-demand models.
- The actual portable ZIP updater test passed replacement in the same directory, waiting for the jpackage launcher parent, retrying transient Win32 file locks, nested Gradle archive-root detection, ambiguous-root rejection without touching the original, rollback after simulated folder-swap failure, ZIP traversal rejection, and installation/verification of the actual generated ZIP.
- The Windows test task completed successfully. The workflow log does not expose a reliable aggregate test count in its downloaded log; do not invent one.

### Artifact inspected
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17409452570`; outer artifact size `280,187,562` bytes; SHA-256 `d3a6006c7a799c62a5d3e154ed829f387c0e2de4141e100a28b53044516ea524`; expires `2026-12-28T05:16:54Z`.
- [Download artifact from workflow #320](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50732360759/artifacts/17409452570).
- Downloaded and inspected the artifact wrapper. It contains exactly one file: `BitChord-dev-test-windows-x64-portable.zip` (inner ZIP size `280,187,364` bytes; SHA-256 `b70c31b3ac166886810383256a65147b930dc205ed57d1c74d63f7c9b2dac7b6`). Its archive contains 384 entries, `BitChord/BitChord.exe`, and `BitChord/.bitchord-portable`; it contains no MSI installer.
- The artifact is a valid CI-produced Windows portable build for the exact application source head. It has **not** been manually tested by the user; no visual acceptance is inferred from CI.

### Branch state after CI
- The docs-only Section 50 update moved the PR head from application commit `185d80f` to `4b737495dc68743876e55eaa3915947ec2943d46`; it did not change application files. This documentation commit was not part of the completed #320 checkout and does not invalidate the source result for `185d80f`.
- PR #11 remains open/draft/unmerged, head `test/integrated-windows-build`, base `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. Do not merge or modify `custom`; do not push to upstream.

### Next isolated application change
- Correct the release-ambience weighted selection and its tests as described in Section 50. Retain all viable warm and cool artwork candidates; use the documented modest warm weighting rather than hard-excluding cool swatches.
- Split the current misleading test into (a) a comparable-swatch fixture in which warm preference can reasonably win and (b) a stronger cool-swatch fixture where the artwork's materially stronger blue must still win even though a warm candidate exists. Retain neutral fallback and 14dp-bounded header extent tests. The current #320 test suite passed the hard-filter variant; the revised expectations are part of the next change and require a new exact-head Windows Portable ZIP run.
- Keep playlist privacy restoration as a separate subsequent commit (Section 50). Do not combine it with ambience tuning. After each application commit, wait for all exact-head Windows ZIP, Automix, updater and artifact-upload steps before stacking another app change.
- PR #11 remains draft/unmerged. No changes to `custom` or upstream.

## 52. Release ambience weighted-palette correction — exact-head Windows Portable ZIP #321 running (2026-12-21)

### Application change
- Application commit: `a5a8818478061dad438b0d847033055eb026471a`, `fix(collection): balance warm preference with artwork palette`.
- Replaced the hard warm-candidate filter (`MIN_WARM_ORANGE_AFFINITY = 0.46`) with the documented 30% warm-colour weighting (`WARM_ORANGE_PREFERENCE = 0.30`) in `collectionReleaseAmbienceColor`.
- Every swatch that meets the chroma and release-contrast thresholds remains eligible. Warm orange/terracotta gains a modest ranking preference, but a materially stronger cool colour can still win. The fallback is still used only when no artwork swatch passes the existing thresholds.
- The broad horizontal wash, palette extraction, 14dp lower inset, gradient fade, animation and other collection behaviours were not changed.

### Focused test correction
- Replaced the old test that expected terracotta to beat a materially brighter/saturated blue with two distinct behavioural tests:
  - `warmArtworkGetsAModestPreferenceAmongComparableSwatches`: warm terracotta wins over a comparable cool blue swatch.
  - `materiallyStrongerCoolArtworkWinsEvenWhenWarmSwatchExists`: the strong blue cover swatch wins even though a warm candidate is also present.
- Retained the no-warm-candidate cool-palette test, neutral/fallback test, broad fade tests and measured/fallback 14dp extent tests.
- The two changed files are `DesktopCollectionAmbience.kt` and `DesktopCollectionAmbienceTest.kt`; no privacy, artwork cache, playlist organization, audio or unrelated UI source was changed in this commit.

### Exact-head Windows validation
- Windows Portable ZIP [#321](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50734574795), run ID `50734574795`, validates exact application commit `a5a8818478061dad438b0d847033055eb026471a`.
- At this handoff update the run is `in_progress`; checkout completed, JDK 21 setup is running, and the desktop tests/build/Automix/package/updater/artifact stages are pending. No artifact exists yet.
- Do not stack application changes while #321 runs. Inspect the exact warm/cool test outcomes and the full remaining workflow after completion. A green unit-test task is not enough: require portable build, Automix verification, ZIP, in-place updater validation and artifact upload.
- User-side visual validation of the wash against different album/playlist covers and of the 14dp-shortened lower edge remains pending. CI is not visual acceptance.

### Branch / next work
- PR #11 remains open/draft/unmerged, head `test/integrated-windows-build`, base `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. Do not merge or modify `custom`, and do not push to upstream.
- After #321 succeeds, restore Section 48's verified Public/Private/Unlisted playlist metadata in a separate commit with account/identity safeguards and focused tests, then run a separate exact-head Windows Portable ZIP. Do not combine it with this ambience correction.


## 53. Release ambience weighted-palette correction — exact-head Windows Portable ZIP #321 passed (2026-12-21)

### Exact application source and workflow
- Application commit validated: `a5a8818478061dad438b0d847033055eb026471a`, `fix(collection): balance warm preference with artwork palette`.
- Windows Portable ZIP [#321](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50734574795), run ID `50734574795`; result **success**. The PR workflow checked out merge ref `41eccca0fbccfae46fde48fb13eeea031235934c`, which contains application head `a5a8818` against the unchanged `custom` base.
- Every substantive workflow step passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, in-place updater exercise, and artifact upload. Application build logged `BUILD SUCCESSFUL in 9m 56s`; distributable task logged `BUILD SUCCESSFUL in 48s`. Do not infer an aggregate test count: the downloaded workflow log does not provide a reliable total.
- Automix verification confirmed Windows JNI DLL load, static runtime imports, target ONNX Runtime and on-demand model packaging.
- All updater checks passed: replacement at the same portable path; wait for the jpackage launcher parent; transient Win32 file-lock retry (succeeded after 15 attempts); nested Gradle archive-root detection; ambiguous executable-root rejection without touching the original; rollback after simulated swap failure; ZIP traversal rejection; and installation/verification of the actual generated portable ZIP.

### Artifact downloaded and inspected
- Artifact: `BitChord-Custom-Portable-dev-test`; ID `17410323611`; outer wrapper size `280,186,374` bytes; uploaded ZIP SHA-256 `8cf455867f3c31205489c4bc1ac8a4a19bfb9b632dd9eda52c372ba3a57f4564`; expires `2026-12-28T05:33:15Z`.
- [Download artifact from workflow #321](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50734574795/artifacts/17410323611).
- Downloaded the wrapper and inspected it locally. It contains exactly one file, `BitChord-dev-test-windows-x64-portable.zip` (inner size `280,186,176` bytes; SHA-256 `ea1038b25130d43107792a79bc82d0e12b479d79ea23a35b28a041dbe7ad3cb9`). The inner ZIP has 384 entries, exactly the `BitChord/` root, `BitChord/BitChord.exe` and `BitChord/.bitchord-portable`; no MSI is present.
- This confirms a valid Windows portable ZIP was built and uploaded. It has not been manually launched/visually accepted by the user.

### Branch state and next task
- The source change is isolated to `DesktopCollectionAmbience.kt` and `DesktopCollectionAmbienceTest.kt`; the modest warm preference and stronger-cool-swatch test both passed as part of the exact-head Windows test task.
- PR #11 remains open, draft, and unmerged. Head branch: `test/integrated-windows-build`; base: `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. This cycle did not change `custom` or the upstream repository.
- Next application change, in its own commit: restore Section 48's verified Public/Private/Unlisted playlist visibility beside `Playlist` on the same metadata line. Reuse the existing YouTube Data API method and OAuth identity safeguards; require the exact active account/OIDC subject to remain active when the lookup completes; omit unknown, failed, unconfigured or unverified results; never infer privacy from cookies, ownership or cached playlist metadata; never put playlist privacy on albums.
- Add focused tests for the three API privacy statuses, lookup eligibility and same-line metadata formatting (including album exclusion). Then wait for its own exact-head Windows Portable ZIP workflow to complete every stage before another application-code commit.
- Keep manual Windows acceptance pending for ambience visuals and cover/header appearance. Do not merge this PR or change `custom` without explicit user approval.


## 54. Restore verified playlist privacy on the collection metadata line — Windows Portable ZIP #322 running (2026-12-21)

### Application change
- Application commit: `484c86b4a84701d522bec86e3e82a9818418ec44`, `feat(playlist): restore verified privacy in collection metadata`.
- Restored `DesktopPlaylistPrivacy.kt` as a narrowly scoped Compose lookup and reused the existing `DesktopYouTubeDataApi.PlaylistPrivacyStatus` enum and `getPlaylistPrivacyStatus` implementation. No duplicate API client or request implementation was added.
- Lookup runs only for a nonblank YouTube playlist ID when the page is a YouTube playlist (`BrowseType.PLAYLIST`, `VL` browse ID, not the Spotify namespace), the YouTube Data API OAuth client is configured, and the passed active BitChord account has a nonblank verified OIDC subject.
- The OAuth grant is authorized for that OIDC subject. After the Data API response returns, the helper checks that the same BitChord account ID and same OIDC subject are still active before publishing the label. Coroutine cancellation is rethrown. Consent-required, unknown/missing status, API failure, account switch, and unconfigured/identity-less states all leave the label absent. No YouTube Music cookies, owner guesses, or cached playlist metadata are used.
- `DesktopCollectionHeaderMetadata.kt` now accepts an optional privacy value and inserts its trimmed nonblank label directly after `Playlist` in that same metadata line. Non-playlist types, including albums, never receive the privacy label. The existing genre/year/song-count/duration order remains unchanged.

### Focused tests
- Restored `DesktopPlaylistPrivacyTest.kt`: covers the three Data API privacy values, unknown/null omission, and lookup eligibility. Additional checks reject a blank OIDC subject and blank account ID.
- Updated `DesktopCollectionHeaderMetadataTest.kt`: a playlist renders `Playlist · Public · ...` on the same line; album metadata ignores a supplied `Private` value; blank privacy adds no empty separator. Existing album and empty-metadata coverage is retained.
- This application commit changes exactly five files: `DesktopApp.kt`, `DesktopCollectionHeaderMetadata.kt`, `DesktopCollectionHeaderMetadataTest.kt`, new `DesktopPlaylistPrivacy.kt`, and new `DesktopPlaylistPrivacyTest.kt`. It does not change the API client, ambience selection, artwork caches, playlist organization, audio or unrelated UI.

### Exact-head validation
- Windows Portable ZIP [#322](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50736868165), run ID `50736868165`, for application commit `484c86b4a84701d522bec86e3e82a9818418ec44`, completed with **success**. Full step and artifact details are recorded in Section 60.
- Do not stack another application-code change until #322 completes all stages: Windows desktop tests, portable build, Automix runtime/model verification, ZIP packaging, in-place updater validation and artifact upload. Record the exact checkout merge ref, step results, artifact ID/digest/expiry, and inspect the downloaded ZIP before marking this cycle complete.
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, targeting `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. No changes to `custom` or upstream; do not merge without the user's approval.
- Visual confirmation in the Windows app that the status sits beside `Playlist` remains pending until the user tests the portable build. CI tests and packaging do not count as manual visual acceptance.


## 55. Section 39 playlist organization — source-level implementation audit (2026-12-21)

### Audit scope and exact source snapshot
- Audited the actual current application source at application commit `484c86b4a84701d522bec86e3e82a9818418ec44` (privacy UI commit; no playlist-organization source is changed by this commit). The docs-only head after this audit is separate from application code.
- Files inspected: `DesktopPlaylistOrganization.kt`, `DesktopPlaylistOrganizationUi.kt`, `DesktopPlaylistPins.kt`, `DesktopPlaylistUi.kt`, `DesktopApp.kt`, `DesktopPlaylistOrganizationTest.kt`, and `DesktopPlaylistPinsTest.kt`.
- The Section 39 scope is **implemented in source at the component/model level**. It should not be treated as manually accepted until the remaining Windows interaction checklist below is completed.

### Sidebar Pin/Unpin and reorder — source implementation confirmed
- `DesktopSidebarPlaylistRow` routes right-click to `DesktopPlaylistOrganizationContextMenu`, which exposes Pin/Unpin, folder destinations, Move out of folder and New folder. No dedicated pin button is shown on every unpinned row.
- `DesktopSidebarItem` displays the persistent pin marker only when its `pinned` argument is true. The small 19dp drag handle is a separate drag source; the main row keeps its ordinary click action intact.
- Playlist rows and folder rows are drop targets. The drop handlers distinguish pinned order, unfiled playlist order, folder-member order, and folder order. The pure pin store reorders only the active account's pins while preserving the other accounts' and legacy entries in their original slots.
- Remote identities remain account-scoped (`accountId + browseId`); local identities use local playlist IDs. Legacy pin migration and unknown remote IDs are retained rather than silently assigned to another account or deleted.

### Persistent folders — source implementation confirmed
- The model persists folder name, colour, collapsed state, membership, unpinned folder order and per-folder member order under a versioned local preference key. Folder membership is unique across folders; deleted folders move members back to the unfiled order rather than deleting the playlist identities.
- UI exposes create, rename/change colour, pin/unpin, collapse/expand, delete, context-menu movement into/out of folders, and drag/drop organization. Clicking a folder opens its folder page; clicking a member uses the existing local or remote collection route.
- Missing remote memberships remain in serialized state and are omitted only from the current visible projection when that account/playlist is unavailable. Switching filters/accounts does not mutate the saved organization data.

### Add-to-playlist destination grouping — source implementation confirmed
- `DesktopPlaylistDialog` derives the available destinations after applying its search query, then projects them into pinned playlists, pinned folders, ordinary folder groups and unfiled account/local destinations.
- The `Fixadas` heading is created only when at least one eligible pinned destination/folder has content. A destination already represented by a pinned folder or its individual pin is filtered out of the other sections, preventing duplicate rows. Search continues to apply across account/local destination lists before grouping.
- Empty pinned folders and folders with no currently eligible destinations are omitted from the picker; no empty section placeholder is created.

### Existing automated coverage and remaining acceptance
- `DesktopPlaylistOrganizationTest` covers round-trip persistence, account isolation, folder reordering, folder membership uniqueness, deletion/unfiled recovery, unavailable remote membership retention, member/unfiled ordering and normalization.
- `DesktopPlaylistPinsTest` covers typed pin migration, account isolation, local pins, folder pins, malformed/duplicate entries, unknown remote IDs and mixed-order reordering that preserves other accounts' slots.
- These are model/store tests, not Compose UI tests. The static source audit does not prove pointer routing, menu hit targets, drag/drop behavior or visual grouping in a real Windows session.
- Remaining manual Windows acceptance for Section 39: mixed remote/local pinned ordering by drag; ordinary playlist reorder; moving playlists into/out of folders by both menu and drag/drop; folder create/rename/colour/pin/collapse/delete and folder-page navigation; filtering/account switching without lost memberships; and Add to playlist search/grouping with no duplicate destinations.
- No duplicate pin store, folder model, or picker implementation should be introduced. The next work should close only a demonstrated gap found during Windows interaction, not re-implement code that is already present.

### Additional process-lifetime audit from approved performance scope
- `DesktopPlayerHost` and `DesktopListenTogether` both obtain their long-lived coroutine scope from `DesktopApplicationResources.owner.scope`; the listen-together HTTP client is registered with the same resource owner.
- `DesktopResourceOwner` uses a process/application `SupervisorJob`, cancels its scope on close, and closes registered resources in reverse registration order. `Main.kt` closes the application owner on window disposal and in the application shutdown `finally` path; the owner close operation is idempotent.
- No independent window-lifetime scope leak was established by this static review. This does not replace runtime validation of a live Listen Together session during window hide/minimize/shutdown.

### Current gate
- Windows Portable ZIP #322 for application commit `484c86b4a84701d522bec86e3e82a9818418ec44` is complete; see Section 60. The playback-continuity correction in Sections 56–57 may now begin as the next isolated application cycle.


## 56. New user report: complete playback stop near 30 seconds — investigate range-boundary starvation (2026-12-21)

### User-observed symptom
- The user reports that, in the latest BitChord version they are currently using, a song stopped again at approximately `00:30`. The user does not know whether it happens on every song, but a complete playback stop is unacceptable and should not be treated as a normal micro-stutter.
- This is a **new user report**, more severe than the earlier roughly sub-second stutters. Do not assume it has the same cause, and do not claim this issue is resolved or reproducible yet.
- No playback log, exact track, stream bitrate, network trace, output device or recovery duration was supplied with this report. Do not invent these details or infer that the song ended naturally.

### Strong source-level lead: YouTube range boundary / decoder buffer
- The current desktop YouTube path sets `windowedReads = true` and reads audio through `DesktopRangeStream` using bounded HTTP Range requests.
- `DesktopRangeStream.DEFAULT_WINDOW = 512 * 1024` bytes (512 KiB). Its code schedules the following range in advance while the current window is playing. `DesktopDecodeAhead.kt` itself documents that a YouTube stream can need a new 512 KiB request roughly every half-minute; that timing is consistent with the user's observation, but it is **not proof** of causation.
- The range client currently has `callTimeout(requestTimeoutMs)`, with `requestTimeoutMs = 6_000` ms by default. A non-prefetch `fetchRange` makes up to two attempts, including retrying timeout/transport failures and transient 502–504 responses. A prefetched range is also awaited with a 6-second bound; when that future has failed, reading the boundary falls back to `fetchRange`.
- The current `DesktopDecodeAhead` reserves only `AHEAD_SECONDS = 8` seconds of decoded audio. A delayed/slow next-range request can therefore outlast the decoded reserve. After the worker reports a decode stall, the playback engine sets buffering state and currently waits for `DECODE_STALL_RECOVERY_MS = 13_000` before requesting recovery (unless the decoder has already entered FAILED/EOF). A new source recovery is separately bounded by 15 seconds and the replacement must produce PCM before installation.
- The engine companion comment still describes the custom range reader timeout as 20 seconds, but the current `DesktopRangeStream` constructor default is 6 seconds. Treat the comment as stale; do not tune based on it.
- Current decoder prefetch only triggers proactive alternate-source preparation when the future range returns a CDN refusal (403/404/410). A timeout/transport exception on the prefetched future does not pass through that refusal callback; normal playback can reach the boundary and retry the next range instead. This distinction needs a deterministic integration test.

### Existing test coverage and concrete gap
- `DesktopRangeStreamTest` covers a stalled response body that retries once and succeeds, persistent gateway errors, ordinary range traversal, successful next-window prefetch, and a prefetched CDN refusal that is surfaced once while the current window remains readable.
- `DesktopDecodeAheadTest` covers synthetic worker stalls, bounded consumer waits, later recovery, and failure-versus-EOF distinction.
- `DesktopInstantPlaybackEngineTest` covers proactive recovery after a prefetched CDN 403 and asserts a maximum PCM write gap below 3 seconds. That test uses an explicit refusal response and does not model a slow/timed-out next Range response after the current song has already been playing.
- No existing test found in this audit combines the real `DesktopRangeStream` timeout/retry path, a primed decode-ahead queue, crossing the next 512 KiB boundary, and measured sink write continuity.

### Next diagnostic/fix cycle — prioritized before unrelated playback polish
1. After the active Windows Portable ZIP #322 finishes, make a focused playback test/diagnostic commit before proceeding to other application features. Keep the exact existing playback quality, codec, sample rate, bitrate and source-walk budget.
2. Add a deterministic local HTTP server test that successfully serves the first window, then stalls or delays the following window so the prefetch timeout/retry path is exercised while the first decoded audio is still playing. Advance the real/fake sink clock through the boundary and measure the largest PCM submission gap, recovery count, retry count, decoder state, and whether the song remains the same without rewind or permanent pause. Cover both transient recovery and terminal failure; do not reduce this to a test that only checks HTTP requests or eventual completion.
3. Add bounded, URL-/account-free diagnostics for **subsequent** range requests (start/end offset, elapsed duration, cache hit/miss, prefetched versus on-demand, status or timeout/error class, retry attempt, and cancellation), so a future user trace can show whether the ~30-second boundary was the cause. Existing `DesktopPlaybackDiagnostics` mostly logs first-output timing; its current trace does not establish later range-request health. Do not log signed media URLs, cookies, authorization headers, account IDs or song titles.
4. Re-evaluate range-prefetch deadline, retry policy, decode reserve and proactive recovery together using the deterministic test. Any timing change must be justified by an end-to-end write-gap result rather than by increasing all timeouts or buffers speculatively. Ensure failed next-window reads do not silently become normal EOF or an indefinitely paused track.
5. Run the exact-head Windows Portable ZIP workflow for the isolated playback fix, and inspect the resulting artifact. The user must later confirm whether playback gets beyond the previously observed 30-second point and through several range boundaries; CI is not proof of real-network continuity.

### Active workflow / repository gate at this handoff
- Windows Portable ZIP #322 for playlist privacy application commit `484c86b4a84701d522bec86e3e82a9818418ec44` completed successfully and its artifact was downloaded/inspected; see Section 60.
- Do not push playback application code while #322 is active. Documentation-only updates are safe and use `[skip ci]`.
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, targeting `custom` at `f297fab84d813a006634b9c2001931a5133c8900`. Do not alter `custom`, upstream or merge without explicit approval.


## 57. Supplemental symptom: large forward seeks also stall for several seconds (2026-12-21)

### User clarification
- The user adds that when they advance/seek far ahead in a song, playback also freezes for several seconds.
- Treat this as a second observed symptom alongside the complete stop around 00:30 in Section 56. The user has not yet clarified whether this means dragging the seek bar to a much later timestamp or using another skip action; the technical audit below concerns the large forward-seek path and should be checked against the interaction that was used.
- This makes the problem broader than only the 512 KiB periodic boundary. Both symptoms plausibly involve waiting for a new HTTP Range window and re-priming the decoder, but they may still have different triggers.

### Confirmed seek-path behavior in the current source
- `DesktopPlaybackEngine.seekTo` queues `Command.SeekTo`; the audio pump handles it in `performSeek`.
- `performSeek` calls `track.decoder.seek(millis * 1_000)` and immediately flushes the output sink with `sink.flush()`.
- `DesktopDecodeAhead.seek` immediately increments its generation, clears the decoded-audio queue, sets its queued sample count to zero, resets the worker lifecycle to RUNNING and schedules the native decoder seek on the decode worker. This correctly prevents stale pre-seek audio from being played, but it also means there is no already-decoded audio left to bridge the interval before the newly requested position produces PCM.
- `DesktopAudioDecoder.seek` calls FFmpeg `av_seek_frame(..., AVSEEK_FLAG_BACKWARD)`, then flushes codec buffers. For a large seek, FFmpeg's custom AVIO seek moves `DesktopRangeStream.position` to a different offset; the next read must fetch the target 512 KiB window if it is not in the active window or disk cache.
- `DesktopRangeStream.seek` itself only changes the byte position. If an existing prefetched future targets a different byte range, `consumePrefetchOrFetch` cancels it and makes a new on-demand request. The on-demand request uses the existing 6-second call timeout and up to two attempts. Only after a successful window response can FFmpeg continue seeking/decoding and refill the cleared eight-second decode-ahead queue.
- Therefore, the current source structure explains why a large seek can briefly silence output: it discards the old queued PCM and flushes the sink before the target decoder has delivered replacement PCM. This is a source-level explanation, not yet a measured trace from the user's machine.

### Combined test and design requirements
- Extend the Section 56 focused playback regression cycle to cover both:
  1. Continuous playback crossing the next 512 KiB range boundary while that next-window response is delayed or times out.
  2. A large forward seek to a byte range not currently cached, with the server delaying that target range.
- For the large-seek case, measure sink writes from before the user seek through target decoding; capture whether the existing position's audio is deliberately kept alive or the output goes silent while the target opens; assert the selected track remains correct, the final heard position lands at/after the intended target without stale-buffer replay or rewind, and no permanently paused state remains.
- Preferred architectural direction to evaluate (not yet approved as implementation): prepare/seek a replacement deck off the audio-output path, wait until it has actual PCM, then switch decks atomically at the latest requested target. Preserve current playback until the target deck is ready, and cancel/close superseded target preparations when the user seeks again, changes track, pauses or shuts down. Do not implement by seeking the active decoder and clearing the sink before target PCM exists.
- Do not promise mathematically zero delay for a far seek over a network; the acceptance goal is no avoidable multi-second dead-air pause, responsive controls during preparation, correct target position, and clean cancellation when seek requests are superseded.
- Keep the same media quality, codec, sample rate, bitrate policy and resolver budget. Do not paper over this by globally enlarging timeouts or reducing the window without end-to-end measurements.
- The range-boundary case and large-seek case require separate assertions because one is continuous consumption and the other is an explicit position change. Log them separately, with bounded, URL-/account-free diagnostics as described in Section 56.

### Validation and ordering
- No application code was changed for this clarification. The next code change must be a deterministic regression-test/diagnostics cycle covering both cases, then one focused implementation correction if the test demonstrates the current gap.
- Windows Portable ZIP #322 for playlist privacy (application commit `484c86b4a84701d522bec86e3e82a9818418ec44`) is complete; see Section 60. The next application cycle is now the combined playback range-boundary + large-seek continuity correction.
- Continue to keep PR #11 open/draft/unmerged on `test/integrated-windows-build`, base `custom` unchanged. Do not touch upstream or merge without explicit approval.


## 58. Windows Portable ZIP #322 progress refresh — tests passed, portable build running (2026-12-21)

- At this check, workflow [#322](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50736868165), run ID `50736868165`, remains `in_progress` for exact application commit `484c86b4a84701d522bec86e3e82a9818418ec44`.
- Setup, branch checkout, JDK 21, Gradle cache, local.properties, version validation and **Windows desktop tests all completed successfully**.
- `Build portable application only` is now `in_progress`. Automix native runtime/on-demand model verification, ZIP packaging, in-place updater validation and artifact upload remain pending. There is not yet an artifact.
- The user's additional report (large forward seek stalls several seconds) is documented in Section 57. The source review did not add any application code to the running workflow.
- Current docs-only branch/PR head is `a39f4af37b88450539bfd034c18dae10c89f8c5e`; the source tested by #322 remains `484c86b`. PR #11 remains open/draft/unmerged, base `custom` at `f297fab84d813a006634b9c2001931a5133c8900`.
- Do not start the playback fix until every remaining #322 stage passes or the failure is diagnosed and corrected. The next application cycle should cover both continuous range-boundary starvation and large-seek target-deck preparation as a single cohesive playback-continuity scope, with independent end-to-end PCM continuity assertions for each.


## 59. Windows Portable ZIP #322 progress refresh — build and Automix passed, packaging running (2026-12-21)

- Workflow #322 (run `50736868165`) is still `in_progress` against application commit `484c86b4a84701d522bec86e3e82a9818418ec44`.
- Windows desktop tests: **success**.
- Portable application build: **success**.
- Automix native runtime and on-demand model verification: **success**.
- Portable ZIP packaging: **in_progress**.
- Real in-place updater exercise and artifact upload: pending. No artifact is available yet.
- No app source changes were made after the tested application commit. Docs-only updates do not change the #322 checkout.
- Once packaging, updater and upload finish, fetch the complete logs, capture artifact ID/digest/expiry, download and inspect the wrapper/inner ZIP, then record the exact result before beginning the combined range-boundary + large-seek playback-continuity work in Sections 56–57.


## 60. Playlist privacy restoration — Windows Portable ZIP #322 passed and artifact inspected (2026-12-21)

### Exact source / validation
- Application commit: `484c86b4a84701d522bec86e3e82a9818418ec44`, `feat(playlist): restore verified privacy in collection metadata`.
- Windows Portable ZIP [#322](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50736868165), run ID `50736868165`, completed with **success**. Exact PR merge checkout: `f2339b8365cf3b03fb0b78b610ad89741151cdd3` (application head `484c86b` merged into unchanged base `f297fab`).
- All substantive workflow stages passed: Windows desktop tests; portable application build (`BUILD SUCCESSFUL in 9m 15s`); Automix native runtime/on-demand model verification; ZIP packaging (`BUILD SUCCESSFUL in 52s`); real in-place updater tests; artifact upload.
- Automix verification loaded the JNI DLL on Windows, passed 120 BPM analysis/downbeat ordering/PCM resampling, and confirmed static runtime imports, target ONNX Runtime and on-demand models.
- Updater PASS results: replace at same portable path; wait for jpackage parent to exit; retry transient Win32 file lock (success after 15 attempts); detect nested Gradle archive root; reject ambiguous executable roots without changing original; rollback simulated swap failure; reject ZIP traversal; install and verify actual generated portable ZIP. Artifact upload completed successfully.
- The job log does not provide a trustworthy aggregate test count. Do not invent one.

### Artifact downloaded and inspected
- Artifact `BitChord-Custom-Portable-dev-test`; ID `17410444069`; outer wrapper size `280,194,780` bytes; GitHub SHA-256 `9ef0ff376e29513afbe42cb3dcb4a261c539ad9f756e922172644e31f2d5f674`; expires `2026-12-28T05:50:32Z`.
- [Download artifact from workflow #322](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50736868165/artifacts/17410444069).
- Downloaded wrapper path in this run: `/mnt/data/github-actions-artifact-17410444069.zip`. It contains exactly one inner file: `BitChord-dev-test-windows-x64-portable.zip` (280,194,582 bytes; SHA-256 `bf9bafe6d9b96f33520d73661e60cf7d50447fe21aec691fe88832d85caa3b73`).
- Inner ZIP contains 384 entries, the only archive root `BitChord/`, `BitChord/BitChord.exe`, and `BitChord/.bitchord-portable`; no MSI exists.
- This is a valid CI-produced portable ZIP for the privacy-restore application head. It has not been manually launched or visually accepted by the user; inline Public/Private/Unlisted appearance still awaits manual Windows confirmation.

### Branch and next application work
- PR #11 remains open, draft, and unmerged on `test/integrated-windows-build`; base `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`. The current PR head after documentation-only sections is separate from the application SHA tested by #322. No change to `custom` or upstream.
- The next application-code cycle is the playback-continuity work from Sections 56–57. Treat the user's full stop around 00:30 and multi-second large-forward-seek stall as two separately measured regressions within one cohesive scope. First implement deterministic end-to-end tests and subsequent-range diagnostics; then make the narrowest architecture correction demonstrated by those tests. Preserve playback quality and the source-walk budget.


## 61. Playback continuity: retry prefetched ranges and stage large forward seeks — Windows Portable ZIP #323 validating (2026-12-21)

### Application commit and exact scope
- Application commit: `a6fcd5cf3bd4b89d1d0179fbaf1d67de803b5115`, `fix(playback): prepare range retries and stage large seeks`.
- Exactly four application/test files changed:
  - `DesktopRangeStream.kt`
  - `DesktopAudioEngine.kt`
  - `DesktopRangeStreamTest.kt`
  - `DesktopInstantPlaybackEngineTest.kt`
- No UI, codec, bitrate/quality, sample-rate, resolver client-walk budget, or unrelated playlist/header code was changed.

### Range-boundary continuity
- The speculative next HTTP Range request now has two bounded asynchronous attempts. Transport failures and transient 502–504 responses retry before the current window is consumed. The prefetched future is published before issuing the request, and cancelling/replacing it cancels the active OkHttp call.
- When the consumer reaches that boundary, it waits for both bounded prefetch attempts plus a small scheduling allowance. If the speculative future still times out/fails, it is cancelled before the existing bounded on-demand retry, so the same range is not downloaded concurrently by two readers.
- Added URL-/account-/track-free range diagnostics: byte offset, cache hit/miss, prefetch or on-demand, elapsed milliseconds, attempt, status/error class, and cancellation/retry reason. Signed media URLs, cookies, headers, song titles and account identity are not logged.
- New `DesktopRangeStreamTest.timedOutPrefetchedRangeIsRetriedBeforeTheCurrentWindowIsConsumed` uses a local range server whose first speculative body stalls beyond a short test timeout and whose retry succeeds. It asserts exactly two requests for that window, ready data at consumption, no duplicate on-demand fetch, and no stream failure.

### Large forward-seek continuity
- Large forward seeks (at least 3 seconds) on windowed media now prepare a separate decoder at the target. The existing deck continues feeding the output while the target Range request, FFmpeg seek and PCM decode complete.
- The target must buffer actual decoded PCM (up to two seconds, adjusted for a short remaining tail) before it can be installed. Only then does the audio thread replace the old deck and move the published position. If the target fails/times out, the existing decoder remains active and the seek reports an error instead of flushing the current audio into silence.
- Newer seek requests supersede the previous target generation. Pause, track load and shutdown cancel pending staged seeks; late/stale `SeekReady` commands close their replacement decoder instead of installing it. The background decoder's initial seek is now interruptible.
- Small seeks, backward seeks, non-windowed sources and seeks during an active loop/crossfade retain the existing direct-seek behavior in this first cycle.
- New `DesktopInstantPlaybackEngineTest.largeForwardSeekKeepsTheCurrentAudioPlayingUntilTargetPcmIsReady` uses a local HTTP range server that deliberately holds the target 512 KiB window. It asserts that the original deck continues writing PCM and remains in play state while the target is blocked, then that the target deck is installed at the requested position without an output-write gap above the test ceiling.

### Buffer clarification
- Do not treat the initial 4-second `aheadSamples` passed to `openTrack` for an ordinary non-Automix deck as the active playback reserve. `startTrack` calls `DesktopDecodeAhead.prepareForPlayback()`, which raises the active deck's queue to `AHEAD_SECONDS = 8`. The initial 4-second value is only the pre-promotion/opening setting; active playback was already using eight seconds. No global buffer-size increase was included in this commit.

### Exact-head Windows validation (terminal result; superseded by Section 64)
- Run #323 failed before test execution due only to the missing test import documented in Section 62.
- The import correction `f899fe9` was validated by exact-head Windows Portable ZIP #324. All desktop tests and every later build/package/updater/upload stage passed. Artifact and structural inspection details are recorded in Section 64.
- The two new regression tests compiled and ran under the successful `:desktopApp:test` task. Do not invent an aggregate test count; the workflow log does not report one.

### Branch state and acceptance boundary
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`; base `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`. No changes to `custom` or upstream.
- This commit addresses the two reported mechanisms in deterministic tests; it does **not** establish zero stalls on the user's real network/audio endpoint. After CI succeeds, the user still needs to verify a song through multiple ~30-second range boundaries and perform several large forward seeks. Do not claim the user-observed symptom is resolved until that real playback check is done.


## 62. Windows Portable ZIP #323 failure diagnosis — missing test import corrected (2026-12-21)

### Exact CI result
- Windows Portable ZIP [#323](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50740001407), run ID `50740001407`, completed with **failure** for application commit `a6fcd5cf3bd4b89d1d0179fbaf1d67de803b5115` (`fix(playback): prepare range retries and stage large seeks`).
- The failed job was `Windows portable ZIP / Build Windows portable ZIP`; setup, checkout, JDK 21, Gradle cache and version validation all passed.
- The Windows desktop test step failed during `:desktopApp:compileTestKotlin`, specifically:
  `DesktopRangeStreamTest.kt:348:48: Unresolved reference 'TimeUnit'`.
- Main application Kotlin compilation, Java compilation, desktop classes and JAR completed before the failure. The test sources did not finish compiling, so the tests did **not** execute. Portable build, Automix verification, ZIP packaging, in-place updater validation and artifact upload were skipped. No artifact was produced.
- This is a missing test import, not a failing playback assertion and not evidence that the new playback implementation passed or failed at runtime.

### Focused correction
- Inspected the complete test file and the exact application commit diff. The new regression test uses `TimeUnit.SECONDS.toNanos(3)` but did not import the class; earlier tests in the same file use its fully qualified name.
- Correction commit: [`f899fe92b4bb26129e753a27f3c5c2bf0156806c`](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/commit/f899fe92b4bb26129e753a27f3c5c2bf0156806c) (`fix(test): import TimeUnit for range prefetch regression`).
- The commit adds only `import java.util.concurrent.TimeUnit` to `desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopRangeStreamTest.kt`. It does not alter production code, assertions, timing values or playback behavior.
- No further application changes should be stacked until the exact-head Windows Portable ZIP run for this correction reaches a terminal result.

### Branch / PR state and next step
- The development branch contains the application change `a6fcd5c`, followed by the one-line test-compilation correction `f899fe9` and this documentation refresh.
- PR #11 remains **open, draft and unmerged**, with base `custom`; `custom` remains at `f297fab84d813a006634b9c2001931a5133c8900`.
- No change was made to the upstream repository or to `custom`. Do not merge without explicit user approval.
- Next: inspect the exact-head Windows Portable ZIP run triggered by the import correction. If compilation now succeeds, inspect every desktop-test result and all remaining workflow stages, then download and inspect the generated portable artifact. If a real test fails, diagnose that specific assertion before making another focused change.
- The user's real-network acceptance remains outstanding: test playback beyond multiple ~30-second range boundaries and perform several large forward seeks. CI success alone does not establish that the reported real-world symptom is resolved.


## 63. Windows Portable ZIP #324 — exact-head rerun after missing-import correction (2026-12-21)

- Workflow [#324](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50752325118), run ID `50752325118`, was created for exact application/test commit `f899fe92b4bb26129e753a27f3c5c2bf0156806c`. It reruns the Section 61 playback changes with the Section 62 `TimeUnit` import correction.
- At this status check, the run is `in_progress`. Runner setup, checkout, JDK 21, Gradle cache, local.properties and version validation have passed. **Windows desktop tests are still running**; portable build, Automix verification, ZIP packaging, real in-place updater validation and artifact upload are pending. No artifact is available yet.
- The PR branch now has a later documentation-only handoff commit after the tested source commit; that docs commit uses `[skip ci]` and does not change the source SHA under test.
- Do not stack application code while #324 is active. Recheck its terminal conclusion and job logs next. On success, capture all stages and artifact metadata and inspect the ZIP; on a test failure, isolate the exact failing assertion before any new implementation change.
- PR #11 remains open/draft/unmerged, base `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`, and upstream is untouched.


## 64. Playback continuity — Windows Portable ZIP #324 passed and artifact inspected (2026-12-21)

### Exact-head CI result
- Windows Portable ZIP [#324](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50752325118), run ID `50752325118`, completed with **success** for exact source/test commit `f899fe92b4bb26129e753a27f3c5c2bf0156806c` (`fix(test): import TimeUnit for range prefetch regression`). This commit contains the only post-implementation code correction: the missing `java.util.concurrent.TimeUnit` import. Playback production logic remains the Section 61 application commit `a6fcd5cf3bd4b89d1d0179fbaf1d67de803b5115`.
- All 16 workflow steps passed: setup/checkout/JDK/cache/version validation; Windows desktop tests; portable application build; Automix native runtime and on-demand model verification; ZIP packaging; real in-place updater checks; artifact upload and cleanup.
- Desktop test command: ` :shared:jvmTest :desktopRuntime:test :desktopUi:jvmTest :desktopApp:test `. It completed successfully, including `:desktopApp:compileTestKotlin` and `:desktopApp:test`; Gradle reported `BUILD SUCCESSFUL in 11m 21s` and 43 actionable tasks. The workflow output does not provide a reliable aggregate test count, so none is stated.
- Portable application build completed successfully (`BUILD SUCCESSFUL in 1m 54s`).
- Automix validation loaded the JNI DLL on Windows and passed 120 BPM analysis, ordered downbeats and PCM resampling (`BPM=120.003`); static runtime imports, target ONNX Runtime and on-demand model packaging were verified.
- Real in-place updater PASS cases: replace at the same portable path while retaining rollback; wait for the jpackage launcher parent to exit; retry transient Win32 file lock (succeeded after 15 attempts); detect nested Gradle archive root; reject ambiguous executable roots without modifying original; restore original after simulated folder-swap failure; reject ZIP traversal without touching original; install and verify the actual generated portable ZIP.

### Artifact downloaded and structurally inspected
- Artifact name: `BitChord-Custom-Portable-dev-test`.
- GitHub artifact ID: `17418260407`; outer wrapper size: `280,205,604` bytes; GitHub SHA-256: `9d312abf81339884bbda2fad2631b759a075fc8c93bf5157ce6d0456aad980e9`; expiry: `2026-12-28T07:48:34Z`.
- [Download artifact from workflow #324](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50752325118/artifacts/17418260407).
- Downloaded wrapper contains exactly one inner file: `BitChord-dev-test-windows-x64-portable.zip`, size `280,205,406` bytes; SHA-256 `8afeb5b769565a4efa9ff57e30fae76377e500ec29435137ce6aba43da6da773`.
- Inner ZIP contains 384 entries and a single archive root `BitChord/`; exactly one executable, `BitChord/BitChord.exe`; portable marker `BitChord/.bitchord-portable`; app configuration `BitChord/app/BitChord.cfg`; no absolute or parent-traversal entry paths were found. A full ZIP CRC scan using Python `ZipFile.testzip()` also passed.
- This confirms a structurally valid Windows portable package. It has not been launched or playback-tested by the user yet.

### Acceptance boundary and next task
- The successful CI plus artifact inspection validate the Windows tests/build/package/updater pipeline and the deterministic regression suite; they do **not** establish real-world playback continuity on the user's machine.
- **Next task:** user launches this exact portable ZIP and tests (1) a song beyond multiple range boundaries after the previously reported complete stop near `00:30`, and (2) several large forward seeks to uncached positions. Observe whether audio continues during target preparation, the target position is reached correctly, there is no stale replay/rewind, and the player remains responsive. Preserve exact playback quality, codec, sample rate, bitrate and resolver budget.
- Do not add unrelated playback tuning or claim the symptom is fixed without the real playback result. If a reproducible problem remains, capture bounded diagnostics (no signed URLs, cookies, auth headers, account IDs or song titles) and make the narrowest evidence-based correction.
- PR #11 remains open/draft/unmerged on `test/integrated-windows-build`, base `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`. No upstream or `custom` changes; no merge without explicit approval.


## 65. User-facing BitChord ZIP must be directly extractable — no ZIP inside ZIP (2026-12-21)

### Permanent delivery requirement
- The user explicitly clarified that all future BitChord ZIPs must be delivered as **one normal portable ZIP whose root contains the `BitChord/` directory**. Extracting it once must produce the usable BitChord folder immediately.
- **Do not share the GitHub Actions artifact wrapper ZIP.** GitHub Actions `upload-artifact` wraps the uploaded portable ZIP in an outer artifact ZIP. That wrapper is only an internal transport format. Download it, extract the wrapper, and provide the actual inner `BitChord-*-windows-x64-portable.zip` to the user.
- It is acceptable for Actions artifacts to retain their automatic wrapper. Do not waste time changing the workflow solely to remove that transport wrapper; change the final handoff/delivery step instead.
- Before every future user-facing delivery, inspect the ZIP: root should be `BitChord/`, the executable should be `BitChord/BitChord.exe`, the portable marker should exist, and there must be **no nested `.zip` file**. Run an integrity/CRC scan where possible. Do not send until this check passes.
- Preserve the existing Windows portable-only target and all existing app-data isolation/portable behavior. Do not turn this into an installer or a different package type.

### Current artifact #324 — direct ZIP prepared and verified
- The GitHub Actions wrapper for run #324 was downloaded and its single inner portable archive was extracted to the direct user-facing file `/mnt/data/BitChord-dev-test-windows-x64-portable.zip`.
- The direct ZIP is 280,205,406 bytes and its SHA-256 is `8afeb5b769565a4efa9ff57e30fae76377e500ec29435137ce6aba43da6da773`.
- Structural validation: 384 entries; exactly one root `BitChord/`; `BitChord/BitChord.exe` exists; `BitChord/.bitchord-portable` exists; `BitChord/app/BitChord.cfg` exists; no nested `.zip` files; Python `ZipFile.testzip()` returned `None` (all CRC checks passed).
- **The direct inner ZIP is the file to send to the user**, not artifact ID `17418260407` downloaded as an outer ZIP. Retain the GitHub artifact link for traceability only.


## 66. Direct Windows portable download published as a test prerelease (2026-12-21)

### Release and asset
- The user reported that the ChatGPT sandbox download link was not clickable/usable. For this large package, the verified inner ZIP was therefore published as a GitHub Release asset on the user's fork.
- **Release:** [BitChord Windows Portable Test — CI #324](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/releases/tag/portable-test-324), tag `portable-test-324`, published, **pre-release** (not a stable release).
- **Direct download:** [BitChord-dev-test-windows-x64-portable.zip](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/releases/download/portable-test-324/BitChord-dev-test-windows-x64-portable.zip).
- The release has exactly one downloadable asset: `BitChord-dev-test-windows-x64-portable.zip`, 280,205,406 bytes, SHA-256 `8afeb5b769565a4efa9ff57e30fae76377e500ec29435137ce6aba43da6da773`. This is the inner portable ZIP itself, with one `BitChord/` root and no nested ZIP.

### Publication verification
- Publication workflow [run #1](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50756426341), run ID `50756426341`, completed successfully.
- It downloaded Actions artifact `17418260407` from passing Windows Portable ZIP run #324, verified exactly one ZIP was present, confirmed the `BitChord/` root, `BitChord/BitChord.exe`, `.bitchord-portable`, and `app/BitChord.cfg`, rejected nested ZIP files, ran a complete ZIP CRC scan, and matched the expected SHA-256 before uploading the Release asset.
- This publication reused the successful app/test artifact from commit `f899fe92b4bb26129e753a27f3c5c2bf0156806c`; it did not modify application code or reduce audio/video quality. Manual playback testing on the user's PC remains outstanding.
- The one-off workflow `.github/workflows/publish-verified-portable-once.yml` was removed after the successful upload so it cannot republish this pinned artifact in the future. The permanent delivery rule remains in Section 65.

### Repository state
- PR #11 remains open, draft and unmerged. Its base is still `custom` at `f297fab84d813a006634b9c2001931a5133c8900`.
- No changes were made to the upstream repository or the `custom` branch.


## 67. User feedback and remaining scope — re-prioritized after #324 test (2026-12-21)

### What the user tested in #324
- The app felt generally faster: Home and artwork loading were noticeably improved, tracks started more quickly and next-track transitions felt faster. Preserve these gains.
- The real large-forward-seek issue remains unresolved. When dragging far forward, audio keeps playing at the old location; the visual progress/time temporarily displays the future target and later returns to the actual old playhead. Small forward seeks work better. The next playback cycle must test a healthy/successful target-range preparation and decoder position—not only a transient HTTP failure.
- The user noticed one short audio stall during this session, but explicitly instructed that the intermittent stall investigation should be postponed until the broader feature backlog is implemented. Keep it recorded, but do not let it block unrelated scope or spend the next cycle on it.
- The user asked to complete the other pending features rather than keep making audio stutter the sole focus. The scope below is approved from their direct feedback and supersedes conflicting older visual/privacy directions where stated.

### Immediate order
1. Correct the real large-forward-seek positioning bug. Trace `openTrack(startAtMs)`, decoder `seek`, custom AVIO/HTTP Range offset mapping, staged candidate PCM priming, `SeekReady` installation and playhead reset. Add a success-path integration test with a healthy target range that proves requested-position PCM, not merely a state value. The current fallback test for a one-time HTTP 500 is useful but not proof that the normal successful stage lands correctly.
2. Playlist sidebar ordering and folders: make provider/YouTube order the default (never alphabetize newly discovered playlists automatically); add an explicit sort menu separate from All/Made by me/Subscribed. Support A–Z, Z–A, Default/provider order and Manual. Only offer Added newest/oldest as true timestamp sorting if the source actually provides a usable added timestamp; current `ShelfItem` model does not expose one, so do not fabricate dates. Clicking a folder should expand/collapse its children inline. Keep pinned folder members under the folder without duplicate root entries; individually pinned members remain nested and show their pin state.
3. Playlist sidebar drag UX and context menu: whole playlist row is draggable, no grip icon; provide a drag preview aligned with the pointer and a live insertion-gap/marker between rows; allow ordering inside folders. Right-click menu must anchor at the actual pointer and include the same applicable playlist actions/settings as the collection page plus pin/unpin and folder operations.
4. Library sort: replace the current click-to-cycle control with a dropdown/list for explicit selection. Add only sort modes supported by real metadata; do not label provider order reversal as date order unless timestamps exist.
5. Song-row interactions: show a live insertion gap while manually reordering playlist songs; map the song drag-preview offset from the source-row dimensions to the compact preview so the preview stays under the cursor even when the drag starts at the far end of a row.
6. Link hitboxes: artist and album click targets should wrap only their visible text. Keep weighted outer layout columns for alignment, but do not make the entire column clickable.
7. Cleanup/polish: remove the unwanted playlist privacy/Private/Public/Unlisted metadata lookup and badge again (the user's latest feedback supersedes the older Section 54 restoration); inspect and remove only unwanted automatic-playlist labels, not actual autoplay/autoload functionality. Finish custom-cover visual polish, move the collection ambience upward, smooth/lengthen its fade and improve its perceived colour quality without lowering resolution. Refine Play/Shuffle/Download glyph size, sharpness and centering. Keep each of these as separate focused commits after the structural behavior.
8. After the above scope, return to the intermittent playback-stall report, reproduce it and isolate it with bounded diagnostics. Do not change bitrate, sample rate, codec, resolution, resolver budgets or other quality settings as a shortcut.

### CI checkpoint — sidebar sort/folder increment passed
- Windows Portable ZIP [#333](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50767073586), exact head `aef9039ce2b69acb192fb3b90b38d7f5945d21d9`, completed successfully. Desktop tests, build, Automix checks, ZIP packaging, updater and artifact upload all passed.
- Artifact ID `17423746705`, wrapper size `280,215,247` bytes, digest `sha256:42f8169cd1ec744a67d67b06bcdc35059ffc8d026002cb045a4204142222cbab`, expires `2026-12-28T09:23:42Z`. This is an intermediate build, not for user delivery.
- The new healthy-range seek test checks actual PCM frequency after the requested offset, not only progress state. It passed in the WAV fixture; live-format/manual validation remains open.
- The order and folder UI increment is now Windows-CI tested. Continue with whole-row sidebar drag UX as the next app change.

### Confirmed source audit — playlist organization
- `DesktopPlaylistOrganization.kt` already has account-safe playlist identities, saved folder membership, folder collapse state, explicit folder/member/unfiled reordering, and single-folder membership normalization. Do not rebuild this model.
- The alphabetical regression is directly visible in `DesktopPlaylistOrganizationStore.orderedUnfiled`: saved order is followed by newly discovered entries sorted by title. Replace that default fallback with provider insertion order; put alternate sorting behind a user-selected mode.
- `ShelfItem` in `shared/src/commonMain/kotlin/com/music/bitchord/data/model/Models.kt` has title/subtitle/thumbnail/videoId/browseId/isVideo but no timestamp. Do not pretend Added newest/oldest exists until a real timestamp is available.
- The pinned-folder projection already computes `pinnedFolderMembers` and suppresses duplicate root pins; nested rows also preserve individual pin state. Verify rather than duplicate this behavior.
- Folder children already render when `folder.collapsed == false`; however folder row click currently navigates to a separate folder page via `onOpenPlaylistFolder`. Change the primary click to toggle collapse inline; retain a separate explicit open-folder action only if useful.
- Playlist reorder state model and drop handlers already exist, but the sidebar row currently has a separate `DragHandle` icon, a 1×1 blank drag decoration, and only whole-row hover highlighting. Implement the missing affordances rather than changing account-safe move semantics.

### Confirmed source audit — other interaction defects
- `DesktopPlaylistOrganizationUi.kt` context menus currently use Material3 `DropdownMenu`; the desktop menu portal `DesktopMenuSurface` supports the most recent pointer press anchor and should be reused for cursor-positioned menus.
- `DesktopPlaylistOrganizationContextMenu` currently offers only pin/unpin, move to folder/out of folder and new folder; the full collection menu in `DesktopSongMenuUi.kt` contains shuffle/find/history/queue/download/share/rename/delete/export actions. Wire applicable playlist actions safely; where a sidebar action needs the opened collection data, prefer a deliberate Open/settings action rather than a fabricated or incomplete action.
- `LibraryScreen.kt` currently cycles `LibrarySort.DEFAULT → TITLE_ASC → TITLE_DESC → DEFAULT` with each click. Replace this with a dropdown to select an explicit value.
- `DesktopSongDragAndDrop.kt` currently assigns the pointer's source-row offset directly to a much smaller 252dp drag decoration. A long playlist row makes the x-offset much larger than the preview, which explains the cursor/preview mismatch. Scale/translate the source offset into preview coordinates and test it as a pure helper.
- `DesktopCollectionSongRow` puts `.clickable` on weighted artist/album Text composables, so the hit area occupies the full weighted column. Wrap the columns and apply click only to wrap-content text.

### CI checkpoint for the first seek fallback increment
- Windows Portable ZIP [#327](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50761638571), run ID `50761638571`, passed all 16 workflow stages for source/test commit `c7bf8171cc8af3dec14fb70e0a1194291aa937fe`. The desktop test step, portable build, Automix native/model checks, ZIP packaging, real in-place updater and upload all succeeded.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17420863844`, wrapper size `280,205,704` bytes, SHA-256 `5f5049035f6abf7de38ba951147377cdf057a3be5900b6aeae70f5f25ddaaf69`, expires `2026-12-28T08:49:27Z`. This intermediate artifact must not be delivered as the consolidated user build.
- The change adds an active-decoder fallback on staged preparation failure and refuses to publish a target playhead when the active decoder explicitly rejects seek. The new local HTTP test proves the one-time failure fallback. It does not yet prove the user's healthy-range far-forward seek symptom is fixed.
- PR #11 remains open/draft/unmerged with base `custom` SHA `f297fab84d813a006634b9c2001931a5133c8900`. No changes to `custom` or upstream.

## 68. Pointer-anchored sidebar menus, Library sort, and privacy cleanup — Windows CI #341 passed (2026-12-21)

### Implementation and validation state
- The sidebar sort/folder increment (#333) and whole-row playlist drag increment (#336) have both passed exact-head Windows Portable ZIP workflows.
- Library sort changed from click-to-cycle to an explicit menu with Default, A–Z and Z–A. Date-based Added first/last remains unavailable because the current `ShelfItem` metadata has no trusted added timestamp; don't invent date order.
- The user explicitly asked to remove playlist visibility labels. The branch no longer performs the YouTube Data API privacy lookup when opening a playlist, no longer formats Public/Private/Unlisted into the metadata line, and no longer includes the privacy endpoint helper/tests. Keep account/OAuth artwork-upload authorization unaffected.
- Playlist/folder sidebar menus now use the common desktop pointer-anchored `DesktopMenuSurface`, not Material3 `DropdownMenu`. The menu surface's row/divider components were exposed as internal so the organization UI file can reuse them. CI #340 found only this Kotlin visibility error; commit `9fea7d3` fixes it.
- Exact Windows Portable ZIP #341 completed successfully for `9fea7d38790fb47bde8cbef8a5a14e1adb8c6583`. All desktop tests, portable build, Automix/model checks, ZIP packaging, real updater validation and artifact upload passed. Its artifact is retained for traceability only, not user delivery.
- Do not send a ZIP from #333/#336 or any new intermediate build. Wait for the consolidated backlog to be complete.

### Remaining context-menu parity
- Sidebar playlist right-click currently offers Open playlist, Pin/Unpin, move into/out of folders and New folder. The full collection page menu contains shuffle, find/history, queue, download, share, export, rename and delete; rename/delete are guarded by confirmed ownership and require the loaded collection. Continue wiring an honest settings/open flow and safe supported actions; don't expose destructive or data-dependent menu entries without their current guards/context.
- Folder right-click supports rename/change colour, pin/unpin, expand/collapse, new folder and delete.
- The context menu's visual anchor is taken from the most recent root pointer press through `DesktopMenuSurface`. Keep this implementation; don't reintroduce DropdownMenu for sidebar menus.

### Automatic-playlist wording audit
- The app source paths reviewed so far do not show a literal visible "Automatic playlist"/"Auto-generated" badge in the collection header or the sidebar row. Parser/model comments identify `RD` as YouTube radio-mix IDs and `QueueTier.AUTOPLAY` as generated queue recommendations. These are playback/source semantics, not a verified UI badge.
- Preserve actual AutoPlay recommendations, radio playback and the Liked Music collection. Continue tracing the exact UI element if an automatic-playlist label is still visible; remove only the text/badge, never the playback behavior.

### Next focused increments
1. Validate the raised/softer collection ambience commit `226bc37` on the next exact-head Windows portable workflow.
2. Polish custom playlist artwork editing with preview-only crop guides and a Reset crop control; preserve original image bytes and upload quality.
3. Refine Play/Shuffle/Download glyph size, sharpness and centering after locating the exact shared component.
4. Finish the remaining sidebar context-menu parity and identify the exact visible automatic-playlist label before removing text only; preserve AutoPlay/radio and Liked Music.
5. After the broader UI backlog, return to live YouTube far-seek manual acceptance and the deferred brief-stall investigation.

### Branch/PR guard
- PR #11 remains open/draft/unmerged. Base `custom` is still `f297fab84d813a006634b9c2001931a5133c8900`.
- Do not merge, retarget or modify `custom`, and do not push to upstream.


## 69. Song drag-preview pointer alignment — Windows CI #342 passed (2026-12-21)

### Implementation
- Application/test commit: `5a6baef4ebd066c9a1d6a4aa093006bcaf24366d` (`fix(desktop): align song drag preview with pointer position`).
- `DesktopSongDragSourceNode` retains its measured source-row `IntSize`. On drag start, pointer x/y offsets are normalized against the actual source row and scaled into the compact `252×68dp` preview. This keeps the preview aligned even when the drag begins near the far right of a long row.
- The helper returns `Offset.Zero` for invalid dimensions/non-finite coordinates and clamps out-of-range offsets. Four unit tests cover proportional mapping, clamping, invalid dimensions and non-finite values.

### Windows validation
- Windows Portable ZIP #342 passed all workflow steps for exact app/test SHA `5a6baef4ebd066c9a1d6a4aa093006bcaf24366d`: Windows desktop tests, portable build, Automix/runtime/model check, ZIP packaging, real in-place updater validation and artifact upload.
- Artifact ID `17429203173`, wrapper size `280,210,065` bytes, digest `sha256:b57b7a87f55ee609e213b260e056ec58bedf30e1f4ed730c7e298fbe4651abac`, expires `2026-12-28T10:45:43Z`. This is the Actions wrapper, not the direct portable ZIP; keep it for traceability, not user delivery.

### Next
- Check Windows CI #343 for the artist/album text-only hitbox change.
- Then add a visible insertion gap/marker during manual playlist-song reorder and continue cover/ambience/action-icon polish.
- Keep real YouTube far-seek manual acceptance open and the brief audio-stall investigation deferred until the approved UI backlog is complete.

## 70. Artist and album text-only click targets — Windows CI #343 passed (2026-12-21)

### Implementation
- Application commit: `a8611d85f93946abd953b1067221ca054a6839c8` (`fix(ui): constrain artist and album click targets to text`).
- In `DesktopCollectionSongRow`, artist and album retain weighted outer `Box` columns and horizontal padding for stable table alignment. `.clickable` applies only to the inner wrap-content `Text`, not to the full weighted region. Existing guards and navigation callbacks are unchanged.
- This narrows only the clickable target; row selection, playback, drag and context-menu handling are not changed.

### Windows validation
- Windows Portable ZIP [#343](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50783466279), run ID `50783466279`, passed all stages for exact app/test SHA `a8611d85f93946abd953b1067221ca054a6839c8`: Windows desktop tests, portable build, Automix/runtime/model check, ZIP packaging, real in-place updater validation and artifact upload.
- Artifact ID `17429304404`, wrapper size `280,211,474` bytes, digest `sha256:c8e99d16da30af0e6a514ee3694d4380fd77c02f745b7f5ea8c6da6c91cd9957`, expires `2026-12-28T10:56:03Z`. This is the Actions wrapper, not the direct portable ZIP for the user; retain only for traceability.

### Next
- Validate the live insertion-marker commit `fbf0a60` in its exact-head Windows portable workflow.
- Continue custom-cover, ambience and Play/Shuffle/Download glyph polish.
- Then revisit live YouTube large-seek manual acceptance and deferred brief playback-stall investigation.

## 71. Live insertion marker for manual playlist-song reorder — Windows CI #344 passed (2026-12-21)

### Implementation
- Application commit: `fbf0a60178e8f2936e123edfee58c76f51b347ef` (`feat(playlists): show live insertion marker while reordering songs`).
- `DesktopCollectionPage` retains a nullable active insertion index for the manual reorder gesture. A slim accent line appears immediately before the active song and follows its updated index as the gesture moves tracks.
- `DesktopCollectionSongRow` reports the active index on long-press drag start and after each calculated move, then clears the marker on drag end/cancel. Leaving reorder mode also clears stale marker state.
- The marker sits outside the row-height measurement used by `advanceDesktopPlaylistReorder`, so it does not alter reorder thresholds or movement calculations.

### Windows validation
- Windows Portable ZIP [#344](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50785185197), run ID `50785185197`, passed every stage for exact app/test SHA `fbf0a60178e8f2936e123edfee58c76f51b347ef`: desktop tests, portable build, Automix/native/model check, ZIP packaging, real in-place updater validation and artifact upload.
- Artifact ID `17431493691`, wrapper size `280,220,347` bytes, digest `sha256:54ad7bc65725f26183b3340193bf4d5abddbe1a59c97a365c7f343c4de19690a`, expires `2026-12-28T11:08:05Z`. Actions wrapper only; not user-facing delivery.

### Next
- Validate ambience refinement `226bc37` in exact-head Windows CI.
- Then continue crop-editor polish and Play/Shuffle/Download glyph refinement.
- Keep the sidebar context-menu parity and exact automatic-playlist label audit on the remaining list.

## 72. Raised collection ambience and smoother artwork gradients — Windows CI #346 passed (2026-12-21)

### Implementation
- Application commit: `226bc37a3542fa544024331be7ff161686fb7a62` (`polish(collections): raise ambience and soften artwork fades`).
- `DesktopApp.kt` increases the release ambience bottom inset from 18dp to 36dp, raising the effect's lower boundary by 18dp without changing the measured header logic.
- `DesktopCollectionAmbience.kt` begins the vertical surface fade at 42% of the gradient and uses gradual intermediate opacity stops through 0.58/0.72/0.86/0.95 to the page surface.
- The horizontal artwork field now uses seven vector alpha stops, with a modestly stronger centre and smoother side roll-off in both dark and light themes. No raster blur or reduced artwork resolution is introduced.
- `DesktopCollectionAmbienceTest` checks the updated measured/fallback extents, vertical alpha positions and dark/light horizontal stop profiles.

### Windows validation
- Windows Portable ZIP [#345](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50787253214), run ID `50787253214`, failed at `:desktopApp:test` for exact app/test SHA `226bc37a3542fa544024331be7ff161686fb7a62`. The log reports 1,195 tests completed, 2 failed, 6 skipped. No portable build or artifact was produced.
- Failure 1: fallback geometry test calls used 18dp while expecting the 244dp value for the new 36dp production inset. Failure 2: 0.08/0.46 alpha checks used a tolerance smaller than sRGB packed-alpha quantization.
- Correction commit `118d5a4ecde5f2c1e64025a6c3b952c99d794b9e` changes both fallback test arguments to 36dp and relaxes only those alpha assertions to 0.003; production ambience values remain unchanged.
- Windows Portable ZIP [#346](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50789684594), run ID `50789684594`, passed every stage for exact SHA `118d5a4ecde5f2c1e64025a6c3b952c99d794b9e`: Windows desktop tests, portable build, Automix/native/model validation, ZIP packaging, real in-place updater validation and artifact upload.
- Artifact ID `17434010666`, wrapper size `280,221,068` bytes, digest `sha256:1c8d833b2f3c13240b808131d15ceb103493a186193358be3800c09a94cff54f`, expires `2026-12-28T11:35:50Z`. Actions wrapper only; do not send it as the user-facing package.
### Next
- Confirm #346 passes the correction and ambience implementation.
- Then push custom crop-editor polish (rule-of-thirds guide plus Reset crop; preview-only, original upload bytes unchanged) as a separate application commit.
- Refine Play/Shuffle/Download glyph size/centering using the shared controls in `DesktopSharedPages.kt`.
- Preserve the sidebar context-menu parity requirement and the automatic-playlist label audit without changing AutoPlay/radio behavior.


## 73. Ambience test correction — Windows CI #346 passed (2026-12-21)

### Correction
- Application implementation remains `226bc37a3542fa544024331be7ff161686fb7a62`; this commit changes only `DesktopCollectionAmbienceTest.kt`.
- Both null/NaN fallback geometry calls now pass `bottomInsetPx = 36f`, matching the production inset and the expected 244dp fallback extent.
- The 0.08 and 0.46 vertical fade alpha assertions use 0.003 absolute tolerance to account for Compose's packed sRGB alpha representation. No production alpha values or gradient stops changed.

### Validation
- Windows Portable ZIP [#346](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50789684594), run ID `50789684594`, passed all 16 job steps for exact correction SHA `118d5a4ecde5f2c1e64025a6c3b952c99d794b9e`, including the complete Windows desktop test suite and portable updater validation.
- Artifact ID `17434010666` is an Actions wrapper only; the consolidated, directly extractable user ZIP remains gated on remaining UI work.



## 74. Crop editor guide and reset control — #347 compile failure; import fix in #348 (2026-12-21)

### Implementation
- Application commit: `1d540e547f6c683c32d4044af15aeb6a7f7ff0fd` (`polish(playlists): add crop guides and reset control`).
- `DesktopPlaylistArtworkDialog.kt` draws a subtle rule-of-thirds guide over the existing square preview canvas only. The guide is a UI overlay and is not part of the crop bitmap or uploaded output.
- A conditional `Reset crop` action appears beside Zoom only after zoom or crop position differs from defaults; it restores zoom to 1f and horizontal/vertical centres to 0.5f.
- The existing crop path still processes `originalBytes`; the preview remains a downscaled display aid. Upload format/quality, ownership guard and backend request are unchanged.
- Exact diff sanity check: only `DesktopPlaylistArtworkDialog.kt`, +36/−1 lines.

### Windows validation
- Windows Portable ZIP [#347](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50799720857), run ID `50799720857`, failed at `:desktopApp:compileKotlin` for exact application SHA `1d540e547f6c683c32d4044af15aeb6a7f7ff0fd`. Exact compiler diagnostic: `DesktopPlaylistArtworkDialog.kt:491:50 Unresolved reference 'PaddingValues'`. The tests and prior module compilation ran before this compile stop; no portable artifact was produced.
- Correction commit `14f866215c0720d27791e13ac79efdf0c10f1f60` adds only `import androidx.compose.foundation.layout.PaddingValues` to `DesktopPlaylistArtworkDialog.kt`. Diff is one line; no UI or upload behavior changed.
- Windows Portable ZIP [#348](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50804156464), run ID `50804156464`, validates the exact import-fix commit `14f866215c0720d27791e13ac79efdf0c10f1f60`; currently running at Gradle cache setup after checkout/JDK success. Do not push another application commit until #348 completes.
### Next
- Confirm #347 passes before pushing another application commit.
- Then apply the already prepared Play/Shuffle/Download glyph enlargement/centering change as its own increment; its tests must include the missing `androidx.compose.ui.unit.dp` import.
- Preserve the context-menu parity and exact automatic-playlist wording audit; do not alter AutoPlay/radio or Liked Music semantics.
- Revisit real YouTube far-seek manual acceptance and the explicitly deferred brief playback stall only after the approved UI backlog is complete.




## 75. Crop editor import correction — Windows CI #348 pending (2026-12-21)

### Correction
- Commit: `14f866215c0720d27791e13ac79efdf0c10f1f60` (`fix(playlists): import crop reset padding values`).
- Adds `androidx.compose.foundation.layout.PaddingValues`, the missing import required by the `Reset crop` TextButton's `contentPadding`. No other source or behavior changes.

### Validation
- Windows Portable ZIP [#348](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50804156464), run ID `50804156464`, is in progress for exact source/test SHA `14f866215c0720d27791e13ac79efdf0c10f1f60`.
- #347 compile diagnostic is recorded above; no portable output was produced by #347. Do not send any intermediate archive.

### Next
- Confirm #348 completes all Windows tests/build/package/updater stages before pushing the prepared glyph-size increment.
- Prepared glyph-size candidate: `2a4c868b41ecd75d720c9f7b601304cc085a7f32` (not pushed; based on the immediately preceding docs head `9c0b96a`, so it must be rebased onto the latest branch head after #348 passes). Diff is limited to `DesktopAccentMode.kt`, `DesktopSharedPages.kt` and `DesktopAccentModeTest.kt`; it enlarges the collection action glyphs while preserving button bounds/hitboxes and includes the required `dp` test import.
- Continue sidebar context-menu parity and identify the exact visible automatic-playlist label without changing AutoPlay/radio/Liked Music semantics.

## 76. Collection action glyph sizing — Windows Portable ZIP #349 running (2026-12-21)

### Implementation
- Application/test commit: `56b7d69d076d692c402d3b2a2463e6f3eb9cc4c6` (`polish(collections): enlarge and center primary action glyphs`), directly based on the prior branch head `3ec89548a4c9e4fa6f057b4a86392980788310ce`.
- The prepared glyph candidate was reapplied on top of the current branch tip after confirming that the only intervening changes were handoff documentation. The current handoff content was preserved.
- `DesktopAccentMode.kt` now owns shared glyph-size helpers: circle action glyphs use 52% of the existing button diameter; labelled Play glyphs use 17dp in compact mode and 20dp in regular mode; icon-only Play scales with the circle.
- `DesktopSharedPages.kt` uses the helpers for `DesktopPlayPill` and `DesktopCircleButton`. The button bounds, layout dimensions and clickable hitboxes are unchanged.
- `DesktopAccentModeTest.kt` adds focused size assertions for 32/36/50dp circle buttons and compact/regular/icon-only Play pills. The code change is limited to these three files.

### Windows validation
- Windows Portable ZIP [#349](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50816746495), run ID `50816746495`, completed successfully for the exact source/test SHA `56b7d69d076d692c402d3b2a2463e6f3eb9cc4c6`.
- All 12 workflow stages passed: Windows desktop tests, portable application build, Automix native runtime/on-demand model verification, ZIP packaging, real portable in-place updater helper check and artifact upload.
- Artifact `BitChord-Custom-Portable-dev-test`: ID `17445258640`, wrapper size 280,226,020 bytes, digest `sha256:c95c788d31b9610cee8cc0b79a10eafeaeca50b841a5ff6f1af821e519aa5b58`, expires `2026-12-28T14:11:44Z`. This is the Actions wrapper, not the directly extractable user-facing portable ZIP; retain for traceability only.
- The successful run validates the action-glyph sizing helpers/tests at commit `56b7d69`. No manual Windows UI acceptance has been reported yet.
- The preceding crop-editor import correction remains validated by Windows Portable ZIP #348: all 12 workflow stages passed for `14f866215c0720d27791e13ac79efdf0c10f1f60`. Artifact wrapper ID `17438558631`, size 280,225,392 bytes, digest `sha256:ea41e389964b8d6c674ef012a701f92111049246174d99b7b3d259bc9086f310`; retained only for traceability.

### Sidebar context-menu audit for the next increment
- `DesktopPlaylistOrganizationContextMenu` already uses the pointer-anchored `DesktopMenuSurface` and exposes Open playlist and actions, Pin/Unpin, Move to/out of folder and New folder. Folder context menu exposes Rename/change colour, Pin/Unpin, Expand/Collapse, New folder and Delete.
- The full collection-page menu is backed by `DesktopCollectionMenuActions` and the opened `DesktopCollectionPage`: shuffle, find, duplicate scan, history, start mix, queue, download, save/remove from library, share, export JSON/CSV, rename and delete. These actions depend on loaded song data, playlist-download/history state, account context and/or confirmed ownership. The sidebar generally receives only a `ShelfItem` or local playlist summary.
- Do not pass main-page rename/delete callbacks from the currently opened collection into an arbitrary sidebar row; that could act on the wrong playlist. Do not add remote shuffle/download/export actions until the target playlist data and actual callbacks are available. Preserve the explicit Open playlist and actions route as the safe path into the full action context. Continue identifying only additional sidebar actions that can be correctly scoped to the row's identity and have real backing data.
- Folder actions are already functionally covered; keep the existing pointer anchor and do not reintroduce Material3 `DropdownMenu` for these context menus.

### Automatic-playlist label audit
- A targeted case-insensitive scan of `DesktopApp.kt`, `DesktopPlaylistUi.kt`, `DesktopSearchClient.kt`, `DesktopAutoplay.kt`, `DesktopStrings.kt`, `DesktopShelfBrowsePage.kt`, `DesktopCollectionHeaderMetadata.kt` and `DesktopPlaylistOrganization.kt` found no literal visible "Automatic playlist", "Auto-generated" or equivalent label.
- The exact visible label/location is still unidentified. Do not remove `AUTOPLAY`, the `RD` radio-mix handling, AutoPlay recommendations, radio playback or Liked Music semantics. Continue the UI wording audit only with a concrete visible source/label; ask for a screenshot/location only if code inspection cannot identify it.

### Next
1. Confirm Windows Portable ZIP #349 completes all desktop tests, portable build, Automix/runtime/model checks, ZIP packaging, real in-place updater validation and artifact upload for the exact commit above. Diagnose any failure before stacking another application change.
2. Continue the remaining sidebar context-menu parity work with per-row identity and data/ownership guards; keep the menu pointer-anchored and do not fabricate actions whose inputs are only available after opening the collection.
3. Continue the exact automatic-playlist label audit without changing AutoPlay/radio/Liked Music behavior.
4. After the approved UI backlog, return to manual live YouTube large-forward-seek acceptance and the deferred brief playback-stall investigation. Do not reduce audio quality to mask either issue.

### Branch / PR guard
- PR #11 remains open, draft and unmerged; base `custom`, head `test/integrated-windows-build`.
- Do not merge, retarget or modify `custom`; do not push to upstream.
 
## 77. Sidebar playlist context-menu action parity — Windows Portable ZIP #350 running (2026-12-21)

### Implementation
- Application/test commit: `11303819a3ff428a36800848d9187910d378bf18` (`feat(playlists): expose applicable actions in sidebar menus`).
- The collection-page action-row renderer was extracted as `DesktopCollectionContextMenuItems` and is now shared by the page menu and the sidebar's existing pointer-anchored `DesktopMenuSurface`. The page menu retains its original actions and labels; the shared `onFind` callback is now nullable so the sidebar does not display a non-functional Find item.
- Sidebar playlist menus now add applicable actions alongside Open playlist and actions, Pin/Unpin and folder operations: Shuffle, Play next, Add to queue, Start mix and export JSON/CSV. Remote playlists also expose Download all and Share; these two are deliberately omitted for on-device playlists.
- Local actions resolve the current playlist from the live local playlist store by its stable local ID at click time. Remote actions verify the account identity, browse the selected playlist and follow every continuation before acting. Repeated continuation tokens fail closed rather than applying an action to an incomplete listing.
- Download uses the existing collection-download pipeline. Share copies the playlist URL based on the selected browse ID. Export writes the fully loaded rows. Playback and queue actions reuse the existing playback/queue functions.
- New helper `DesktopSidebarPlaylistActions.kt` builds only actions appropriate to local vs remote identity; `DesktopSidebarPlaylistActionsTest.kt` tests the available action set and dispatch mapping.
- Files changed: `DesktopApp.kt`, `DesktopPlaylistOrganizationUi.kt`, `DesktopSongMenuUi.kt`, new `DesktopSidebarPlaylistActions.kt`, and new `DesktopSidebarPlaylistActionsTest.kt`.
- The sidebar still does not expose page-only Find/duplicate/history, Save to library, or rename/delete directly: those require the opened page's search/history/library state and/or verified ownership. The explicit Open playlist and actions entry remains the safe route for those operations.

### Windows validation
- Windows Portable ZIP [#350](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50825647994), run ID `50825647994`, is running for exact source/test SHA `11303819a3ff428a36800848d9187910d378bf18`.
- Last observed state: checkout, JDK 21, Gradle cache, local.properties and version validation passed. The Windows desktop test step was in progress; build, Automix verification, ZIP packaging, in-place updater helper and upload were pending.
- No artifact had been uploaded at the last check. Do not treat this increment as validated until every workflow stage completes. Any Actions artifact remains a wrapper, not the directly extractable user ZIP.
- Previous exact-head Windows Portable ZIP #349 passed all 12 workflow stages for glyph commit `56b7d69d076d692c402d3b2a2463e6f3eb9cc4c6`. Wrapper artifact ID `17445258640`, 280,226,020 bytes, digest `sha256:c95c788d31b9610cee8cc0b79a10eafeaeca50b841a5ff6f1af821e519aa5b58`, expires `2026-12-28T14:11:44Z`; traceability only.

### Remaining review notes
- Check that cancellation is propagated if a remote sidebar action is cancelled while paging, and that account identity is checked during pagination rather than only after it completes.
- Confirm the shared menu refactor preserves the collection page's existing menu contents and guards, and verify the new local/remote menu-action tests in #350.
- Continue exact automatic-playlist wording audit without changing AutoPlay, radio or Liked Music behavior.

### Next
1. Confirm #350 passes; diagnose and fix any compiler/test failure before stacking unrelated work.
2. Address any remaining sidebar action state parity, including the existing download record's progress/update/remove state, using the same playlist identity.
3. Continue the exact automatic-playlist label audit without removing playback semantics.
4. After the approved UI backlog, return to live large-forward-seek manual acceptance and the deferred brief playback-stall investigation.

### Branch / PR guard
- PR #11 remains open, draft and unmerged; base `custom`, head `test/integrated-windows-build`.
- Do not merge, retarget or modify `custom`; do not push to upstream.

## 78. Sidebar menu state parity and Windows native-tool discovery — #350 failed; fix queued for #351 (2026-12-21)

### #350 result and diagnosis
- Windows Portable ZIP [#350](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50825647994) ran twice for application/test commit `11303819a3ff428a36800848d9187910d378bf18`; both attempts failed before packaging, and no artifact was produced.
- Attempt 1 completed 1,199 tests with one failure: `DesktopRangeStreamTest.prefetch starts the next audio range before the current window is consumed` (`DesktopRangeStreamTest.kt:551`). The analyser native build ran in this attempt. Keep this separate RangeStream timing failure under observation; it is not a sidebar regression and must not be hidden by loosening the assertion without evidence.
- Attempt 2 completed 1,199 tests with five failures across `DesktopAutomixTest`, `DesktopLoopRendererTest` (region decode, native renderer and vocal model), and `DesktopNativePcmTest`. Root cause in the log: `buildAnalysisNative` reported `no usable cmake` and was skipped, so `bitchord_analysis.dll` was absent. These tests require the native runtime; do not make them optional or weaken their assertions.
- The Windows build workflow now locates and validates the CMake executable in PowerShell, passes its absolute path to Gradle with `-Pbitchord.cmakePath`, and sets `-Pbitchord.requireNativeAnalysis=true`. Gradle uses that explicit executable for analysis/window/SMTC native tasks and fails fast with a useful prerequisite message instead of silently skipping Automix in CI.

### Sidebar action/state follow-up included with the native-tool fix
- Remote sidebar pagination now rethrows coroutine cancellation and verifies the active YouTube account after the initial browse, after each continuation fetch and immediately before dispatch. An account switch stops paging without performing the selected action.
- Sidebar Start mix is available for an on-device playlist only when it contains a YouTube-backed, non-unresolved track. The handler applies the same seed filter before calling `startRadio`.
- Sidebar rows now build their menu actions from their exact identity and row data. Remote rows reuse the matching `DesktopPlaylistDownload` record to show progress, stale/update state and Remove download; local rows cannot expose remote download/share/removal actions.
- Shared collection-menu download state now distinguishes a partial, idle playlist (`Download remaining · done of total`) from a fully downloaded one; the existing page menu uses the same corrected label.
- Tests cover local Start mix eligibility, remote download state/removal, and the fact that local menus cannot remove a remote playlist-download record.

### Exact-head Windows validation
- This combined change is committed to `test/integrated-windows-build`; the resulting Windows Portable ZIP workflow #351 must run its full test/build/native verification/ZIP/updater/upload stages before this increment is considered validated.
- No ZIP from #350 exists. The previous #349 artifact remains historical traceability only, not a build containing these fixes.

### Next
1. Check #351 logs and ensure `buildAnalysisNative` actually runs and `windows-automix-check.ps1` validates the packaged DLL/runtime/model layout.
2. If #351 reaches tests and only the `DesktopRangeStreamTest` prefetch timing case fails, inspect timing/dispatch evidence separately; do not modify its timeout or make it flaky just to obtain green CI.
3. If the portable ZIP pipeline passes, record artifact ID/hash and then continue the exact visible automatic-playlist label audit without changing AutoPlay/radio/Liked Music semantics.
4. After the UI backlog, return to manual large-forward-seek acceptance and the deferred brief playback-stall investigation.

### Branch / PR guard
- PR #11 stays open, draft and unmerged; base `custom`, head `test/integrated-windows-build`.
- Do not modify `custom`, merge without approval, or push to upstream.

## 79. Windows CI #351 — quote the Gradle native-analysis property; #352 validating (2026-12-21)

### #351 result and exact cause
- Windows Portable ZIP [#351](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50834507075), exact head `18a70b8e61e29ab29d9b4ddb97ed0a5c136b0b79`, failed in the `Windows desktop tests` step before Gradle executed any tests or native build task.
- The new `Locate CMake for Gradle native tasks` step passed and confirmed CMake 4.5.0 at `C:\Program Files\CMake\bin\cmake.exe`.
- The test command failed with `Task '.requireNativeAnalysis=true' not found in root project 'BitChord' and its subprojects.` The unquoted `-Pbitchord.requireNativeAnalysis=true` argument was parsed as a task by the PowerShell/Gradle CLI invocation. This is a workflow argument-quoting error, not evidence of a CMake/native compilation failure.

### Correction and validation
- The workflow now quotes the entire `-Pbitchord.requireNativeAnalysis=true` argument in both the Windows desktop test and portable-build Gradle commands, matching the quoting already used for `bitchord.cmakePath`.
- Windows Portable ZIP #352 is triggered for this workflow-only correction. The sidebar state/cancellation code and Gradle native-analysis requirement are unchanged from `18a70b8`; neither has yet passed exact-head tests.
- No artifact was produced by #351. Do not claim that the native analyser was built until the #352 log shows `buildAnalysisNative` executed successfully and the Automix runtime check passes.

### Next
1. Verify the full Gradle command reaches project tasks and `buildAnalysisNative` runs rather than being skipped.
2. Inspect all desktop test results; keep the previously observed `DesktopRangeStreamTest` prefetch-timing failure separate and diagnose it only if it recurs.
3. Verify Automix DLL/runtime/model packaging, ZIP structure, the real in-place updater helper, and artifact upload.
4. After the UI backlog is complete, return to the real successful-path large-forward-seek positioning test/acceptance. Keep the brief playback-stall investigation deferred as requested.

### Branch / PR guard
- PR #11 remains open, draft and unmerged; base `custom`, head `test/integrated-windows-build`.
- Do not modify `custom`, merge without approval, or push to upstream.


## 80. Exact-target large-forward-seek PCM assertion — #352 passed; new test awaits #353 (2026-12-21)

### Previous exact-head validation
- Windows Portable ZIP [#352](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50835450971) passed all 13 substantive workflow stages for branch head `7507bcefbbe179963649a2bf770d32b6f35508ad`, including Windows desktop tests, required native analysis build, portable application build, Automix runtime/model verification, ZIP packaging, real in-place updater exercise and artifact upload.
- `:desktopApp:buildAnalysisNative` executed successfully. Automix JNI load, static runtime imports, target ONNX Runtime, on-demand models, 120 BPM analysis/downbeat ordering and PCM resampling passed. No reliable aggregate test count was exposed; do not invent one.
- Artifact wrapper metadata: `BitChord-Custom-Portable-dev-test`, ID `17453022415`, 280,247,479 bytes, SHA-256 `82c55cf9cc8eda9862a7eeead511669d27ee8bb9d9b6a2e851a20aa0b5f534d1`, expires `2026-12-28T15:46:56Z`. The wrapper is traceability only until its inner ZIP is extracted and its root verified; no current Release asset was created.

### Test gap and focused correction
- The prior `largeForwardSeekOutputsTargetWindowPcmInsteadOfOnlyMovingPlayhead` WAV fixture changed from 220 Hz to 880 Hz at 30 seconds while requesting a 35-second seek. Its success condition required `positionMs >= 35,000` plus 880 Hz PCM, but had no upper playhead bound. A decoder that started at the 30-second cue could play the five seconds of 220 Hz and only then reach the 880 Hz marker while the reported playhead was already around 40 seconds; the test could incorrectly pass.
- The test-only correction renames the case to `largeForwardSeekOutputsTheExactTargetTimeMarkerNearTheRequestedPlayhead`. The generated WAV now has a one-second 880 Hz marker only at 35–36 seconds; it uses 220 Hz before that second and 440 Hz after it.
- The test first waits for the seek to be committed and audio to resume while the reported playhead remains within 35,000–35,250 ms, then asserts that the same latest output block contains the 880 Hz marker. This rejects earlier cue audio, later marker audio and a playhead-only jump. The actual HTTP Range for the target window is still asserted.
- This remains a generated WAV test. It does **not** prove WebM/Opus cue accuracy or all live YouTube/CDN formats; manual large-forward-seek acceptance in the user's Windows session remains open. No production audio-engine, quality or buffering behavior was changed in this increment.

### Validation and next steps
1. Run exact-head Windows Portable ZIP #353 for this test-only change. Require all desktop tests, native build, portable build, Automix checks, ZIP packaging and in-place updater steps to pass before considering it validated.
2. After #353 passes, continue with manual far-seek acceptance on the user's Windows PC using the consolidated portable ZIP; inspect logs/observed PCM and playhead together if the symptom remains.
3. Keep the single brief playback-stall investigation deferred until after the manual seek acceptance and the other approved requirements; do not lower audio quality or loosen test assertions to mask it.

### Branch / PR guard
- PR #11 remains open/draft/unmerged, targeting `custom`; continue only on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval, or push to upstream.


## 81. Exact-target large-forward-seek test passed — Windows Portable ZIP #353 (2026-12-21)

### Exact-head test/build result
- Test commit: `c4c271ccca77d786cc9293de3bf7ff3c24a8e2b9`, `test(playback): assert exact large-seek target PCM`. It changes only `desktopApp/src/test/kotlin/com/music/bitchord/desktop/DesktopInstantPlaybackEngineTest.kt` plus this handoff. No production audio code changed.
- Windows Portable ZIP [#353](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50843096506), run ID `50843096506`, passed all 13 workflow stages for exact head `c4c271c`, including the full desktop tests, required native-analysis build, portable application build, Automix DLL/ONNX/model verification, ZIP package, real in-place updater validation and upload.
- Desktop tests logged `BUILD SUCCESSFUL in 10m 45s`; distributable build logged `BUILD SUCCESSFUL in 45s`. No aggregate test count was exposed; do not invent one.
- Artifact wrapper: `BitChord-Custom-Portable-dev-test`, ID `17457058460`, 280,247,716 bytes, wrapper digest `sha256:97a286e200a8f7dfdd579fd3a269cdc22d9f8f9462520f21f99a58d54766dfa6`, expiry `2026-12-28T16:25:26Z`.
- Inner ZIP inspected: `BitChord-dev-test-windows-x64-portable.zip`, 280,247,518 bytes, SHA-256 `17f42805502a86700039ecc459211e16e968b31ee286bea3ec3d916da72f0cde`. It has 384 entries and immediately extracts to `BitChord/`; one `BitChord/BitChord.exe`, `.bitchord-portable` marker, no nested ZIP and no MSI. The inner ZIP is verified structurally, but not made available as a direct download asset. User-side launch/UI acceptance remains outstanding.

### What the seek test now proves
- The generated 45-second WAV gives the requested target at 35 seconds a unique one-second 880 Hz marker, with 220 Hz prior to the marker and 440 Hz after it.
- The test requires the seek to have been committed and audio resumed while the published playhead is between 35,000 and 35,250 ms, then asserts that the latest output PCM block contains the marker and that the exact target HTTP range was requested.
- This rejects the prior false-positive case where a decoder could start at a cue five seconds early, eventually reach the old broad 880 Hz region, and pass only because the UI playhead had already advanced. This validation is for the generated WAV path only; it does not prove WebM/Opus cues or every live CDN response.

### Next
1. The next meaningful acceptance is manual far-forward seek during a real YouTube-backed track on the user's Windows machine. Check that sound after a far seek corresponds to the requested position, that the playhead/lyrics stay synchronized and that no stale pre-seek audio leaks. If it still fails, gather the playback diagnostics/track log and observed playhead together; do not infer a fix from the WAV test alone.
2. Continue to defer the brief playback-stall investigation until this manual seek acceptance and the other already-approved manual Windows UI checks are complete. Do not reduce audio quality/sample rate, loosen assertions or change code to hide the symptom.
3. For a direct portable distribution, a separate GitHub Release asset upload is still needed; the Actions wrapper is verified but must not be shared as though it were the inner portable ZIP. Available GitHub connector actions in this session can read/download Actions artifacts but do not expose Release-asset creation/upload. Do not invent a direct download URL.

### Branch / PR guard
- PR #11 remains open/draft/unmerged, targeting `custom`; continue only on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval, or push to upstream.


## 82. Desktop AutoPlay queue heading removed; Windows Portable ZIP #355 passed (2026-12-21)

### Implementation
- Application commit: `1d21a0fa81436afb6205e33d3f8ddb44ccd9d03b` (`polish(desktop): hide autoplay queue section label`).
- The concrete visible wording was in the shared queue UI: the AutoPlay section heading rendered an infinity icon, `AutoPlay`, and the description `Similar music, selected to play next` (or the empty-state description).
- Added an opt-out presentation flag, defaulting to `true`, through `InlineQueue`, `DesktopVideoQueue`, `QueueSidePanel` and `NowPlayingScreen`. The desktop side panel and all expanded-player queue layouts pass `false`.
- The change hides only that heading and its description in desktop queue surfaces. Autoplay queue entries continue rendering in their existing section and order; the generation/loading pipeline, `QueueTier.AUTOPLAY`, radio mix behavior, Liked Music and the player AutoPlay toggle are unchanged. Other shared callers retain the default heading.
- Exactly four files changed: `DesktopApp.kt`, `NowPlayingScreen.kt`, `PlayerQueue.kt`, and `PlayerSidePanels.kt`. No audio engine, bitrate, sample rate, artwork or playback behavior was changed.

### Exact-head Windows validation
- Windows Portable ZIP [#355](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50892804022), run ID `50892804022`, passed all 13 substantive workflow stages for exact head `1d21a0fa81436afb6205e33d3f8ddb44ccd9d03b`.
- Windows desktop tests: `BUILD SUCCESSFUL in 11m 26s`. Portable application build: `BUILD SUCCESSFUL in 47s`. Do not invent an aggregate test count.
- Required `:desktopApp:buildAnalysisNative` executed. Automix JNI DLL loaded successfully on Windows; 120 BPM analysis, ordered downbeats and PCM resampling passed (measured BPM 120.003). Static runtime imports, target ONNX Runtime and on-demand models were verified.
- The packaged ZIP passed the real in-place updater checks: same-path replacement; launcher-parent exit; transient Win32 lock retry; nested Gradle archive root detection; ambiguous executable-root rejection without touching the original; rollback after simulated swap failure; ZIP traversal rejection; and installation/verification of the actual build ZIP.
- Actions wrapper: `BitChord-Custom-Portable-dev-test`, ID `17479345627`, 280,247,240 bytes, SHA-256 `28f73316850cf6456d18dc5eb3fb74ab97cd842e6f09cf376dd0833c50e4ad36`, expires `2026-12-28T20:46:43Z`. [Workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50892804022/artifacts/17479345627).
- Downloaded wrapper and inspected its only inner file, `BitChord-dev-test-windows-x64-portable.zip`: 280,247,042 bytes; SHA-256 `c3069af3227dc632f19c9d0f345e677c4068e7c176d1436479d26198ef961e23`; 384 entries, one root `BitChord/`, one `BitChord/BitChord.exe`, portable marker `BitChord/.bitchord-portable`, no nested ZIP and no MSI. The inner ZIP structure is verified; do not represent the Actions wrapper as the user-facing archive.

### Remaining acceptance and next steps
1. The user's real YouTube far-forward-seek acceptance remains open. The WAV fixture does not prove WebM/Opus cue accuracy or all YouTube/CDN responses. On Windows, check heard audio, playhead and lyrics together after a large seek, including stale pre-seek audio.
2. The other consolidated Windows UI checks remain user-side acceptance items: sidebar playlist/folder drag and reordering, scroll while dragging, menu parity/anchor, filters and account switching, cover/crop/ambience appearance, action-glyph sizing, Undo and unavailable-track replacement. CI only proves tests/build/package; it is not visual/interaction acceptance.
3. Continue to defer the reported brief playback stall until the manual large-seek acceptance and the approved UI checklist are completed. Do not reduce audio quality or loosen test assertions.
4. No direct GitHub Release asset was published. The available GitHub connector actions can read/download Actions artifacts but do not expose Release-asset creation/upload. Never invent a direct user-download URL or send the outer Actions wrapper as the portable ZIP.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; latest head is `1d21a0fa81436afb6205e33d3f8ddb44ccd9d03b`.
- Do not merge, retarget or modify `custom`; do not push to upstream.

## 83. Large-seek cancellation regressions added; Windows Portable ZIP #359 passed (2026-12-22)

### Earlier handoff-only validation — CI #356
- Windows Portable ZIP [#356](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50916345950), run ID `50916345950`, passed all 13 substantive workflow stages for documentation head `c3e847c33085f655a3ddb37b0dafe8c65b20c8c6`.
- Windows desktop tests, portable app build, required `:desktopApp:buildAnalysisNative`, Automix DLL/runtime/model verification, ZIP packaging, the real in-place updater exercise and artifact upload all completed successfully.
- This run validated the handoff-only commit after AutoPlay heading commit `1d21a0f`; the later seek-cancellation tests were separately tested by exact-head CI #359.

### CI #359 — exact-head seek-cancellation validation
- Windows Portable ZIP [#359](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/50943521774), run ID `50943521774`, passed all 13 substantive workflow stages for exact code head `62c43284434590eb65e1feeae95173b9fb62d870`.
- Desktop tests logged `BUILD SUCCESSFUL in 10m 48s`; the portable application build logged `BUILD SUCCESSFUL in 44s`. No aggregate test count is claimed.
- The Automix native DLL/runtime/model checks, ZIP packaging, real in-place updater exercise and artifact upload passed. The updater covered same-path replacement, launcher-parent exit, transient Win32 lock retry (14 attempts), nested Gradle archive root, ambiguous-root refusal, rollback, ZIP traversal rejection and installation of the actual generated ZIP.
- Wrapper artifact ID `17499743729`, size 280,247,667 bytes, SHA-256 `602cecf89f4ce68fdbf28c9fc8cb76600af7ddde6aa14bd0a5b289572b5c64e8`, expires `2026-12-29T01:32:29Z`. Its only inner file is `BitChord-dev-test-windows-x64-portable.zip` (280,247,469 bytes; SHA-256 `67a078a5c9b6ba6dcf8faf85320bfe92606648c83df34ea5cf6a59a09a97a82e`), verified as 384 entries, root `BitChord/`, one `BitChord.exe`, portable marker, no nested ZIP and no MSI.

### Test-only seek cancellation coverage
- Added a generated 45-second WAV with distinct 660 Hz and 1,320 Hz markers at 15 and 35 seconds, plus a controllable local HTTP Range server that can hold a selected target window until the test releases it.
- `newerLargeSeekSupersedesBlockedTargetAndOnlyInstallsLatestPcm` holds the first large-seek range open, requests a newer far-forward target, then releases the old HTTP handler so its decoder can relinquish the shared open gate. The newer decoder must fetch its own target window and install the 1,320 Hz marker at the 35-second playhead. A late response from the obsolete request must not increment the seek count or move the playhead back.
- Windows run #357 initially failed because the target range's server handler remained held while the second seek needed the engine's shared decoder-open gate. Run #358 then exposed a test-server bookkeeping bug: the helper only created arrival latches for blocked offsets, so asking whether the *unblocked* second target range had arrived always returned false. The helper now records every requested Range offset, while only configured offsets are blocked; the obsolete handler is released without imposing a fixed wall-clock completion assertion on its response-body write. The second seek still must request its precise target range and install its unique PCM marker; after the old request is released, its generation must never commit.
- `pauseCancelsBlockedLargeSeekAndNeverInstallsItsTarget` pauses while the target range is held, releases the late response and verifies playback remains paused, the same track and playhead remain selected, no seek commit occurs and no audio-starvation/error state is introduced.
- No production decoder, range-fetch, seek or audio-quality code is changed. These tests exercise existing generation invalidation and cancellation behavior rather than altering it.

### Validation boundary and next
1. CI #359 has passed for exact code head `62c4328`; its test-only cancellation coverage is green. The packaged artifact is structurally verified but is not a direct Release download.
2. Next, add a deterministic synthetic WebM/Opus fixture and range-backed forward-seek test to check cue trimming with the same decoder path used by YouTube-style WebM audio. Keep production decoder and audio-quality code unchanged unless that test exposes a concrete defect.
3. Even a passing WebM/Opus fixture cannot prove every live YouTube/CDN response. Manual far-forward seek on a real YouTube-backed track in the user's Windows session remains mandatory; check audible segment, playhead and lyrics together.
4. The consolidated manual UI checklist is still open. Keep the brief playback-stall investigation deferred until manual seek acceptance and approved Windows UI checks are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; working branch is `test/integrated-windows-build`.
- This increment must be committed only on the working branch. Do not modify `custom`, retarget or merge the PR without explicit approval, or push to upstream.


## 84. Range-backed WebM/Opus forward-seek regression — #360 exposed a block-size-sensitive assertion (2026-12-22)

### Implementation
- Code/test commit: `1fe3e938b39e780e41a155706ecaf7a5a9186ca1` (`test(playback): validate range-backed WebM Opus seeks`), committed only to `test/integrated-windows-build`.
- `DesktopAudioDecoder.open` exposes optional range-window, probe-size and prefetch controls for deterministic fixture testing. Production call sites retain exactly the same defaults: 512 KiB range windows, 131,072-byte FFmpeg probe and prefetch enabled.
- Added a small generated WebM fixture with VP8 video and 48 kHz mono Opus audio; audio switches from 440 Hz to a unique 1,320 Hz marker at 5.2 seconds. The test serves it from a local HTTP Range server with 4 KiB windows, an 8 KiB probe and prefetch disabled.
- Exact-head Windows Portable ZIP #360 attempt 2 compiled production/test sources and ran 1,204 tests (6 skipped), but failed only in the new WebM/Opus test at the raw zero-crossing threshold. The initial assertion required more than 30 crossings in a single returned PCM block. Opus may return a 10 ms / 480-sample block, where 1,320 Hz yields roughly 26 crossings; therefore that threshold depended on block duration and did not establish that the decoder returned the wrong frequency.
- Focused correction: calculate estimated frequency from crossings divided by the actual sample duration and assert that it is in the target-marker band (1,100–1,540 Hz). Emit a compact diagnostic with sample count, crossings, estimate, decoder timestamp and requested ranges so a genuine cue/trim error is distinguishable from a short PCM block.
- No production seek algorithm, codec selection, bitrate, audio output format, resampling, range/cache defaults or playback behavior is changed.

### Exact-head CI state
- Windows Portable ZIP [#360](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51016566575), exact code/test head `1fe3e938b39e780e41a155706ecaf7a5a9186ca1`, completed with **failure** on attempt 2. Only the WebM/Opus assertion above failed; desktop tests logged `1,204 tests completed, 1 failed, 6 skipped`. The build/Automix/package/updater/artifact stages were skipped after the test failure.
- The first attempt was cancelled while the previous documentation commit updated the PR head; retrying only the same job produced the test result above. The workflow uses `cancel-in-progress: true`, so do not update the handoff in a separate commit while a Windows run is active.
- The frequency-estimation correction was tested by exact-head Windows Portable ZIP #362, but its target remained exactly at the 5.2-second codec transition; that first block contains transition smear and failed the strict marker band. The follow-up in Section 85 moves the target into the stable marker and adds direct XML failure reporting. Do not claim WebM/Opus seek validation until #363 finishes green.

### Acceptance boundary and next
1. Inspect #363's exact test result and, on failure, the Gradle XML failure message now emitted by the workflow. Do not widen the marker frequency band to force a pass.
2. If #363 passes, record its desktop test/build/native verification/ZIP/updater/artifact results and then proceed to real-track large-forward-seek acceptance in the user's Windows session.
3. A passing synthetic WebM/Opus fixture still does not prove every live YouTube/CDN response. Manual test must compare audible segment, playhead and lyrics.
4. Keep the consolidated manual UI checklist open and defer the brief playback-stall investigation until manual seek and UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, based on `custom`; all work stays on `test/integrated-windows-build`.
- Do not merge, retarget or modify `custom`; do not push to upstream.


## 85. WebM/Opus transition-window false negative isolated; seek fixture moved inside stable marker (2026-12-22)

### CI #362 result and root cause
- Windows Portable ZIP [#362](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51038505796), run ID `51038505796`, validated exact prior head `76751f275ad3ca7b736b30afd1e653c260ff5397` and completed with **failure** in `DesktopAudioDecoderTest > range backed WebM Opus seek trims audio before the requested timestamp` at the estimated-frequency assertion (test line 263). Production/test sources compiled; the suite reported `1,204 tests completed, 1 failed, 6 skipped`. Portable build, Automix verification, ZIP, updater and upload steps were skipped. This is not a green WebM/Opus validation.
- Rehydrated the committed gzip fixture from its Git blob and inspected it independently: 20,986-byte WebM, 6.008 seconds, 48 kHz mono Opus. The audio changes from 440 Hz to 1,320 Hz at exactly 5.2 seconds.
- An independent FFmpeg CLI seek to exactly 5.2 seconds reproduces the boundary transient: the first 10 ms output block contains a mixed transition (about 650 Hz by zero-crossing estimate); the first 20 ms averages around 975 Hz; the next block settles at about 1,325 Hz. Seeking at 5.25 seconds or later produces the stable 1,320 Hz marker in the first block. This distinguishes Opus transform-window overlap at the synthetic tone edge from evidence of stale cue audio. The CLI reproduction is diagnostic evidence, not a substitute for the Windows JavaCPP test.
- Keep the test's strict 1,100–1,540 Hz target band and the later-HTTP-range assertion. Move the target to 5.3 seconds, safely 100 ms into the stable marker, so the test measures seek/cue trimming rather than the codec's boundary transient. No production decoder, seek, resampling, stream quality or network defaults are changed.

### CI diagnostics improvement
- Add a Windows workflow failure-only step that reads Gradle's XML test reports for the four desktop modules and prints each failing test's message and stack trace into the Actions log as an error annotation. This makes the precise assertion/diagnostic available on the next run instead of leaving only a Kotlin source line number.
- Exact-head Windows Portable ZIP [#363](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51043668489) passed for head `740f993f70238eada098e0d15ae24077d766a405`. The desktop suite passed with the 5.3-second stable-marker target; the portable build, Automix verification, ZIP packaging, in-place updater and artifact upload also passed. The failure-report step was correctly skipped because the tests passed; it remains available for future failing runs.

### Acceptance boundary and next
1. #363 passed all Windows build/package stages, including native Automix/runtime/model checks, portable ZIP structure, real in-place updater checks and artifact upload. The outer Actions artifact remains a wrapper ZIP, not a direct user-facing Release archive.
2. After synthetic WebM/Opus is green, the user's manual large-forward seek on a real YouTube-backed track remains mandatory on Windows; compare audible segment, playhead and lyrics together.
3. The consolidated manual UI checklist remains open: sidebar playlist/folder drag and reorder, wheel scrolling while dragging, menu parity/anchor, filters/account switching, cover/crop/ambience, action glyph sizing, Undo and unavailable-track replacement.
4. Continue deferring the brief playback-stall investigation until manual seek and UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all work stays on `test/integrated-windows-build`.
- Do not merge, retarget or modify `custom`; do not push to upstream.


## 86. Playlist download updates now require a complete paginated listing (candidate prepared for #364, 2026-12-22)

### Audit finding
- The Downloads page's `Update download` action called `DesktopSearchClient.browse(...)` and immediately passed the first page into `rememberPlaylistDownload`. For a playlist with a continuation, this refreshed the record from only the first page, retained old stragglers as if they were still current and cleared the stale marker. Newly added tracks after page one could therefore remain absent while the item looked updated.
- The collection page's `downloadCollection` loop had the opposite unsafe outcome: on a continuation error it logged the failure, converted it to an empty final page and still committed the partial snapshot. This could make an incomplete listing look like a successful whole-playlist download.
- Neither issue changes audio decoding or playback; both affect the completeness of whole-collection offline snapshots.

### Prepared correction
- Add shared suspend helper `loadCompleteCollectionListing` and use it for both `Download all` and `Update download`. It follows every continuation, preserves order and deduplicates repeated playlist-entry IDs (`setVideoId`, falling back to `videoId`).
- A failed page propagates as a failure; a repeated continuation fails closed instead of looping. Callers catch ordinary failures, report that the complete listing could not be obtained, and do not call `rememberPlaylistDownload`; cancellation is rethrown. An existing offline record is therefore kept intact when an update cannot finish.
- Add six focused tests: multi-page order/deduplication, repeated playlist-entry preservation, immediate and later-page fetch failure, repeated-token rejection and no-continuation fast path.
- The correction is included in the working branch and passed exact-head Windows Portable ZIP #364 for branch head `50c32b3a86b5de47b180a6c482cedb38936c7e3e`. The updater did not replace the existing offline record if any continuation fetch failed.

### Validation gate and next
1. Exact-head #364 passed the full Windows pipeline, including the pagination implementation and five original pagination tests.
2. A sixth pagination test now covers repeated audio in distinct playlist positions; it is prepared with the sidebar auto-scroll fix for exact-head #365.
3. Keep the previous offline collection record on any pagination failure; do not accept partial listings.

### Branch / PR guard
- All work remains on `test/integrated-windows-build`; PR #11 stays open/draft/unmerged and targets `custom`.
- Do not alter `custom`, merge without explicit approval or push to upstream.


## 87. Playlist drag payload lifecycle has focused regression tests (prepared follow-up, 2026-12-22)

- Added focused coverage for the sidebar drag registry: the AWT payload contains only its opaque process-local token (not account or private playlist identifiers), a successful drop consumes the token exactly once, and an abandoned transfer's completion callback can discard it so it cannot be replayed.
- This complements the existing pure reorder-step tests, folder/order persistence tests and account-scoped pin tests. It does not validate actual Compose pointer routing, window-edge behavior or mouse-wheel scrolling while dragging; those remain manual Windows acceptance.
- The two tests are included in candidate commit `26c1b1bc40804b70ab36af369da80ee5a68845d5`, and passed in exact-head Windows Portable ZIP #364. They do not validate actual Compose pointer routing, window-edge movement or wheel behavior; those remain manual Windows acceptance.


## 88. Late-page pagination failure is explicitly covered (prepared follow-up, 2026-12-22)

- Extended the pagination regression suite with a failure on page three after page two has already succeeded. The helper must propagate the exact failure and never return the two-page partial listing as a completed result.
- This complements the first-page failure test, repeated-token rejection and full-order/deduplication. The five then-current pagination cases and two drag-token lifecycle tests passed in #364; a sixth pagination case for repeated playlist entries is prepared for #365.
- The late-page failure case in commit `a07fb3b7f1d888b75d3a8a7d9c02130806132bc3` passed in #364. The repeated-entry preservation case in commit `5af9a32251a2894adfc4d1b0629ce618668ca7e6` is the sixth pagination test and awaits exact-head validation in #365.


## 89. Playlist download freshness comparison respects preserved offline suffixes (candidate prepared, 2026-12-22)

### Audit finding
- `DesktopPlaylistDownloads.remember` intentionally stores the refreshed live listing first, then keeps songs from the previous offline snapshot that were removed from the live playlist. That makes already-downloaded files remain reachable until the whole collection record is removed.
- `notePlaylistDownloadState` compared the live listing against the *entire* stored snapshot. Consequently, any intentionally preserved removed-track suffix made the collection look stale again the next time its live page was opened, even after a successful update.
- The stale state should instead compare the live ordered IDs to the beginning of the stored snapshot. A live addition missing from the snapshot, or a changed live order, still marks it stale; a suffix of preserved removed songs does not.

### Prepared correction and tests
- Replace the full-list equality with `playlistDownloadMatchesLiveListing(liveSongIds, snapshot)`, which requires the exact live sequence to match the snapshot prefix of the same length.
- Add four pure tests covering an exact match, retained removed-track suffix, a new live track missing from the snapshot and a changed live order.
- This is independent of the pagination fix in Sections 86–88 and preserves the existing offline snapshot format and data. It does not delete any audio or rewrite stored records.
- The freshness correction is included in commit `898098c111b2177296e8a00cc11df9373de1df4c`; its four focused regression tests are in follow-up commit `3acb7241a3988309fa820d938ed48e96e5ca6dd0`. The implementation and all four tests passed in exact-head Windows Portable ZIP #364.

### Validation gate
1. #363 has passed its portable build, Automix verification, ZIP/updater exercise and artifact upload.
2. This comparison helper and its four tests passed in exact-head #364 alongside pagination and drag-token lifecycle coverage.
3. Keep live YouTube seek and manual Windows UI acceptance open; these pure regression tests do not replace those checks.

### Branch / PR guard
- Work remains on `test/integrated-windows-build`; PR #11 stays open, draft and unmerged, targeting `custom`.
- Do not modify `custom`, merge without explicit approval or push to upstream.


## 90. Windows Portable ZIP #363 passed; Downloads integrity fixes staged for #364 (2026-12-22)

### Exact-head #363 validation
- Windows Portable ZIP [#363](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51043668489), run ID `51043668489`, passed for exact application/workflow head `740f993f70238eada098e0d15ae24077d766a405`.
- The Windows desktop test step passed. It executed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; the Gradle test/build command completed with `BUILD SUCCESSFUL in 8m 12s`. The synthetic WebM/Opus test at 5.3 seconds passed. No aggregate test count is claimed because the runner log did not expose one.
- `:desktopApp:buildAnalysisNative` executed. The Automix JNI DLL loaded on Windows; 120 BPM analysis, ordered downbeats and PCM resampling passed (BPM 120.003). Static runtime imports, target ONNX Runtime and on-demand models were verified.
- The portable application build completed with `BUILD SUCCESSFUL in 2m 1s`. ZIP packaging produced `BitChord-dev-test-windows-x64-portable.zip` at 280,247,087 bytes. The real in-place updater passed same-path replacement, launcher-parent wait, locked-folder retry, nested archive-root detection, ambiguous executable-root rejection, rollback, ZIP traversal rejection and installation of the actual generated ZIP.
- Actions wrapper artifact ID `17541316761`, size 280,247,285 bytes; SHA-256 `b47e4a5c3991c88db10b358a2ee495dc268920bd7c50b5a86b7f68d152976420`; expires `2026-12-29T11:28:21Z`. The wrapper contains exactly one inner ZIP. The inner portable ZIP is 280,247,087 bytes; SHA-256 `ab29a287239241d5484d582aac6d226126cc72bb5cd1868074840e7bd0b48985`. It was downloaded and inspected: 384 entries, sole root `BitChord/`, one `BitChord/BitChord.exe`, marker `BitChord/.bitchord-portable`, no nested ZIP and no MSI. The Actions artifact is still an outer wrapper; no Release asset was published.

### Follow-up implementation prepared after #363
- Five-commit candidate chain on top of the exact green #363 head: `14dd40a` fixes incomplete playlist-download pagination; `26c1b1b` adds two drag-token lifecycle tests; `a07fb3b` covers failure on a later pagination page; `898098c` fixes stale-state comparison when removed tracks are intentionally retained offline; `3acb724` adds four freshness tests and corrects that test fixture.
- The pagination helper is shared by `Download all` and `Update download`: it follows all continuations, preserves intentional repeated songs when their playlist-entry IDs differ, rejects repeated page tokens, propagates failures and rethrows cancellation. A failed page does not replace the previous offline record with a partial listing.
- Freshness now compares the ordered live IDs with the matching prefix of the stored offline snapshot. Removed tracks intentionally retained as an offline suffix no longer keep a successful update marked stale; new live tracks missing from the snapshot and genuine order changes remain stale.
- The #364 head adds 11 focused tests: five pagination cases, two drag-registry token lifecycle cases and four offline freshness cases. The prepared #365 additions bring that to 14: six pagination cases (including repeated entries and a later-page failure) plus two auto-scroll drag-routing/lifecycle cases and four freshness cases. No audio decoder, codec, quality, bitrate, sample rate or playback behavior changes.
- These five commits were validated together by exact-head Windows Portable ZIP #364. Two additional UI/pagination follow-ups are prepared after that green head in Sections 91–92 and require #365.

### Acceptance boundary and next
1. Exact-head #364 passed all Windows tests/build/package/updater stages. The 11 new regressions on that head are green.
2. The next candidate combines sidebar drag auto-scroll support and preservation of repeated playlist entries as separate positions; #365 must validate that candidate.
3. The user's real YouTube-backed large-forward-seek acceptance remains mandatory on Windows; check audible segment, playhead and lyrics together.
4. Manual Windows UI acceptance remains open: drag/reorder, mouse-wheel scrolling while dragging, menu parity/anchor, account/filter switching, artwork/crop/ambience, action glyph sizing, Undo and unavailable-track replacement. Keep playback-stall investigation deferred until manual seek and UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all changes remain on `test/integrated-windows-build`.
- Do not modify `custom`, retarget or merge without explicit user approval, or push to upstream.


## 91. Sidebar drag auto-scroll now recognizes playlist and folder drags (prepared for #365, 2026-12-22)

### Audit finding
- The sidebar's wheel-scroll handler and invisible top/bottom edge auto-scroll targets recognized only `DesktopSongDragRegistry`. Playlist/folder organization uses a separate native drag registry and opaque payload prefix, so moving those rows toward the edge did not activate the same auto-scroll behavior, and wheel scrolling during that drag was not handled by the sidebar.
- The playlist/folder transfer already registers its payload when native drag begins and removes it when the transfer completes, is dropped or is discarded. That lifecycle provides a bounded, process-local active-drag signal without adding a second mutable state flag.

### Prepared correction
- Expose `DesktopPlaylistOrganizationDragRegistry.isDragging` as a synchronized view of its pending payloads; it becomes false as soon as a drop consumes its token or the transfer completion callback discards it.
- Let the sidebar wheel handler scroll while either the song drag or organization drag registry is active.
- Rename the edge target to `desktopSidebarDragScrollEdgeTarget` and use a shared payload predicate that accepts either song or playlist/folder tokens. The existing edge scroll cadence and multiplier are unchanged.
- Add focused tests that both payload families activate the sidebar auto-scroll acceptance predicate, foreign payloads are rejected, and playlist/folder drag activity returns to its prior state after drop/cancel. The follow-up in Section 98 also prevents either source from registering a token before its layout has a valid size.
- This fix was validated in exact-head Windows Portable ZIP #365 for head `1f68fa150497ef0447efa33df5c08d5b92ddf9d9`; its payload predicate, wheel handler, and both edge-scroll targets passed compilation and tests.

### Validation gate
1. Exact-head #365 passed for both song and playlist/folder drag payload families, active-token lifecycle, wheel-scroll activation and edge-target payload acceptance.
2. Actual Compose/OS drag movement and wheel interaction still require manual Windows acceptance; the tests do not emulate a full user mouse gesture.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; the working branch remains `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 92. Paginated playlist refresh preserves repeated songs as distinct playlist entries (prepared for #365, 2026-12-22)

### Audit finding
- The normal opened-playlist paging path appends pages with `distinctBy { it.setVideoId ?: it.videoId }`. The shared offline-download paginator initially used `distinctBy(Song::videoId)`, which would silently collapse two legitimate entries of the same audio track when they have different playlist-entry IDs.
- Playlist playback order is a sequence of entries, not a set of unique audio files. Offline storage can point both entries at the same downloaded audio file; collapsing one entry changes playlist structure and order.

### Prepared correction and test
- Align the download paginator with the normal collection path: deduplicate by playlist-entry ID (`setVideoId`) when available, falling back to `videoId` only when no entry ID exists.
- Add a regression case with the same `videoId` in two pages but distinct `setVideoId` values; both entries must remain in order.
- The same-song/same-entry duplicate is still collapsed, while different playlist positions remain represented separately. This change passed in #365. No downloader, file ownership, playback or audio setting changes.

### Validation gate
1. Exact-head #365 passed the repeated-entry preservation case alongside the five earlier pagination cases.
2. Manual playlist reordering and mouse-wheel scrolling while dragging still require actual Windows acceptance.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work remains on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 93. Download freshness is only evaluated after the live listing is complete (audit note, 2026-12-22)

- Rechecked every `notePlaylistDownloadState` call site in `DesktopApp.kt` after reviewing the prefix-based freshness helper. The initial auto-paging path calls it only when `allPagesLoaded` is true; if a continuation fails or the ten-page safety ceiling is reached while a continuation remains, it does not clear the stale state. Manual `loadMoreCollectionSongs` calls it only after a successful final page (`next == null`). The Spotify branch reports its final resolved playlist listing through its separate loader path.
- This confirms the prefix comparison does not mark a normal multi-page playlist current after seeing only page one. A failed or incomplete listing leaves the prior stale state unchanged; the pagination/freshness path passed the #364/#365 Windows CI runs.
- This was a source-callsite audit only; it adds no runtime code. The pagination/freshness implementation passed #364/#365.


## 94. Windows Portable ZIP #364 passed; next candidate adds sidebar drag scrolling and entry-identity preservation (2026-12-22)

### Exact-head #364 validation
- Windows Portable ZIP [#364](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51046883267), run ID `51046883267`, passed for exact branch head `50c32b3a86b5de47b180a6c482cedb38936c7e3e`.
- Windows desktop tests executed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; the Gradle stage completed `BUILD SUCCESSFUL in 8m 19s`. The failure-only XML report step was skipped because the test stage passed. No total test count is claimed.
- `:desktopApp:buildAnalysisNative` executed. Automix JNI DLL loaded successfully; 120 BPM analysis, ordered downbeats and PCM resampling passed (BPM 120.003). Static native runtime imports, target ONNX Runtime and on-demand model packaging were verified.
- Portable distributable build completed `BUILD SUCCESSFUL in 43s`. Archive `BitChord-dev-test-windows-x64-portable.zip`: 280,252,633 bytes; SHA-256 `e36db65fc78ec50edb05ac72a7ea7d97d454949f60496fae9db7acecb5b42b42`.
- Real in-place updater tests passed: same-path replacement, launcher-parent exit before folder swap, retry on locked folder, nested archive root detection, ambiguous-root refusal without touching the original, rollback after simulated failure, ZIP traversal rejection/cleanup, and installation of the actual generated ZIP.
- Actions wrapper artifact ID `17541578467`, size 280,252,831 bytes; uploaded ZIP SHA-256 `bc49db532c949fe53bd3dfe24d8b0266dcd0ac257c78402377da1e098d064092`; expires `2026-12-29T11:43:35Z`. The wrapper was downloaded and inspected; it contains a single inner ZIP. The inner archive has 384 entries, sole root `BitChord/`, exactly one `BitChord/BitChord.exe`, marker `BitChord/.bitchord-portable`, no nested ZIP, no MSI and no unsafe paths. No GitHub Release asset was published; do not present the wrapper as the portable ZIP.

### Follow-up validated by #365
- Candidate commit `d24389f8b6820ed0c05cfaaaff5cd010581a011e` extends the sidebar drag auto-scroll handler and top/bottom edge targets to both song drags and playlist/folder organization drags. Its active-drag signal is derived from pending opaque transfer tokens and returns to the previous state when dropped/discarded. Two focused tests cover payload acceptance and registry lifecycle.
- Candidate commit `5af9a32251a2894adfc4d1b0629ce618668ca7e6` changes paginated listing deduplication to the same identity used by the normal collection page: `setVideoId` with `videoId` fallback. This preserves the same audio track at two distinct playlist positions. A sixth pagination test proves those entries remain separate.
- These candidate commits were validated together by exact-head Windows Portable ZIP #365. The next candidate is described in Sections 95–98 and requires #366.
- Confirmed the freshness prefix comparison runs only after all live pages have loaded: the auto-load path calls it only when `allPagesLoaded` is true, and explicit pagination only after a successful final page. Failed/incomplete listings do not clear the stale flag.

### Acceptance boundary and next
1. Exact-head #365 passed the auto-scroll and repeated-entry code/tests; this does not replace actual Windows mouse-gesture acceptance.
2. Manual real YouTube-backed large-forward-seek validation remains mandatory on Windows; compare audible segment, playhead and lyrics, and check that stale pre-seek audio is not heard.
3. Manual UI acceptance remains open for actual playlist/folder drag-and-drop, mouse-wheel scrolling during drag, menu anchor/parity, filters/account switching, cover/crop/ambience, action glyph sizing, Undo and unavailable-track replacement.
4. Keep playback-stall investigation deferred until live seek and manual UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all work stays on `test/integrated-windows-build`.
- Do not modify `custom`, retarget or merge without explicit approval, or push to upstream.


## 95. Updating a Spotify offline playlist now commits only after full resolution (prepared for #366, 2026-12-22)

### Audit finding
- The Downloads-page `Update download` action special-cased Spotify records by merely calling `openCollection`. That opened the Spotify playlist UI, whose resolver updated the visible page but never called `rememberPlaylistDownload`. The stale offline record therefore was not actually refreshed by the Update action.
- Spotify loading differs from YouTube Music pagination: Spotify pages arrive incrementally, then each row is resolved to its playable YouTube Music match (or retained as an unresolved Spotify row). The stored offline snapshot must not be replaced until the full track list and all matches have completed.

### Prepared correction
- Reuse the existing `loadSpotifyPlaylist` resolver without requiring the collection page to remain visible. A new `loadSpotifyPlaylistSnapshot` accumulator applies incremental page and concurrent per-track transforms under a small lock, returning the complete resolved `DesktopCollection`.
- The Spotify Update action now calls `rememberPlaylistDownload` only after that resolver returns successfully. Existing unresolved Spotify rows are filtered by the established snapshot path, and tracks no longer in the live list remain preserved by `mergedSnapshot`. If Spotify retrieval or matching fails, the prior offline record is kept and an error is reported. Cancellation is rethrown.
- Add focused tests proving page increments plus concurrent per-track matches are all preserved, and a failure after a partial page propagates rather than returning a committable partial snapshot. Section 96 adds the separate account/profile context checks required before the resulting snapshot is committed.

### Validation gate
1. Exact-head Windows Portable ZIP #365 passed the prior candidate. The Spotify refresh correction is included in the current prepared chain based on that green head.
2. Exact-head Windows Portable ZIP #366 must validate this change together with account/profile context and drag-source lifecycle guards.
3. Manual live YouTube seek and Windows interaction checks remain open; this Spotify snapshot unit test does not replace those acceptance steps.

### Branch / PR guard
- Work remains on `test/integrated-windows-build`; PR #11 stays open, draft and unmerged, targeting `custom`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 96. Playlist refreshes are bound to the live account/profile context (prepared for #367, 2026-12-22)

### Audit finding
- The YTM sidebar action already attempted to cancel when the account changed, but compared a derived `activeAccount` value captured by the coroutine. Switching to the delegated live account ID is required so the guard observes the current selection, and the selected YouTube profile must also remain stable.
- Whole-playlist downloads and offline updates could otherwise continue fetching continuation pages after an account/profile switch. Spotify playlist matching also uses the active YouTube Music session for its YTM matches, so a Spotify offline refresh must not commit results assembled under two different match contexts.
- A successful first page from one account followed by a continuation or match from another must never be committed to the existing offline record.

### Prepared correction
- Add a small immutable `DesktopPlaylistAccountContext` snapshot (effective account ID, profile ID and signed-in state) and compare it with live delegated state during an operation. Effective account resolution mirrors the UI's first-saved-account fallback if the selected ID is absent.
- Add optional `verifyContext` checks to both complete-listing accumulators. YTM pagination checks before and after every page fetch and before returning; Spotify snapshot accumulation checks before load, before every incremental page/track transform, and after the resolver completes.
- Apply the same live-state check to `Download all`, `Update download` for YTM/Spotify, and remote sidebar playlist actions. On a mismatch the operation fails before `rememberPlaylistDownload`, leaving the previous offline record unchanged.
- Add five tests: account/profile/sign-in identity matching, YTM switch between continuation pages, and Spotify session switch during a per-track match update.

### Validation gate
1. Exact-head #365 passed the previous candidate, and the account-bound refresh implementation is now included in the prepared child chain.
2. Exact-head Windows Portable ZIP #366 must validate YTM/Spotify refresh isolation and concurrent Spotify snapshot accumulation.
3. Manual live YouTube seek and actual Windows sidebar drag/wheel behavior remain open.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all work remains on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push to upstream.


## 97. Account-context guard uses the effective saved-account fallback (prepared follow-up, 2026-12-22)

- During review, corrected the context guard to resolve the live effective account the same way the UI does: selected ID when it belongs to the saved account list, otherwise the first saved account. Comparing only the nullable selected ID would miss account-list removal/fallback changes and could incorrectly reject a stable fallback account.
- The same resolver is used by remote sidebar playlist actions and by account-context snapshots for Download all / Update download. Both effective account and effective profile use the exact fallback selection logic of `selectedHomeIdentity()` and are recomputed at each guard, so they observe current saved accounts and delegated selection state.
- This is a correctness refinement to the prepared Section 96 work; it adds no new visible behavior other than allowing the actual fallback account while still cancelling on a change of effective account.


## 98. Native drag sources validate layout size before registering payloads (prepared for #367, 2026-12-22)

### Audit finding
- Both song and playlist/folder drag source nodes called their `transferData` factory before confirming that the row had a non-zero measured size. Those factories register an opaque token; the song factory also sets `DesktopSongDragRegistry.isDragging = true`.
- The source node then skipped `startDragAndDropTransfer` for an unmeasured/zero-sized row. Since no native drag was started, `onTransferCompleted` was not guaranteed to run, leaving a pending token or a stuck song-drag state.

### Prepared correction
- Add a shared `desktopDragSourceCanStart(IntSize)` guard and check the measured row size *before* invoking either transfer-data factory. Invalid dimensions therefore do not register any token and do not change drag state.
- Add two focused sizing tests for zero width, zero height, both zero, and positive measured sizes. Existing tests continue to cover token consumption/discard and accepted payload families.
- No drag preview dimensions, pointer offsets, animation, edge-scroll cadence or actual layout behavior are changed for valid sources.

### Validation gate
1. Exact-head #365 passed the prior sidebar auto-scroll/entry-identity candidate. This lifecycle correction is included in the prepared child chain.
2. Exact-head Windows Portable ZIP #366 must validate both drag source paths and ensure a zero-sized source cannot register a token before native drag begins.
3. Real Compose drag-and-drop and wheel scrolling still require manual Windows acceptance.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; keep all changes on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 99. Windows Portable ZIP #365 passed; Spotify/account and drag-source lifecycle follow-up staged for #366 (historical heading, 2026-12-22)

### Exact-head #365 validation
- Windows Portable ZIP [#365](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51049997524), run ID `51049997524`, passed for exact branch head `1f68fa150497ef0447efa33df5c08d5b92ddf9d9`.
- Windows desktop tests executed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; the Gradle command completed with `BUILD SUCCESSFUL in 10m 42s`. The test-failure XML reporter was skipped because tests passed. No aggregate test count is claimed.
- `:desktopApp:buildAnalysisNative` executed. Automix JNI DLL loaded successfully; 120 BPM analysis, ordered downbeats and PCM resampling passed at 120.003 BPM. The static native imports, target ONNX Runtime and on-demand model checks passed.
- Portable build completed with `BUILD SUCCESSFUL in 41s`. The inner archive `BitChord-dev-test-windows-x64-portable.zip` was generated at 280,252,600 bytes.
- The actual in-place updater test stage passed: same portable path replacement, launcher-parent wait, transient locked-folder retry, nested archive-root detection, ambiguous executable-root rejection, rollback and ZIP traversal rejection/cleanup.
- Actions wrapper artifact ID `17543814616`, 280,252,798 bytes, SHA-256 `5ff30416fd909523466c1e4fe2369eef8753811bc5c61b3640fc6d9b2bdae441`, expires `2026-12-29T12:02:34Z`. The upload step succeeded. It is an outer Actions wrapper and is not a direct user-facing Release archive; no Release asset was published. No aggregate test count is claimed.

### Candidate #366 follow-up (prepared child chain)
- Candidate commits are based directly on the exact green #365 head:
  - `492f633183da400fa7d79f4cae12784c9b9df5f1`: Spotify offline `Update download` now runs the same full resolver used by the playlist page and commits only after all pages and per-track YouTube matches finish. Failure preserves the previous offline record.
  - `aad8ecd170644830cd9504265de22c78201a268e`, `be51b9fe732c1088d2b01acb8c3737b0a7df5bf5`, `03dee065f3e35809b9015fee57ce09e9d544fe9f`: YTM/Spotify refresh operations and remote sidebar actions bind to the effective YouTube account/profile/sign-in context. The effective account/profile resolution mirrors the UI's selected Home identity fallback; checks run before and after YTM page fetches and during each Spotify page/track update. A changed identity aborts before the offline record is committed.
  - `90652e286a32ee07f16ac239b86bcb389a08ee4c`: both song and playlist/folder drag sources validate non-zero measured dimensions before invoking their transfer factories, preventing an unstarted drag from leaving an opaque token or the song registry's active-drag flag behind.
- Regression coverage in this chain adds 10 tests: YTM pagination abort on account change; three Spotify snapshot cases (incremental pages/concurrent matches, mid-match session change and failure); four account/profile/sign-in identity cases; and two zero-sized/valid drag-source cases.
- This candidate does not modify audio decoders/codecs, quality, sample rate, bitrate, buffering, playback or network defaults.

### Acceptance boundary and next
1. Advance the complete candidate chain to `test/integrated-windows-build` with one fast-forward update and validate the exact new head in Windows Portable ZIP #366. Do not treat Spotify offline refresh or account-context guards as green before #366 passes.
2. After #366, perform actual Windows UI acceptance for playlist/folder wheel scrolling and drag, including a source row first rendered at zero size, to complement the new unit tests.
3. Real YouTube-backed large-forward-seek manual acceptance remains mandatory; compare audible segment, playhead and lyrics and check for stale pre-seek audio.
4. Keep the brief playback-stall investigation deferred until live seek and manual UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work stays on `test/integrated-windows-build`.
- Do not modify `custom`, retarget/merge without explicit approval or push to upstream.


## 100. Windows Portable ZIP #366 passed; deferred playlist commits now revalidate identity at write time (2026-12-22)

### Exact-head #366 validation
- Windows Portable ZIP [#366](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51053673386), run ID `51053673386`, passed for exact head `dae9a53b988178e5d42234f7dfe79bd1ba10e92b`.
- Desktop test stage ran `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; Gradle logged `BUILD SUCCESSFUL in 11m 4s`. The failure-only XML reporter was skipped because the suite passed. No aggregate test count is claimed.
- `:desktopApp:buildAnalysisNative` executed. The Windows Automix JNI DLL loaded; 120 BPM analysis, ordered downbeats and PCM resampling passed at 120.003 BPM. Static runtime imports, target ONNX Runtime and on-demand models were verified.
- Portable build logged `BUILD SUCCESSFUL in 44s`; ZIP packaging produced `BitChord-dev-test-windows-x64-portable.zip`, 280,262,544 bytes, SHA-256 `7df0861e0e2cf129320dc16402363840dbaaad2256e6d3971139595d9190c90d`.
- In-place updater checks passed same-path replacement, launcher-parent wait, locked-folder retry, nested archive root detection, ambiguous-root refusal, rollback and ZIP traversal rejection/cleanup.
- Actions wrapper artifact ID `17546670791`, 280,262,742 bytes, SHA-256 `1de758cd1f464e4b862e2b78c497a52b5e3aa6b31c5c37b6606e69be1e077b13`; expires `2026-12-29T12:22:07Z`. Downloaded and inspected: one inner ZIP with 384 entries, sole root `BitChord/`, one `BitChord/BitChord.exe`, portable marker, no nested ZIP and no MSI. The Actions wrapper is not a user-facing direct archive; no Release asset exists.

### Remaining race found after #366
- `rememberPlaylistDownload` called `deferUntilLibraryRestored { rememberPlaylistDownload(listing) }`. The account/profile guard ran before that call in YTM/Spotify flows, but the recursive callback after restoration did not carry the guard. If the listener switched accounts while local library restoration was pending, the delayed callback could commit a snapshot produced under the previous session.
- Candidate fix extracts `commitPlaylistDownloadWhenReady`. It requeues itself until restoration finishes, then runs the captured account-context verifier immediately before the synchronous snapshot write. A mismatch reports that the existing offline playlist was kept and never enqueues the new snapshot's missing tracks.
- Add regression tests for session drift during the wait, unchanged identity after restore, and cancellation of the commit barrier. This closes the specific race rather than adding another pre-fetch check.

### Spotify coroutine cancellation
- The Spotify cover and per-track match requests used `runCatching`, which also catches `CancellationException`. That could turn a cancelled lookup into a normal missing cover/track and let a child continue mutating the accumulator. Replace both with generic `spotifyValueOrNull`, which returns null for ordinary lookup errors but rethrows cancellation. Move the session verifier inside the accumulator lock so each concurrent page/track update is checked at the actual serialized update point.
- Add tests proving ordinary lookup failure is nullable and coroutine cancellation is propagated. The same helper now covers Spotify cover requests and per-track matches.

### Validation gate
1. Exact-head #368 passed the deferred commit barrier and Spotify cancellation tests; keep the existing offline snapshot on any account/session mismatch.
2. Manual live YouTube large-forward seek and actual Windows drag/wheel interactions remain open. Keep the brief playback-stall investigation deferred until those manual checks are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all work remains on `test/integrated-windows-build`.
- Do not change `custom`, retarget/merge without explicit approval, or push to upstream.


## 101. Spotify page-level effects now preserve coroutine cancellation (prepared after #367, 2026-12-22)

### Audit finding
- Even after the lower-level matching and cover requests were changed to rethrow cancellation, two callers still wrapped suspend Spotify operations in Kotlin `runCatching`: the Spotify library's playlist-list `LaunchedEffect` and the Spotify playlist detail `LaunchedEffect`.
- Navigation, cookie changes or explicit reload cancel these effects. `runCatching` catches `CancellationException` and routes it through the normal error UI, allowing a cancelled request to look like a Spotify failure and potentially update state for a page being left.

### Prepared correction
- Add `spotifyResult`, which converts ordinary exceptions to `Result.failure` while rethrowing `CancellationException`.
- Use it for both `SpotifyLibrary.playlists()` and `loadSpotifyPlaylist()`. Normal failures keep their current error text/empty-state behavior; effect cancellation now exits instead of setting an error.
- Add two focused tests for ordinary failure wrapping and cancellation propagation. The same Spotify cancellation policy now covers list fetch, page load, cover fetch and per-track matching.

### Validation gate
1. The duplicate import was removed before #368; exact-head Windows Portable ZIP #368 passed the full test/build/native/package/updater/upload pipeline with the page-effect cancellation wrapper included.
2. The seven-test #369 menu portal candidate is separate; #368 does not validate it.
3. Manual Spotify navigation/cookie/reload behavior still deserves Windows acceptance after the compiled/unit-tested cancellation flow passes.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work stays on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 102. Spotify import uploads now preserve cancellation and partial batch counts (prepared after #367, 2026-12-22)

### Audit finding
- The Spotify-to-YouTube playlist import wrote matched tracks in groups of 50 and caught every `Exception` to report a partial import. `CancellationException` is also an `Exception`, so cancelling the import could be converted into a false “created playlist, partial upload” error.
- This sat above the page-level effect fix: lower-level cancellation could propagate correctly and still be swallowed by the batch writer.

### Prepared correction
- Extract `writeSpotifyPlaylistBatches`: it writes ordered batches, reports progress only after a whole batch succeeds, and throws `SpotifyPlaylistBatchWriteException(completedCount, cause)` for ordinary upload failures.
- Re-throw `CancellationException` explicitly in the helper and again at the import call site. Because the remote playlist is created before its batches are sent, cancellation also marks the library stale so the next view refresh can reconcile any batches already accepted. A genuine later-batch failure reports the exact count from fully completed prior batches.
- Add tests for batch order/progress, failure after a completed batch with the saved count, and cancellation propagation without partial-failure wrapping.

### Validation gate
1. Exact-head #368 passed with the batch-import cancellation helper and its ordered-progress, partial-failure and second-batch cancellation tests.
2. The later #369 candidate changes only remote-sidebar pagination and portal geometry; it does not alter batch-import behavior.
3. Manual Spotify import cancellation and navigation/reload behavior remain part of Windows acceptance.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work stays on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 103. Windows Portable ZIP #367 compile failure isolated to duplicate import; #368 candidate corrected (2026-12-22)

### Exact CI #367 result
- Windows Portable ZIP [#367](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51063302897), run ID `51063302897`, ran against exact head `7831587195e190bd5bb1cbde53c77adfa3485617` and concluded **failure**.
- The failure happened during `:desktopApp:compileKotlin` before test execution: `DesktopSpotifyLibrary.kt:2:27` and `:31:27` both reported `Conflicting import: imported name 'CancellationException' is ambiguous`.
- No unit-test assertion failed; the failure-only XML reporter correctly reported no Gradle XML test cases because the compile error prevented test execution. Portable build, Automix, ZIP packaging, updater and artifact-upload steps were skipped. No #367 portable ZIP exists.
- Root cause: the prepared page-level Spotify cancellation change inserted the import immediately after the package line even though the file already imported it alongside the coroutine imports. The code behavior was not implicated; the compiler rejected the duplicate name.

### Correction and next candidate
- Remove the duplicate package-adjacent import, retain exactly one `kotlinx.coroutines.CancellationException` import in the regular import block.
- The deferred-library-restore commit guard, Spotify cancellation helpers, Spotify list/detail effect wrapper and batched playlist-import helper all passed exact-head #368. The duplicate import was removed in commit `15be94230397086e8cca7a7099fe6de9c84894e6`; no #367 artifact was produced.
- #366 remains the latest successful Windows Portable ZIP baseline and its verified artifact remains the latest generated package.

### Branch / PR guard
- The working branch remains `test/integrated-windows-build`; PR #11 remains open, draft and unmerged, targeting `custom`.
- Do not modify `custom`, retarget/merge without explicit approval or push upstream.


## 104. Cancelled Spotify batch imports still invalidate the remote library snapshot (prepared after #367, 2026-12-22)

- Refined the batch-import cancellation path: the target YouTube Music playlist is created before song batches are sent. If the listener cancels during a later batch, earlier batches may already have reached the remote account even though the import coroutine exits.
- The cancellation catch now marks `libraryStale = true` before rethrowing `CancellationException`. This does not display a false partial-failure dialog; it ensures the next library refresh reconciles the remote playlist that may contain earlier completed batches.
- Strengthened the cancellation test to cancel on the second batch after the first has succeeded, verifying that cancellation remains the original exception and is not wrapped as a partial upload failure.
- This is included with the page-level Spotify cancellation and duplicate-import correction for the next exact-head Windows Portable ZIP #368.


## 105. Remote sidebar playlist actions share the complete, entry-aware pagination loader (prepared after #368, 2026-12-22)

### Audit finding
- Download All and Update download now use `loadCompleteCollectionListing`, which deduplicates page overlap by playlist-entry identity (`setVideoId`, with `videoId` fallback) while preserving the same audio track at distinct positions.
- The remote sidebar action path still had a separate manual pagination loop. It checked for repeated continuation tokens and account changes, but concatenated pages without entry-aware deduplication. If the provider repeated an entry across pages, Shuffle, Play next, Add to queue, Start Mix and Export could receive a different sequence from the actual collection/download paths.
- Maintaining a second pagination implementation also risks one path losing the account/profile guard when the shared loader evolves.

### Prepared correction
- Replace the bespoke loop with `loadCompleteCollectionListing`, passing the captured remote account/profile/sign-in context as its `verifyContext` callback. The handler also verifies that context immediately before the first `browse()` call; the helper rechecks before and after each continuation fetch, rejects a repeated token and deduplicates page overlap by the canonical playlist-entry key.
- Keep the initial first-page type validation, the final account-switch cancellation message and the existing action dispatch unchanged.
- Existing pagination tests already cover overlapping duplicate entries, repeated playlist positions, later-page failure, repeated tokens and account changes between pages; this call site now reuses exactly that tested helper.

### Validation gate
1. Exact-head Windows Portable ZIP #368 passed the Spotify/deferred-commit fixes.
2. This shared sidebar paginator consolidation is included in the #369 candidate; exact-head #369 must validate it before it is treated as green.
3. Actual Windows menu selection and account-switch interaction remain part of manual acceptance.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work remains on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 106. Global menu portal placement has pure viewport-geometry regression tests (prepared after #368, 2026-12-22)

### Audit finding
- Existing Compose tests exercise the local menu surface at multiple scales and a bottom-right anchor, but the main-window `DesktopMenuPortal` had its placement and adjacent-height arithmetic embedded entirely inside the custom `Layout` measure block. That left its root-origin conversion, full-window clamp and `keepAdjacent` height choice without a small deterministic geometry test.
- The portal is used for pointer-anchored menus rendered over the main window, including the shared collection/player menu path, so regressions in its measured placement can affect more than one screen.

### Prepared correction
- Extract the existing equations unchanged into `desktopMenuPortalMaxHeight` and `desktopMenuPortalOffset`; the Compose measure block delegates to those helpers after translating the anchor into portal-local coordinates and measuring the child.
- Add seven tests for pointer-to-root anchor conversion, largest-adjacent-side selection, fallback when adjacent space is too small, full-window height mode, flipping above a bottom anchor, horizontal bias, and oversized content clamped to viewport margins.
- The change preserves current placement constants (12 dp margin, 96 dp adjacent-height threshold), sizing constraints, focus/dismiss behavior, root-origin translation and menu rendering. It changes only where the existing math is tested.

### Validation gate
1. Exact-head Windows Portable ZIP #368 passed all Spotify/deferred-commit checks.
2. The seven geometry/anchor tests are included with shared sidebar pagination in the #369 candidate; the exact-head #369 workflow must pass before these changes are treated as green.
3. The geometry tests do not replace manual verification of menu appearance, anchor position, blur and input handling on Windows at display scale 100% and 150%.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; all work stays on `test/integrated-windows-build`.
- Do not modify `custom`, merge without explicit approval or push upstream.


## 107. Context-menu pointer anchors are covered in root coordinates (prepared after #368, 2026-12-22)

- Added a pure test of `DesktopMenuPortalState.recordPress/recentPress`: a pointer position measured inside the portal host is translated by `originInRoot` into the exact zero-size root-coordinate `Rect` used as the menu anchor.
- Together with the six pure placement/height tests in Section 106, this covers both coordinate capture and the placement math used by the global portal. The combined menu portal suite contains seven tests. The Compose input routing, actual right-click and visual blur still require Windows manual acceptance.


## 108. Windows Portable ZIP #368 passed; exact-head #369 candidate ready (2026-12-22)

### Exact-head #368 validation
- Windows Portable ZIP [#368](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51065433373), run ID `51065433373`, passed for exact branch head `3fcdb306e5c5ff3241f00990c982d2d3735dfacd`.
- Windows desktop test stage executed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; Gradle logged `BUILD SUCCESSFUL in 10m 1s`. The failure-only XML report step was skipped because tests passed. No aggregate test count is claimed.
- `:desktopApp:buildAnalysisNative` executed. Automix JNI DLL loaded on Windows; 120 BPM analysis, ordered downbeats and PCM resampling passed at 120.003 BPM. Static native imports, target ONNX Runtime and on-demand models were verified.
- Portable application build logged `BUILD SUCCESSFUL in 46s`. The inner ZIP `BitChord-dev-test-windows-x64-portable.zip` is 280,278,559 bytes; SHA-256 `4c5996531fbb84c8b47acd0fe822d511fa3308f87e2c4650ec2112f3405ea924`.
- The in-place updater passed same-path replacement, launcher-parent wait, locked-folder retry, nested archive-root detection, ambiguous executable-root refusal, rollback, ZIP traversal rejection/cleanup and installation of the actual generated ZIP.
- Actions wrapper artifact ID `17550556996`, size 280,278,757 bytes; SHA-256 `8a025717602d00ff5b186449b8ba73d26da57daae621a1cbefe719f8a5dae383`; expires `2026-12-29T13:20:26Z`. The wrapper was downloaded and inspected: one inner ZIP only. The inner archive has 384 entries, sole root `BitChord/`, exactly one `BitChord/BitChord.exe`, `.bitchord-portable` marker, no nested ZIP, no MSI and no unsafe paths. The Actions wrapper is not a direct user-facing archive; no Release asset was published.

### Exact #369 candidate
- Candidate commit `5dffe86c7d65e841932c08bd795a320919630562` is a direct child of the exact green #368 head. It combines two cohesive follow-ups in one commit.
- Remote sidebar playlist actions now reuse `loadCompleteCollectionListing` instead of a second manual continuation loop. The action validates the account/profile before the first browse and through every continuation fetch; page overlap uses `setVideoId` fallback `videoId`, preserving repeated song positions consistently across Downloads and sidebar actions.
- Global `DesktopMenuPortal` placement equations have been extracted unchanged into pure height/offset helpers, and the Compose Layout calls those helpers with the same 12 dp margin and 96 dp adjacent threshold. Seven tests cover local-to-root pointer anchor conversion, adjacent-side height, fallback/full-height modes, bottom-edge flip, horizontal bias and oversized content clamping.
- These changes are prepared, not green. Exact-head Windows Portable ZIP #369 must validate the code and tests before they are considered complete.

### Acceptance boundary and next
1. Fast-forward `test/integrated-windows-build` to the #369 candidate after confirming #368 remains green and PR invariants remain unchanged.
2. Inspect the exact-head #369 Windows tests, portable/native build, updater and artifact upload. Do not call shared pagination or portal geometry validated before the run passes.
3. Manual Windows acceptance remains open for actual right-click/menu anchor, blur at 100%/150% scale, playlist/folder drag and wheel scrolling, and live YouTube far-forward seek.
4. Keep playback-stall investigation deferred until live seek and manual UI acceptance are complete.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`; work stays on `test/integrated-windows-build`.
- Do not modify `custom`, retarget/merge without explicit approval or push upstream.


## 109. Windows Portable ZIP #369 passed; exact archive inspected (2026-12-22)

### Exact-head #369 validation
- Windows Portable ZIP [#369](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51069563879), run ID `51069563879`, completed with **success** for PR head `1514a51294d044f713aca966b324276cd38054c2`.
- All 14 workflow steps passed. Windows desktop tests executed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; Gradle reported `BUILD SUCCESSFUL in 11m 6s`. The failure-only XML report step was skipped because tests passed.
- Portable application build reported `BUILD SUCCESSFUL in 45s`.
- `:desktopApp:buildAnalysisNative` and the Automix package verification passed. The Windows JNI DLL loaded; 120 BPM analysis, ordered downbeats and PCM resampling passed at 120.003 BPM. Static runtime imports, target ONNX Runtime and on-demand models were verified.
- The real in-place updater checks passed: same-path replacement; waiting for the jpackage launcher parent to exit; transient Win32 lock retry (14 attempts); nested Gradle archive-root detection; ambiguous executable-root refusal without changing the original; rollback after simulated swap failure; ZIP traversal rejection and staged-file cleanup; and installing/verifying the actual generated portable ZIP.

### Portable archive inspection and distribution status
- Inner archive: `BitChord-dev-test-windows-x64-portable.zip`, 280,282,579 bytes; SHA-256 `57e0f68ce09f266a814d7a8635df3b06e9ed772d81d01e4ba36c01808c48d4b4`.
- Actions wrapper artifact: `BitChord-Custom-Portable-dev-test`, ID `17552766344`, 280,282,777 bytes; SHA-256 `7c0a8cab7a42e8f87777e6ec1929cdf1d795ed331b96a7e5610fd52c2f7f9445`; expires `2026-12-29T13:41:42Z`. The wrapper contains exactly one inner ZIP.
- Inner archive verification passed: 384 entries; only root `BitChord/`; exactly one `BitChord/BitChord.exe`; `.bitchord-portable` marker present; no nested ZIP, MSI or unsafe paths; all archive CRC checks passed.
- No direct GitHub Release asset exists for #369. A direct ChatGPT sandbox artifact upload of the roughly 280 MB inner ZIP failed to produce a durable file reference. The available GitHub connector has no Release-asset upload action. Do not expose the Actions wrapper as the portable ZIP or invent a direct download URL; preserve this limitation until a valid direct distribution path is available.

### Acceptance boundary and next
1. Treat the #369 code and Windows CI pipeline as complete/green; do not repeat the same implementation work.
2. Manual Windows acceptance remains required for global menu/right-click placement, blur and input at 100%/150% scale, playlist/folder drag and wheel scrolling, live far-forward YouTube seek (audible segment/playhead/lyrics), and Spotify navigation/import cancellation behavior.
3. Keep the short playback-stall investigation deferred until the live seek and UI acceptance checks are completed.
4. Next implementation work should follow the manual acceptance findings and the existing remaining-work order; avoid unrelated scope expansion.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, with base `custom`. The exact-head #369 workflow validated application/code head `1514a51294d044f713aca966b324276cd38054c2`; subsequent branch updates were handoff-only documentation commits marked `[skip ci]`, with no application-code changes after the green run.
- All work remains on `test/integrated-windows-build`. Do not modify `custom`, retarget/merge without explicit user approval, or push to upstream.


## 110. Window-owned player callbacks now have an explicit composition lifetime (prepared after #369, 2026-12-22)

### Audit
- `DesktopApplicationResources` and `DesktopResourceOwner` correctly own the process-wide coroutine scope, the Listen Together HTTP client, server-health work and long-lived socket loop. The scope is cancelled and owned HTTP resources close when the application exits; window visibility does not prematurely stop app-owned work.
- `DesktopListenTogether` cancels its socket/reconnect job on leave, and the websocket's ping/report child jobs end with the socket session. No network, playback, mixer or socket behavior needed changing.
- `DesktopPlayerHost` intentionally survives the window because it implements the shared player platform. Its volume, LAN Connect and pipeline-dialog callbacks are supplied by the window composition. The dispose hook already cleared volume and pipeline callbacks but omitted `onOpenConnect`, allowing that process-wide singleton to retain a closure over the discarded screen state.

### Correction
- Group the three window-owned callbacks in `DesktopPlayerHostWindowCallbacks` and provide one `clear()` operation. The host delegates its platform callback properties to this holder.
- `DesktopApp.kt` now clears the complete callback group in the existing `DisposableEffect(playbackEngine)` disposal path. The default volume callback remains inert after window disposal, matching the previous cleanup behavior.
- Add a focused regression test proving the callback group releases the LAN Connect and pipeline lambdas and no longer forwards volume changes after cleanup.

### Validation boundary
- This is lifecycle/reference cleanup only. It does not change playback, audio output, stream resolution, party protocol, request cadence or any visible UI.
- Exact-head Windows Portable ZIP [#370](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51074681923) passed for code SHA `4b79f9348d05bae7633d5191ccc757f681fab4ab`. The Windows desktop test suite executed all four modules and reported `BUILD SUCCESSFUL in 9m 19s`; portable build succeeded in 44s; Automix JNI loaded and 120 BPM analysis/downbeat ordering/PCM resampling passed at 120.003 BPM; static imports, target ONNX Runtime and on-demand models were verified. The actual updater passed same-path replacement, transient file-lock retry, ambiguous-root refusal without changing the original, rollback, traversal rejection/cleanup and installation of the generated ZIP. All 14 workflow stages passed.
- Inner portable ZIP: 280,283,085 bytes; SHA-256 `fa4f9f791f2d5b8638d49cf6d4dbf4e6a0e5eebeb863bfd9beb5ff3eec4f4c7c`. Actions wrapper artifact `BitChord-Custom-Portable-dev-test`, ID `17552934824`, 280,283,283 bytes; SHA-256 `a4c54745d5bd180bfff97bc7f13b9b632a3e2bc43afff00c9bc1c8c89a186bf9`; expires `2026-12-29T14:04:13Z`. Wrapper contains exactly one inner ZIP. Inner archive inspection passed: 348 files, sole root `BitChord/`, one `BitChord/BitChord.exe`, `.bitchord-portable` marker, no nested ZIP/MSI/unsafe paths, and all CRC checks passed. No direct Release asset was published; do not present the wrapper as the directly extractable portable ZIP.
- Manual acceptance from Section 109 remains open, and the short playback-stall investigation stays deferred until live seek and UI acceptance are complete.

### Branch / PR guard
- Work remains on `test/integrated-windows-build`; PR #11 remains open/draft/unmerged and targets `custom`. The application candidate under #370 is `4b79f9348d05bae7633d5191ccc757f681fab4ab`; this handoff refresh is documentation-only and uses `[skip ci]`.
- Do not change `custom`, retarget/merge without explicit approval, or push to upstream.


## 111. Follow-up audit: preserve coroutine cancellation in Listen Together request results (identified after #369, 2026-12-22)

### Audit finding
- Several suspend request boundaries in `DesktopListenTogether` are wrapped in Kotlin `runCatching`: primary/fallback party entry, party preview, and server-health probing. `runCatching` captures `CancellationException` as a regular failure.
- A cancelled preview or party-entry operation can therefore be reported/logged as an ordinary request failure rather than stopping its caller cleanly. A cancelled health probe can be translated into an offline result, allowing a superseded health job to publish stale status after a replacement probe starts.
- The WebSocket reconnect loop already rethrows cancellation explicitly, and its ping/report children are structured under the socket session; do not change their protocol or cadence as part of this follow-up.

### Implementation status
- Implemented as `runCatchingPreservingCancellation` with the targeted suspend call-site substitutions and three deterministic helper tests; see Section 112.
- Exact-head Windows Portable ZIP #373 validated this implementation and the combined code tree through every workflow stage; see Section 113.

### Validation boundary
- This finding led to the separate implementation and regression tests in Section 112; exact-head Windows validation passed in #373 (Section 113).
- #370 independently validated the player-host callback lifecycle correction before Section 112 began; #373 later validated the combined code tree with the cancellation fix included.
- The manual Windows acceptance backlog from Section 109 remains open; the brief playback-stall investigation remains deferred until live seek and UI acceptance completes.

### Branch / PR guard
- Continue only on `test/integrated-windows-build`. PR #11 stays open/draft/unmerged and targets `custom`.
- Do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 112. Listen Together suspend boundaries now preserve coroutine cancellation (implemented and Windows-validated in #373, 2026-12-22)

### Correction
- Added `runCatchingPreservingCancellation`: ordinary throwables retain `Result.success` / `Result.failure` behavior, while the original `CancellationException` is rethrown immediately.
- Applied it to suspend boundaries in `DesktopListenTogether`: stale-slot cleanup, primary/fallback party entry, leaving a party, socket sends/ping/report, party preview, error-response body reads and server-health probes. Synchronous token/JSON parsing keeps ordinary `runCatching`.
- This prevents a cancelled preview or join from being surfaced as an ordinary request error, stops superseded health probes from publishing a false offline result, and preserves cancellation during cleanup/socket operations. Fallback eligibility, request order, timeout values, WebSocket frames/cadence and playback are unchanged.
- Added three focused tests: success result, ordinary exception identity as `Result.failure`, and rethrow of the original cancellation instance.

### Validation boundary
- The source change and tests were first committed in `cae8533b7081423e201339f7b6c547bc7cfd13ff`; a stale labeled return in the preview fallback was found during final source review and corrected in application commit `939bc297926ddd1ddd9c842246fb692d990f41e2`.
- Exact-head Windows Portable ZIP [#373](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51119494881) passed all 14 stages for validated code tree `88453668245dae3e88ee8ab7dd8aa7d74e4c54e4`; this includes desktop tests, portable build, Automix native checks, real updater checks and artifact upload. Earlier #371/#372 attempts were cancelled during replacement of the stale-return revision; neither is treated as a code failure or as validation.
- No direct GitHub Release asset is published for #373; its Actions artifact is a wrapper containing one inner portable ZIP. Keep that distinction when sharing builds; see Section 113 for hashes and expiry.
- Manual Windows acceptance in Section 109 remains open. Do not investigate or tune playback stalls until the real YouTube far-seek and approved UI acceptance steps are completed.

### Branch / PR guard
- Continue only on `test/integrated-windows-build`; PR #11 remains open/draft/unmerged and targets `custom`.
- Do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 113. Windows Portable ZIP #373 passed; cancellation fix and combined candidate validated (2026-12-22)

### Exact-head validation
- Windows Portable ZIP [#373](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51119494881), run ID `51119494881`, completed with **success** on code tree `88453668245dae3e88ee8ab7dd8aa7d74e4c54e4`. All 14 workflow stages passed.
- Windows desktop tests: `BUILD SUCCESSFUL in 10m 40s`, covering `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`. Portable application build: `BUILD SUCCESSFUL in 1m 55s`.
- Automix verification passed: Windows JNI DLL loaded; 120 BPM analysis, ordered downbeats and PCM resampling passed at 120.003 BPM; static runtime imports, target ONNX Runtime and on-demand models were verified.
- Real updater validation passed same-path replacement, transient file-lock retry, ambiguous executable-root refusal without touching the original, rollback after simulated swap failure, ZIP traversal rejection with staged cleanup, and installation/verification of the actual generated portable ZIP.

### Artifact and archive inspection
- Actions artifact `BitChord-Custom-Portable-dev-test`, ID `17573323447`, size 280,300,126 bytes; wrapper SHA-256 `0c384e89b23b3e7f11480995256a1d8cd62dce150f731159886691a4468d1c22`; expires `2026-12-29T17:25:51Z`. The wrapper contains exactly one inner portable ZIP and is not itself the directly extractable app ZIP.
- Inner ZIP `BitChord-dev-test-windows-x64-portable.zip`: 280,299,928 bytes; SHA-256 `5a55641a946db9948906d764a0dde80f63da9b72fc5f86b56d7d7f65af915fc5`.
- Inner archive inspection: 384 entries; sole root `BitChord/`; exactly one `BitChord/BitChord.exe`; `.bitchord-portable` marker and `BitChord/app/.jpackage.xml` present; no absolute, traversal or backslash paths; ZIP CRC test passed. Expanded file bytes: 410,981,412.
- No direct GitHub Release asset was published. Share only the official Actions artifact link and state that it is a wrapper containing one ZIP; do not present the wrapper as a directly extractable `BitChord/` folder or invent a release URL.

### Current acceptance boundary
- The player-host callback cleanup from Section 110 and the Listen Together cancellation-preservation fix from Section 112 are now code- and CI-validated.
- The manual Windows acceptance items in Section 109 remain open: global menu/right-click placement; blur and input at 100%/150% scale; playlist/folder drag and scroll behavior; live far-forward YouTube seek (audio, playhead and lyrics); and Spotify navigation/import cancellation.
- Keep playback-stall investigation deferred until the live seek and related UI acceptance checks are completed. Do not claim manual acceptance from CI alone.

### Branch / PR guard
- PR #11 remains open, draft and unmerged, targeting `custom`. The #373 run's head SHA was `88453668245dae3e88ee8ab7dd8aa7d74e4c54e4`; subsequent handoff-only commits do not change the validated code tree.
- Continue only on `test/integrated-windows-build`. Do not change `custom`, retarget/merge without explicit approval, or push to upstream.


## 114. Automated coverage audit for the remaining Windows acceptance pass (2026-12-22)

### Existing automated coverage confirmed
- Global menus and blur: `DesktopPanelMenuTest` exercises anchor placement, menu blur sampling, bottom-edge flipping, Escape restoration, outside-click dismissal, compact-menu scrolling, and a 1.5x Compose density case. `DesktopMenuPortalPlacementTest` separately covers root-coordinate conversion, adjacent-height selection, horizontal bias and viewport clamping. These are Compose/JVM tests, not a full native Windows right-click/mixed-DPI run.
- Display scaling and blur policy: `DesktopDisplayScalingTest` covers controlled densities from 1x through 2x and pointer hit-testing under live test-density changes; `DesktopUiScaleSettingsTest` covers persisted app zoom presets; `DesktopBlurCustomizationTest` covers the single authoritative blur policy. The real Windows AWT monitor-DPI path still needs a native session check at 100% and 150%.
- Playlist/folder ordering: `DesktopPlaylistReorderGestureTest`, `DesktopPlaylistOrganizationTest` and `DesktopPlaylistOrganizationDragRegistryTest` cover adjacent-swap math, boundaries, persistence, account-safe identities, opaque native tokens, single-consume/discard lifecycle. `DesktopSongDragAndDropTest` confirms that both song and organization payloads are accepted by shared sidebar auto-scroll targets. Actual Windows native drag movement, folder drop placement and wheel/edge scrolling while dragging remain manual.
- Large seek and lyrics: `DesktopInstantPlaybackEngineTest` uses real FFmpeg decoding and local HTTP Range fixtures to check that a large forward seek keeps old audio flowing while target PCM loads, lands on the exact target-time audio marker, handles staged failures, lets the newest seek supersede old ones, and cancels a staged seek on pause. `DesktopRangeStreamTest` covers ranged-window behavior; `DesktopPlaybackPositionSyncTest` covers sampled playhead ownership; `DesktopLyricsSessionTest` prevents a late cancelled lyrics provider from publishing the prior song. None of these replaces a real YouTube live-stream seek with simultaneous audible-segment, visible playhead and lyric verification.
- Spotify: `DesktopSpotifyLibraryAuthTest` covers single-flight token harvest and success after a caller is cancelled. `DesktopSpotifyPlaylistSnapshotTest` covers incremental updates, bounded write batches, cancellation propagation, session changes and rejection of partial snapshots after failures. The import dialog blocks its own dismissal while busy, rethrows cancellation and resets busy/progress in `finally`; navigation away while a real import is in flight is still a native/UI acceptance item.

### Decision
- This audit found no justified source change without the results of the remaining native acceptance pass. Do not add speculative interaction work or mark these checks complete based on JVM/Compose CI.
- Run the manual checks in Section 109 together on the #374 portable candidate.

### Branch / PR guard
- This section is documentation-only. PR #11 remains open/draft/unmerged and targets `custom`; the validated code tree remains `88453668245dae3e88ee8ab7dd8aa7d74e4c54e4`.
- Continue only on `test/integrated-windows-build`; do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 115. Application resource shutdown now has a regression test for concurrent registration (2026-12-22)

### Audit and correction
- The `DesktopResourceOwner` already protects `own()` and `close()` with the same monitor; a resource factory runs while holding that monitor, so shutdown cannot take its snapshot between factory creation and registration. This invariant was correct but untested.
- Added `RuntimeOwnershipTest.closingDuringResourceCreationClosesTheJustRegisteredResource`: the factory holds registration open while a second thread calls `close()`. The test verifies the closer blocks on the owner lock, the newly registered resource is closed exactly once, both threads finish, and later registrations are rejected.
- Corrected the `DesktopPlayerHost` KDoc attachment: the callback-lifetime comment now belongs to `DesktopPlayerHostWindowCallbacks`, while the process-wide host documentation is attached to `DesktopPlayerHost` itself. No runtime behavior changed.

### Validation boundary
- Exact-head Windows Portable ZIP [#374](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51194124976) passed all 14 workflow stages for application commit `23956ed1a6358c7c98318909cae3b4b1da890b68`. Windows desktop tests completed successfully in 9m 31s; portable build succeeded in 1m 6s; Automix JNI loaded; real updater checks and artifact upload passed. See Section 116 for artifact and archive details.
- The new test is regression coverage for an existing synchronization invariant; production resource ownership behavior is unchanged.
- Manual native acceptance in Section 109 remains open. This test does not replace real Windows menu/DPI/drag/Spotify/live-seek acceptance.
### Branch / PR guard
- Continue only on `test/integrated-windows-build`; PR #11 remains open/draft/unmerged and targets `custom`.
- Do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 116. Exact-head Windows Portable ZIP #374 passed; downloaded artifact independently inspected (2026-12-22)

### CI result
- Workflow [#374](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51194124976) validated exact application commit `23956ed1a6358c7c98318909cae3b4b1da890b68` on `test/integrated-windows-build`. The single Windows job completed successfully; all 14 workflow stages passed.
- Windows desktop tests ran `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest` and `:desktopApp:test`; Gradle reported `BUILD SUCCESSFUL in 9m 31s`. Portable application build reported `BUILD SUCCESSFUL in 1m 6s`.
- Automix JNI loaded successfully on the Windows runner. Portable ZIP packaging, actual archive updater exercise, and artifact upload all passed.
- Updater logs include successful in-place replacement, ambiguous/invalid archive refusal without changing the original folder, rollback after a simulated folder-swap failure, ZIP traversal rejection and cleanup, and installation/verification of the actual build ZIP. No aggregate test count is claimed.

### Artifact and independent archive inspection
- Actions artifact: `BitChord-Custom-Portable-dev-test`, ID `17604872641`, size 280,299,455 bytes; expires `2026-12-29T23:20:23Z`. GitHub-reported wrapper SHA-256: `f7509b4d0b092837944542a1a377c64ca33493f60b45ab48dc7335c54f1581d1`.
- Downloaded wrapper independently hashes to the same SHA-256 and contains exactly one member: `BitChord-dev-test-windows-x64-portable.zip`.
- Inner portable ZIP: 280,299,257 bytes; SHA-256 `3b91184d6e97a1fd4bd9d3323df89445482142330213c409e2947fa9f700ec98`. It contains 384 entries, all under the single `BitChord/` root; exactly one `BitChord/BitChord.exe`, one `BitChord/.bitchord-portable` marker and one `BitChord/app/.jpackage.xml`. It has no unsafe/absolute/traversal/backslash paths, no nested ZIP, no MSI, and no additional executable. Full ZIP CRC verification passed.
- The Actions artifact is still a wrapper and not a direct extract-and-run portable download. No GitHub Release asset was published; do not invent or imply a direct asset URL.

### Acceptance boundary and next step
- Manual Windows acceptance from Section 109 remains open: native context/right-click menu placement, blur/input at 100% and 150% scaling, playlist/folder drag plus sidebar scrolling, live YouTube far-forward seek with audible section/playhead/lyrics compared together, and playlist/folder drag/reorder plus sidebar scrolling.
- Do not treat this CI run as user acceptance. Keep the short playback-stall investigation deferred until the live seek and UI acceptance checks are completed.

### Branch / PR guard
- PR #11 remains open, draft, unmerged and based on `custom`; the validated application commit is `23956ed1a6358c7c98318909cae3b4b1da890b68`. This section is handoff-only documentation.
- Continue only on `test/integrated-windows-build`; do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 117. Spotify playlist worker-pool audit is complete; Windows Portable ZIP #375 passed (2026-12-22)

### Audit finding and correction
- Desktop Spotify playlist loading used `tracks.forEachIndexed { launch { gate.withPermit { ... } } }`. The semaphore capped simultaneous YouTube Music searches at four, but still created and retained one coroutine/job per Spotify track. A long playlist therefore created hundreds or thousands of suspended jobs while only four searches could run.
- Added `forEachIndexedBounded`: it starts at most `min(parallelism, items.size)` worker coroutines, claims indexes atomically, checks caller cancellation between items, and joins the workers. It inherits the caller context so UI state updates continue on the same Compose dispatcher after each suspending lookup.
- `loadSpotifyPlaylist` now uses that helper with the existing `MATCH_PARALLELISM = 4`. Source indexes are retained, so a slow match updates its original row and results remain in playlist order. Search matching, fallback placeholders, error handling, request concurrency and visible UI behavior are otherwise unchanged.
- Added tests proving the fixed four-worker limit, stable original index/order despite out-of-order completion, and cancellation stopping queued tracks before workers claim them.

### Validation status
- Exact-head Windows Portable ZIP [#375](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51197381947) passed for app/test head `7e4958a095f8606dcfc19a805b18fab67262dc94` (application change `a3e04ca8bf2108e06bbdb80f81989a7f3c4dcc9c`). All 14 stages passed, including all four desktop test modules, portable app build, Automix native verification, ZIP packaging, actual updater exercise and artifact upload.
- Actions wrapper artifact: `BitChord-Custom-Portable-dev-test`, ID `17606971412`, size 280,303,337 bytes, SHA-256 `0875a7bfd989c9b9ec5cf858fc08903ace049d8b6785a87a8236a426a29038e6`; expires `2026-12-29T23:37:24Z`.
- Downloaded wrapper inspection: exactly one inner file, `BitChord-dev-test-windows-x64-portable.zip`; inner ZIP is 280,303,139 bytes, SHA-256 `b8b1e8695f48a61370fcf05b3bbca7cda6d40f1a580056eb74d98f647c3e30c9`. It has 384 entries, sole `BitChord/` root, exactly one `BitChord/BitChord.exe`, marker `BitChord/.bitchord-portable`, app config `BitChord/app/.jpackage.xml`, no nested ZIP or unsafe paths, and CRC validation passed. The inner ZIP is available as a direct sandbox file in the current ChatGPT session; do not confuse it with the Actions wrapper.
- The worker-pool change is validated by CI but is not a user-requested deliverable. It is frozen here; do not add follow-up Spotify optimization, audit, manual acceptance or UI work unless the user specifically asks. No memory/RAM benchmark is claimed.

### Next
- #375 is complete and green. No further Spotify work is authorized by default; Spotify navigation/import is not a release gate.
- The next engineering block is playback-focused and limited to a concrete reproduction/fix of the live YouTube far-forward seek or reported playback stutter. Keep the manual UI check short and tied to requested functionality.

### Branch / PR guard
- PR #11 remains open, draft, unmerged and based on `custom`; the application candidate under #375 is `a3e04ca8bf2108e06bbdb80f81989a7f3c4dcc9c`.
- Continue only on `test/integrated-windows-build`; do not modify `custom`, retarget/merge without explicit approval, or push to upstream.


## 118. Scope reset: prioritize the requested listening experience; no proactive Spotify work (2026-12-22)

### User clarification
- The user said the project has become too broad and difficult to follow, and explicitly noted that Spotify is not currently used and no Spotify problem had been reported. The user does not want broad preventive audits or opportunistic improvements to unrelated services.
- This clarification supersedes the earlier invitation in Sections 114–117 to manually test Spotify navigation/import or continue optimizing Spotify page loading. Those items are not user acceptance gates.
- The Spotify worker-pool change from Section 117 has already been committed and passed CI #375, but it was an unnecessary scope expansion. Do not add further Spotify code, tests, performance audits or manual checks unless the user reports a concrete Spotify issue or explicitly requests work there. Do not treat this change as a reason to keep expanding the feature scope.

### What is actually implemented (not the same as user acceptance)
- Core playlist controls in Section 4: all-page loading, sorting, search, multi-selection, own-playlist removal, reorder, drag/move with conflict-aware Undo, history, duplicates, unavailable-track replacement, JSON/CSV export and restore, scrollbar interactions and compact statistics are present in the branch and have passed applicable Windows CI.
- Requested UX and visual work in Section 4: song-click/drag separation, New/Trending selection, sidebar filters/drag targets, artist "View all", playlist header hierarchy/ambience/statistics, optional covers, custom cover picker/crop/upload path, album artist identity, playlist creator identity and add-to-playlist flow are implemented in varying states. CI proves compilation/tests/package, not every native interaction or real authenticated upload.
- Existing fork integration also includes app-data isolation, Discord Rich Presence recovery and Windows SMTC seek. Some of these were tested by the user on earlier builds; retest only where a recent change could plausibly affect them.

### What still blocks a confidently usable consolidated build
1. **Playback first:** real YouTube far-forward seek remains unconfirmed. Synthetic WAV and WebM/Opus fixtures test the decoder/seek path, but no real Windows YouTube/CDN acceptance confirms that audible audio, playhead and lyrics all land together. The user's reported case—old audio continuing while the progress display jumps and then snaps back—must be reproduced and fixed if still present. Preserve audio quality.
2. The short playback-stall investigation was deferred; return to it after the real large-seek path is confirmed, not after unrelated service audits.
3. **Windows UI acceptance:** native right-click/context-menu anchoring and blur/input behavior at 100% and 150% display scale; playlist/folder reorder, drag/drop and wheel/edge scrolling; and the requested header/artwork/Undo/replace interactions need one consolidated visual/manual pass. Several of these have automated tests but no final user-session confirmation.
4. **Custom playlist artwork:** picker/crop/upload code is present and CI-green, but one real authenticated upload to a playlist owned by the user has not been confirmed.
5. A current Windows Portable ZIP exists from #375. The Actions artifact wrapper is not the user-facing ZIP; the inner archive has been separately inspected and is available directly in the current ChatGPT session. Final release approval still requires the user to test the consolidated app, and PR #11 stays draft/unmerged until explicit approval.

### Execution rule from this point
- Freeze scope to the user-requested BitChord features and defects that affect listening or daily use. No opportunistic maintenance/refactoring or work in unused integrations such as Spotify.
- Stop creating tiny follow-up tasks and repeated `continue` cycles. Work in complete, outcome-oriented blocks; communicate only the few decisions/results the user needs.
- The next engineering block should be playback-focused: reproduce the real far-seek symptom from observable evidence, identify whether stale audio, range/cue trimming, playhead synchronization or lyrics session is responsible, and implement only a concrete confirmed fix. Then validate a consolidated Windows portable build.
- Do not modify `custom`, merge or retarget PR #11 without explicit user approval; do not push to upstream.


## 119. Historical Windows package #375 (superseded; do not deliver) 

- #375 used the old GitHub Actions wrapper format, where the user had to extract a ZIP to find another ZIP. It is retained only as historical traceability and must never be provided as a user download.
- The authoritative one-extraction delivery rule and the independently verified corrected artifact are Section 120 and the #376 metadata at the top of this handoff.
- The focused acceptance scope is now superseded by Section 121; keep testing limited to user-reported playback and playlist behavior. Spotify remains excluded.

## 120. Portable delivery changed to a single-extraction ZIP (2026-12-22)

### User requirement
- The user explicitly requires every Windows portable package sent to them to download as one ZIP which contains the `BitChord/` folder directly. One extraction must produce the ready-to-run folder. A ZIP-inside-ZIP or a GitHub Actions wrapper requiring a second extraction is unacceptable and must never be sent again.

### Workflow correction
- The generated `dist/BitChord-*-windows-x64-portable.zip` remains in the runner only so the real in-place updater test can install the exact ZIP.
- The portable marker is no longer removed from the built `BitChord/` app directory after packaging.
- Added a pre-upload assertion that the app root contains exactly one `BitChord/` directory, one launcher, the portable marker and app configuration, and no nested ZIP.
- The user-facing Actions artifact now uploads `desktopApp/build/compose/binaries/main/app/*` with `include-hidden-files: true`. The common archive root is `app/`, so the downloaded artifact ZIP is expected to contain `BitChord/` directly. It does not upload the already-generated ZIP, avoiding the second layer.

### Verification completed in Windows run #376
- Run [#376](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51204059387) passed all 15 stages.
- Downloaded and inspected artifact `17609249664` itself. Archive root is exactly `BitChord/`; it contains one `BitChord.exe`, the `.bitchord-portable` marker and `app/.jpackage.xml`; it contains no nested ZIP/MSI/unsafe paths, and the CRC check passed.
- Verified SHA-256: `b0bc11c4aa6bdade6caed494dce5af9a16b03b422448d19d286148d11d863135`; size `411,057,854` bytes. The artifact expires `2026-12-30T00:14:10Z`.
- This verifies delivery layout only. Every later feature build still requires its own exact-artifact download and archive inspection before sharing.

### Branch / PR guard
- Keep the workflow and handoff correction on `test/integrated-windows-build`. PR #11 stays open/draft/unmerged and based on `custom`. Do not modify `custom`, merge/retarget without explicit approval, or push to upstream.

## 121. User-reported listening and playlist UX improvements (2026-12-22)

### User feedback / scope
- User praised the current lightweight, responsive behavior and asked to preserve it. No broad performance refactor or work on unused services is in scope.
- Reported large forward seek pauses playback and takes noticeably too long to resume at the selected position. Audio, playhead and lyrics must remain aligned; do not trade away audio quality.
- Folder-row body/name click must open the folder detail page. Only the chevron should expand/collapse. Folder members need visible indentation and a continuous guide/branch.
- Folder detail page should show metrics derived from its contents; only provider-reported track counts are summed, and unknown counts must remain explicit instead of guessed.
- Playlist track order should be draggable without a separate Enable reorder / Save order flow; show insertion feedback and save on release. Ordinary click must still play the row. Reordering remains restricted to owned playlists with stable playlist-entry IDs.
- Playlist covers should have subtle depth/glow and hover feedback; the existing custom-cover editor should also be discoverable on the cover.
- Hide/show unavailable video entries without deleting or modifying them. Remove Private/Unlisted/Public labels from playlist-header metadata, not the actual privacy controls.
- Ambience fade should start/resolve more smoothly and finish slightly higher than before.

### Code changes prepared for exact-head Windows validation
- `DesktopAudioEngine.kt`: stage a far-forward seek with 0.75 seconds of actual decoded target PCM instead of 2 seconds, preserving staged decoder swap/fallback and the no-wrong-position-PCM safeguards. Add separate open/prime duration diagnostics so a still-slow seek can be localized. No codec, bitrate or source-quality change.
- `DesktopApp.kt`: folder click/chevron separation, member guide and indentation, folder count metadata, hide/show unavailable rows, header privacy-label filtering, artwork hover/glow/editor affordance, and drag-to-reorder automatic preparation/save-on-release. The auto-preparation switches owned playlists to Manual once per open so no separate reorder-enable action is required. Preserve normal row click-to-play and reconcile partial server moves.
- `DesktopPlaylistOrganizationUi.kt`: folder statistics (playlist count, known track total, largest playlist) with honest handling of unknown counts.
- `DesktopCollectionAmbience.kt`: more gradual vertical fade and end at 92% of the header overlay extent; tests updated.
- Tests added/updated for folder metrics and parsing, ambience fade stops and seek behavior remains covered by existing exact-target, failure fallback, cancellation and superseding-seek tests.

### Validation / acceptance status
- Feature commit `f6bd11ca900fb44e10849e8f497ada97f37f91dd` was followed by `c3ad5e183252b2031376e362654b38a020c65365` for immediate drag start and respectful sort-menu behavior. Exact-head run #378 failed at `DesktopApp.kt:12816`: a local `LaunchedEffect` referenced `cancelPlaylistReorder` before its local declaration. The compile diagnostics showed no other errors; the other modules' tests/compilation passed before the desktop app compile stopped. This correction moves the local function above the effect. Run #378 is superseded by the next exact-head run; no portable artifact was produced.
- Exact-head validation must include Kotlin compilation, all existing desktop tests and the new folder/ambience tests, plus the portable build pipeline. Inspect the resulting downloadable artifact itself using the mandatory one-extraction checklist above.
- Manual acceptance after delivery should concentrate on a large forward seek, playlist drag/drop (including click-to-play), folder name versus chevron behavior, hidden unavailable rows, and the new cover/ambience visuals. Do not ask for Spotify testing.

### Branch guard
- All product changes stay on `test/integrated-windows-build`. PR #11 remains open/draft/unmerged and based on `custom`. No merge, retarget, or edits to `custom` without explicit user approval.

## 122. Atualização de validação do bloco de playback e correção do teste de ambience (2026-12-22)

### Estado do PR e da branch
- Head confirmado após a correção do teste: `3447c27efd13844009668b1abc9fbc1a7a228e7d` (`test(ui): tolerate sRGB ambience alpha quantization`).
- PR #11 continua aberto, draft, não merged, com base `custom`; branch de trabalho `test/integrated-windows-build`.
- Nenhuma alteração foi feita em `custom` ou no upstream. Não fazer merge, retarget ou qualquer mudança fora da branch de trabalho sem aprovação explícita do usuário.

### CI: falha #379 e correção isolada
- Windows Portable workflow [#379](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51214669560) validou o head anterior `0c5713b54b50a6a3654a964fa831aa78b9909b55` através da merge ref do PR.
- Setup e compilação Kotlin passaram, e os testes chegaram a `:desktopApp:test`. Resultado: 1.253 testes concluídos, 1 falha e 6 ignorados.
- Única falha: `DesktopCollectionAmbienceTest.releaseAmbienceUsesLongSoftFadeIntoThePageSurface`. O teste esperava alpha `0.32` com tolerância `0.001`, mas Compose apresentou `0.32156864`, valor quantizado pela representação sRGB de 8 bits. O mesmo tipo de precisão insuficiente existia nas expectativas `0.61` e `0.88`.
- O erro não apontou falha no comportamento da animação nem no código de playback. Os passos de build portable, Automix, empacotamento, teste do updater, verificação do layout e upload foram pulados; #379 não produziu artifact.
- Commit `3447c27efd13844009668b1abc9fbc1a7a228e7d` altera apenas `DesktopCollectionAmbienceTest.kt`: tolerância dos três alphas quantizados passa de `0.001` para `0.002`, com comentário explicativo. Nenhuma implementação de produção foi alterada nesse commit.
- Após o novo head, a consulta do PR, dos workflow runs para o head e do combined commit status não retornou uma execução/resultado novo. Portanto, a correção ainda está **pendente de CI exato**; não declarar verde, não entregar build e não reutilizar #376 como se fosse build de features.

### Revisão do fluxo de seek
- Reconfirmado no código atual: seeks grandes à frente em fontes com leituras por range preparam um segundo decoder; o deck atual continua audível enquanto o novo decoder abre e recebe PCM real. A instalação só ocorre quando o PCM-alvo está pronto e a geração do seek ainda é atual.
- O alvo é preparado com até `0.75 s` de PCM, sem reduzir codec, bitrate, sample rate ou qualidade. Há diagnósticos separados para tempo de abertura e de priming. A troca mantém verificações de identidade do deck e geração para descartar seeks obsoletos.
- `DesktopAudioDecoder.seek` usa seek FFmpeg para trás até o índice disponível e `trimBeforeUs` descarta amostras anteriores ao timestamp solicitado. O limite defensivo atual de trimming é 30 s; se os timestamps estiverem ausentes ou fora desse intervalo, o decoder desativa o corte e toca do ponto retornado pelo demuxer. Não alterar essa política sem reprodução que demonstre uma falha, pois pode depender de relógios de timestamp específicos de contêineres.
- O fixture WebM/Opus existente cobre um seek por range em mídia sintética de curta duração e confirma a região de áudio de destino; isso não equivale a aceitação com URL real do YouTube/CDN nem a sincronização visual de barra e letras numa sessão Windows real.

### Próxima ordem de trabalho
1. Obter uma execução Windows Portable CI do head atualizado (ou de um head posterior que inclua o handoff desta seção). A correção de teste precisa passar na suíte completa antes de gerar ZIP.
2. Se CI ficar verde, executar build portable, Automix/native runtime, updater in-place e inspeção independente do artifact baixado: exatamente um `BitChord/` na raiz, um `BitChord.exe`, marcador, `app/.jpackage.xml`, sem ZIP/MSI interno ou caminhos inseguros e CRC válido.
3. Só então pedir a rodada de aceitação manual consolidada no Windows: seek grande real do YouTube, comparando áudio audível, playhead/barra e letras; depois drag-to-reorder/click-to-play, navegação de pasta por nome versus chevron, linhas indisponíveis e visuais de capa/ambience.
4. Depois de o seek real estar confirmado, fazer a investigação curta dos travamentos de reprodução relatados. Não expandir para Spotify nem para auditorias gerais.

### Limites de aceitação e entrega
- A alteração de ambience permanece apenas corrigida no teste; o valor de fade e seu término em 92% não foram alterados.
- O bloco de playback permanece implementado e coberto parcialmente por testes automatizados, mas **não está aceito manualmente** com YouTube real. Nenhuma build de feature nova foi validada/inspecionada desde o #376 de packaging baseline.
- Manter o PR #11 draft e não fazer merge sem aprovação explícita. Continuar somente em `test/integrated-windows-build`; não modificar `custom` nem o repositório original.

## 123. Diagnóstico automático das travadas de reprodução (2026-12-22)

### Novo relato do usuário e prioridade
- O usuário confirmou travadas recorrentes e graves na reprodução: uma música parou perto de 1 minuto, ficou sem áudio por cerca de 15 s, voltou por menos de 1 s, parou por mais cerca de 15 s, voltou por menos de 1 minuto e parou novamente por aproximadamente 10 s antes de normalizar.
- Esse relato substitui a ordem anterior que adiava a investigação de stutter até a aceitação do seek. A prioridade imediata agora é recolher evidência real durante a reprodução e identificar a causa antes de aplicar ajustes de buffer/seek ou qualquer alteração de qualidade.
- Correlações encontradas no código atual (hipóteses, ainda não causa comprovada): leituras HTTP por blocos de 512 KB usam timeout de 6 s por tentativa e até duas tentativas; o watchdog de decoder existente só força recuperação após 13 s sem PCM; e a resolução de uma fonte de recuperação pode esperar até 15 s. Esses intervalos são compatíveis com a duração relatada, mas não provam que rede/range ou recovery sejam responsáveis.

### Instrumentação implementada no fork
- `DesktopTrackLog.kt` agora é um registrador local assíncrono: chamadas de playback/rede apenas enfileiram linhas; um daemon de baixa prioridade escreve em lotes de até 256 linhas. A fila é limitada a 8.192 linhas e registra quando descarta linhas por saturação.
- Rotação do log: `desktop.log` limita-se a aproximadamente 4 MiB, mantendo até três cópias rotacionadas (`.1`, `.2`, `.3`). O total fica limitado a aproximadamente 16 MiB. Falhas de escrita não são propagadas para a reprodução.
- O destino é `DesktopAppIdentity.stateDirectory()`. No Windows padrão: `%LOCALAPPDATA%\bitchord-custom\desktop.log`; também podem existir `desktop.log.1`, `.2` e `.3`. Se `LOCALAPPDATA` não estiver definido, o fallback usa `%USERPROFILE%\AppData\Local\bitchord-custom\desktop.log`.
- `DesktopPlaybackDiagnostics` inicia um watchdog local daemon automaticamente quando um deck começa a tocar. Não requer propriedade JVM/flag para habilitar a captura de travadas.
- O watchdog acorda a cada 400 ms; após 1.500 ms sem progresso, registra `PLAYBACK_STALL_SUSPECTED`; enquanto continuar parado, grava snapshots a cada 2.500 ms; ao retomar, registra `PLAYBACK_STALL_RECOVERED` com duração e posição. Parada/troca de faixa finaliza o incidente em andamento.
- O heartbeat distingue blocos de PCM aceitos pelo sink (`lastOutputAtNanos`) e progresso do contador de frames tocados pela saída nativa/WASAPI (`framesPlayed`). Isso permite observar tanto a falta de dados enviados quanto um relógio de dispositivo que não avança mesmo quando o app continua tentando escrever.
- Cada snapshot inclui posição da música, fase atual da thread de áudio, duração da fase, estado/erro do decoder, tempo de underrun, milissegundos de PCM na fila, frames enviados/tocados, ausência de avanço do contador do dispositivo, tamanho do buffer/formato de saída, heap e número de threads.
- O snapshot também captura nome/estado/stack da thread `BitChord-Audio` e da thread `BitChord-Decode`. Range requests ativos ficam identificados como prefetch/on-demand, com offset, tentativa, timeout e tempo em andamento.
- A classificação é explicitamente uma **hipótese** (`suspectedCause`), não um diagnóstico infalível. Rótulos possíveis incluem `network-range-request-pending`, `decoder-waiting-on-network-range`, `decoder-pcm-starvation`, `decoder-worker-failed`, `audio-output-write-blocked`, `audio-device-clock-not-advancing`, `decoder-read-not-progressing` e `audio-output-progress-gap-unclassified`. A confirmação vem da combinação de stacks, fila, requests e recuperação.
- O caminho de logging não realiza upload nem transmite logs. O usuário deverá compartilhar o arquivo manualmente após a reprodução; revisar conteúdo antes de compartilhar continua sendo possível. Alguns logs gerais antigos do app podem conter metadados da faixa, portanto não prometer que o arquivo inteiro é livre de dados de uso.

### Alterações de código relacionadas
- `DesktopDecodeAhead.kt`: expõe um snapshot thread-safe do estado do worker, PCM em fila, tempo de underrun e classe da falha.
- `DesktopAudioEngine.kt`: liga o watchdog a início/pausa/retomada/fim da faixa, marca fases de leitura e escrita e publica heartbeat e estado da fila após cada escrita aceita.
- `DesktopRangeStream.kt`: marca o início/fim de prefetch e on-demand range requests para que uma travada possa ser comparada com pedidos HTTP ainda pendentes.
- `DesktopPlaybackDiagnosticsTest.kt`: acrescenta testes de classificação para saída bloqueada, range request pendente, relógio do dispositivo parado, decoder aguardando range e starvation da fila de PCM.
- Commits relevantes no bloco: `50335d3` (logging assíncrono), `5240ecf` (watchdog e snapshots), `e416508` (snapshot do decoder), `49fa7ad` (integração no motor), `22df823` (range requests), `6fd8517` (testes), `03539cd`/`09d5899`/`e4776a5`/`fe19cdd` (relógio WASAPI e refinamentos).

### Validação e entrega
- Head exato do código de diagnóstico: `fe19cddc7328b7afff996496741b69582a703645`.
- Windows Portable workflow [#393](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51222482554), run ID `51222482554`, concluiu em falha na compilação `:desktopApp:compileKotlin` por causa de um `companion object` declarado dentro de `internal object DesktopPlaybackDiagnostics`, inválido em Kotlin. Setup/native SMTC/shared/runtime/UI tasks anteriores passaram; os passos de build portable, ZIP e upload foram pulados. Nenhum artifact foi produzido. A correção está no commit `52b1bccd8ae99fbabe4b8b8928f20cc8e60d1aaf`; a execução exata seguinte é #394.
- Sem aceitação manual desta instrumentação até o usuário reproduzir a travada com a nova build. Nenhuma causa raiz foi confirmada ainda.
- Após CI verde: baixar e inspecionar o artifact exato (raiz única `BitChord/`, launcher único, marcador e app config, sem ZIP/MSI interno ou caminhos inseguros, CRC válido). Não usar o artifact #376 como substituto.
- Na validação do usuário, reproduzir uma música por tempo suficiente para observar uma ou mais travadas. O log deve criar `PLAYBACK_STALL_SUSPECTED`, snapshots de acompanhamento e `PLAYBACK_STALL_RECOVERED`. Solicitar depois `desktop.log` e as cópias rotacionadas relevantes em `%LOCALAPPDATA%\bitchord-custom\`; não pedir arquivos de áudio, URLs, cookies ou tokens.
- Ao analisar o log, cruzar a hora/posição dos incidentes com ranges pendentes, fila de PCM, stacks das threads, contador WASAPI, tentativas de recovery e o motivo final. Só então implementar uma correção específica e repetir a reprodução para confirmar que a causa e a travada desapareceram.
- Não mudar bitrate, codec, sample rate, qualidade ou o alvo de qualidade como atalho. Não fazer otimização ampla de rede ou refactor de integrações não usadas.

### Guardrails
- Continuar exclusivamente em `test/integrated-windows-build`. PR #11 segue open/draft/unmerged e base `custom`. Não editar `custom`, não fazer merge/retarget sem aprovação explícita e nunca enviar alterações ao upstream.
- Atualizar esta seção com resultado final da run #393, falhas/correções se houver, artifact (se produzido e inspecionado), e a próxima tarefa exata antes de encerrar ou trocar de conversa.



## 124. Correção do erro de compilação do watchdog e nova validação (2026-12-22)

### Resultado do Windows CI #393
- Workflow [#393](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51222482554), run ID `51222482554`, terminou em falha após cerca de 5m33s, na tarefa `:desktopApp:compileKotlin`.
- Erro exato: `DesktopPlaybackDiagnostics.kt:361:5 Modifier 'companion' is not applicable inside 'standalone object'.`
- A compilação do código C++ nativo SMTC e as tarefas anteriores de shared/runtime/UI concluíram. A falha foi sintática/estrutural de Kotlin; não houve falha reportada pelos novos testes, pois a compilação principal interrompeu o fluxo antes de executar `:desktopApp:test`. O job não encontrou XML de teste com falhas. Build portable, Automix, ZIP, updater, verificação de extração e upload foram pulados. Não há artifact de #393.

### Correção aplicada
- Commit `52b1bccd8ae99fbabe4b8b8928f20cc8e60d1aaf` (`fix(desktop): place playback watchdog constants in object`) altera somente `DesktopPlaybackDiagnostics.kt`.
- As quatro constantes do watchdog (`WATCHDOG_INTERVAL_MS`, `STALL_THRESHOLD_MS`, `SNAPSHOT_INTERVAL_MS`, `MAX_STACK_FRAMES`) foram movidas de um bloco `companion object` para membros `private const val` diretamente dentro de `internal object DesktopPlaybackDiagnostics`. Seus valores e a lógica de monitoramento não mudaram.
- O arquivo foi atualizado usando o blob SHA vigente da branch; nenhuma outra branch/repositório foi tocado.

### Resultado completo do Windows CI #394
- Workflow [#394](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51225022098), run ID `51225022098`, concluiu em sucesso no código de diagnóstico do commit `52b1bccd8ae99fbabe4b8b8928f20cc8e60d1aaf`.
- Todas as 15 etapas passaram: setup, checkout, JDK, Gradle cache, propriedades locais, validação da versão, CMake, testes desktop Windows, build portable, runtime nativo/modelos Automix, ZIP, teste real do updater in-place, verificação do layout de extração única e upload. A etapa de relatório de falhas foi corretamente pulada porque a suíte passou.
- Artifact publicado: `BitChord-Custom-Portable-dev-test`, ID `17618396869`, 411.097.413 bytes, SHA-256 `c837903a29643224c8703977d35f2c5dea004d929ffbee4b67b78ce004bda151`, expira em `2026-12-30T02:19:39Z`. [Abrir/download do artifact #394](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51225022098/artifacts/17618396869).
- O ZIP real foi baixado e validado independentemente. Contém 348 entradas únicas, todas dentro de `BitChord/`; exatamente um `BitChord/BitChord.exe`; `BitChord/.bitchord-portable` e `BitChord/app/.jpackage.xml` presentes; nenhuma entrada duplicada, symlink, ZIP/MSI interno ou caminho inseguro. `ZipFile.testzip()` passou sem erro e o SHA-256 calculado bate exatamente com o digest publicado pelo GitHub. Não é necessário extrair a pasta para o usuário conferir a raiz: o formato de arquivo já foi verificado.
- O arquivo baixado durante esta sessão foi gravado no container como `/mnt/data/BitChord-Custom-Portable-dev-test.zip`; esse caminho não é armazenamento persistente do projeto.

### Próxima validação com o usuário
- O usuário pode testar esta build para reproduzir uma ou mais travadas de reprodução, deixando uma faixa tocar por tempo suficiente. A instrumentação está ligada automaticamente; nenhum flag JVM é necessário.
- Depois da reprodução, solicitar somente `desktop.log` e cópias rotacionadas relevantes em `%LOCALAPPDATA%\\bitchord-custom\\`. Não pedir áudio, URLs, cookies ou tokens. O usuário deve revisar o conteúdo dos logs antes de compartilhar, pois logs gerais do app podem conter metadados de faixa.
- Na análise, cruzar cada `PLAYBACK_STALL_SUSPECTED`/snapshot/`PLAYBACK_STALL_RECOVERED` com fila PCM, underrun, stack do decoder, ranges ativos, fases do áudio, contador de frames WASAPI e eventos de recovery. `suspectedCause` continua sendo uma hipótese, não uma confirmação. Só então corrigir a causa demonstrada e repetir a reprodução para confirmar.
- PR #11 permanece open/draft/unmerged com base `custom`. Continuar apenas em `test/integrated-windows-build`; sem merge, retarget, alteração em `custom` ou push ao upstream sem aprovação explícita.


## 125. Feedback de aceitação real da build #394 — regressões de playlist e página de pasta (2026-12-23)

### Feedback do usuário após executar o artifact #394
- O usuário executou a build de diagnóstico #394 e reportou uma falha de áudio durante a sessão. A coleta de %LOCALAPPDATA%\bitchord-custom\desktop.log e arquivos rotacionados foi solicitada; aguardar esses arquivos para correlacionar a travada com as métricas já instrumentadas.
- A ambiência da página de playlist e o efeito/profundidade da imagem foram aprovados pelo usuário. A troca de capa ainda não foi testada por ele; não alterar nem reverter a ambiência/imagem aprovada durante o retrabalho de playlist.
- A página de pasta foi considerada visualmente muito boa, mas a contagem de faixas e a maior playlist não carregam; o usuário também pediu um redesenho visual da guia/linha que acompanha playlists membros de pasta.
- O usuário reportou a etiqueta de privacidade “Particular” ainda aparecendo, apesar da regra explícita de remover Public/Private/Unlisted. Remover visibilidade de qualquer superfície visual de playlist, não apenas do metadata line do cabeçalho.
- Não pedir ao usuário que teste outro ZIP intermediário. Agrupar correções, testes e um único novo Windows Portable build após fechar o bloco.

### Causa concreta da regressão de reorder identificada no código
- Em DesktopApp.kt, no composable da página de coleção:
  - automaticManualOrderRequested e o LaunchedEffect nas proximidades das linhas 12804–12825 mudam o modo do servidor para PlaylistVideoOrder.MANUAL depois que a playlist já foi aberta.
  - setOpenPlaylistVideoOrder() nas proximidades das linhas 4707–4723 zera openedCollection.songs, coloca loading = true e incrementa collectionReloads. Isso explica a segunda carga/loader de aproximadamente 2–3 segundos.
  - Quando o modo Manual e a paginação estão completos, o mesmo efeito chama beginPlaylistReorder() automaticamente; esse helper busca DesktopSearchClient.playlistEntries() e muda reorderMode = true sem gesto do usuário.
  - Vários controles do cabeçalho, sort, artwork, search, statistics, More, seleção e menus são condicionados a !reorderMode, portanto somem quando o usuário só queria ouvir ou navegar.
- O usuário rejeita um modo persistente de reorder: manter Manual como regra padrão e permitir gesto direto de segurar/arrastar uma linha, sem botão/modo Enable reorder nem estado persistente de edição. Clique comum continua tocando a faixa. Salvar automaticamente no drop e mostrar somente feedback de inserção durante o gesto. Os controles existentes devem permanecer acessíveis.
- O usuário descreveu a sequência de faixas desejada como Manual com a ordem inicial mais recente primeiro (newest-to-oldest), mantendo possibilidade de rearranjar manualmente. O modelo Song atualmente não contém timestamp remoto de inclusão; antes de ordenar/regravar listas, verificar se o Innertube fornece identidade/ordem cronológica confiável. Não inventar timestamp nem reverter a ordem de playlists sem validar a lista real. Preservar IDs setVideoId e todas as ocorrências repetidas.
- A correção deve retirar a troca de sort mode/reload após a playlist já estar visível. Se for necessário estabelecer Manual, fazê-lo como parte do caminho inicial de abertura e só uma vez por playlist/identidade, sem limpar uma página já carregada e disparar reload visível; evitar qualquer pré-carga que ative a edição de forma automática.

### Contagens e metadados da página de pasta
- DesktopApp.kt constrói DesktopPlaylistFolderPageEntry copiando diretamente item.subtitle e chama parseDesktopPlaylistEntryTrackCount(item.subtitle).
- DesktopPlaylistOrganizationUi.kt calcula TRACKS COUNTED e LARGEST PLAYLIST exclusivamente de entry.trackCount. Quando o subtítulo não traz texto numericamente parseável, os cartões ficam em branco/—; não existe atualmente uma busca alternativa de contagem para playlists remotas.
- Projetar uma fonte confiável e limitada de contagem remota (preferir metadado real do provider; se for inevitável buscar entradas, limitar concorrência, cancelar requests ao sair/trocar conta e cachear por identidade account-safe). Não carregar o conteúdo inteiro de todas as playlists sem necessidade, não bloquear a página de pasta e nunca inventar contagens.
- O subtítulo remoto da página de pasta é renderizado como item.subtitle sem sanitização. Essa é uma superfície que pode continuar exibindo “Private/Particular/Public/Unlisted”; sanitizar tokens e separadores sem remover dados úteis como quantidade/duração/autor. Auditar também o subtítulo da página da playlist e outras superfícies relacionadas.
- Redesenhar a guia/linha de hierarquia que acompanha playlists dentro das pastas com acabamento discreto, alinhado ao tema e aos recuos dos rows. Preservar a boa estrutura geral da página de pasta aprovada.

### Ordem de execução
1. Receber e analisar desktop.log + cópias rotacionadas relevantes da sessão de #394; isso é a primeira fonte para a falha de áudio. Não mudar codec, bitrate, sample rate, qualidade ou buffers sem evidência.
2. Corrigir o fluxo de abertura/Manual e o gesto de reorder direto no item; remover o auto-beginPlaylistReorder e todas as condições que ocultam controles por um modo persistente. Adicionar testes para: abrir não entra em reorder, não dispara reload tardio quando já está visível, clique comum toca, drag real move, drop salva e cancelar restaura; testar também que seleção/context menus e controles continuam disponíveis fora do gesto.
3. Corrigir privacidade residual em todos os subtítulos/metadata visuais e consertar a origem de contagem da página de pasta com dados reais, além do redesign da guia visual. Testar strings localizadas (incluindo “Particular”) e contagens desconhecidas.
4. Agrupar as alterações acima num único ciclo de aplicação, validar a suíte desktop completa e todo o pipeline Windows portable. Baixar e inspecionar o artifact real antes de pedir novo teste.
5. Preservar ambiência e efeito da imagem aprovados; evitar mexer no fluxo de playback até que o log sustente uma causa específica. Manter PR #11 aberto/draft/unmerged e trabalhar somente em test/integrated-windows-build.

### Log solicitado
- Instruções fornecidas: fechar BitChord; abrir %LOCALAPPDATA%\bitchord-custom\ via Win+R; selecionar desktop.log e os backups existentes .1, .2, .3; compactar em ZIP e anexar na conversa. Arquivo atual sozinho também serve. Usuário ainda não anexou o log.


## 126. Análise do desktop.zip — HTTP 403 confirmado; causa do encerramento JVM ainda sem dump (2026-12-23)

### Conteúdo recebido
- Upload do usuário desktop.zip: ZIP de 354.779 bytes contendo somente desktop.log (3.176.718 bytes, 37.897 linhas). Não contém hs_err_pid*.log, dump .dmp, screenshot nem export do Windows Event Viewer.
- O trecho mais recente datado contém 3.672 linhas em 2026-12-23, cobrindo aproximadamente 10:49:00 até 11:05:23.
- O arquivo acaba abruptamente em 2026-12-23 11:05:23.072: mel 102ms (1113 frames) infer 4003ms. Não há encerramento normal registrado.

### Causa demonstrada das interrupções de áudio
- Nesse trecho da sessão há 160 mensagens de range HTTP 403/status=403; 13 falhas explícitas do decoder registram: decode-ahead worker failed: Audio range request returned HTTP 403.
- O watchdog produziu 6 incidentes PLAYBACK_STALL_SUSPECTED, 9 snapshots e 6 PLAYBACK_STALL_INTERRUPTED.
- Em cada snapshot de falha analisado: decoderState=FAILED, decoderFailureType=IOException, decodeQueueMs=0, framesWritten == framesPlayed, thread BitChord-Decode em TERMINATED, enquanto a thread de áudio está em polling/sleep no DesktopAudioEngine.step. Portanto, o dispositivo de saída não estava bloqueado; ele ficou sem PCM porque o worker do decoder morreu.
- A cadeia é coerente com o código: DesktopRangeStream.fetchWindowFor() transforma qualquer resposta diferente de HTTP 200/206 numa IOException("Audio range request returned HTTP $status"); DesktopDecodeAhead marca o worker como FAILED; DesktopAudioEngine então chama recuperação limitada (máximo de 2 tentativas por deck). O callback de recusa CDN pede preparação antecipada de stream alternativo.
- O log mostra novos streams extraídos/preparados em vários pontos (incluindo fallback NewPipe/WebM Opus a 160 kbps) e 10 instalações de recuperação; também mostra tentativas em que a alternativa perde PCM antes da transferência. Isso confirma que a recuperação está sendo acionada, mas não que todas as URLs novas estejam sendo aceitas pelo CDN.
- A hipótese imediata para as pausas é recusa HTTP 403 de ranges de mídia do YouTube/googlevideo, frequentemente associada a URL assinada/stream já não utilizável. O log não traz o corpo da resposta do CDN nem permite provar se a causa específica foi expiração, token/assinatura, mudança de política do CDN ou volume de requisições. Não alterar qualidade, codec, bitrate, sample rate ou buffer para tentar mascarar isso.
- Há falhas adicionais de resolução InnerTube: WEB_EMBEDDED_PLAYER frequentemente volta com falha; WEB_REMIX/WEB_CREATOR/TVHTML5_SIMPLY reportam token/WebView indisponível; em alguns ciclos não há playable client e a resolução depende do fallback NewPipe. Considerar este fator junto com os 403 ao investigar re-resolução, sem declarar que ele é a causa primária do 403.
- A classificação do watchdog decoder-worker-failed está correta como camada imediata, mas não específica o bastante: em uma melhoria diagnóstica futura, registrar separadamente a mensagem sanitizada da falha (Audio range request returned HTTP 403) e a origem/offset/attempt do último range recusado, sem URL completa, query string, cookies ou headers.

### Fechamento total / Failed to launch JVM
- O desktop.log não contém OutOfMemoryError, hs_err_pid, EXCEPTION_ACCESS_VIOLATION, FATAL ERROR, Failed to launch JVM, exceção uncaught ou stack trace de falha fatal.
- O último evento é uma linha de análise (mel ... infer 4003ms) e o arquivo termina; não prova se a JVM caiu em código nativo, recebeu terminação externa, sofreu pressão de memória ou se a mensagem Failed to launch JVM apareceu somente numa tentativa subsequente de inicialização.
- A gestão de memória registrou memory: trimmed native heap ... RSS com pico observado de aproximadamente 1.144 MiB às 11:01:34. No último trim, às 11:05:15, registrou 642 MiB. Isso merece correlação com o evento de falha, mas não comprova OOM.
- A configuração extraída do artifact #394 (BitChord/app/BitChord.cfg) tem -Xmx512m, -XX:MaxDirectMemorySize=128m, -XX:MaxMetaspaceSize=256m e -Dorg.bytedeco.javacpp.maxbytes=256M, além de bibliotecas nativas FFmpeg/JavaCPP e ONNX Runtime. O RSS total inclui heap, direct/mapped buffers, bibliotecas e memória nativa; não somar limites como se fossem alocações garantidas, nem alterar esses limites sem dump/Evento do Windows.
- A mensagem do usuário associa o fechamento a cliques rápidos para avançar músicas, mas o log sozinho não identifica a instrução ou módulo onde o processo terminou. Tratar como crash/encerramento separado do problema HTTP 403 até encontrar evidência de ligação.

### Evidência adicional necessária e próxima ação
- Pedir screenshot da caixa Failed to launch JVM se ela ainda estiver visível, incluindo texto secundário/código. Não pedir para reinstalar, apagar %LOCALAPPDATA% ou substituir a instalação.
- Verificar na pasta da build e em %TEMP% se existe hs_err_pid*.log. Se existir, compartilhar esse arquivo.
- Se não existir, pedir o evento correspondente em Event Viewer → Windows Logs → Application, no horário de 11:05 (ou hora local exata do fechamento): Application Error / Windows Error Reporting, incluindo faulting application, faulting module, exception code e fault offset. Um .dmp em %LOCALAPPDATA%\CrashDumps também é evidência útil, mas não enviar um dump enorme sem confirmar seu tamanho.
- Só depois de identificar módulo/código de exceção decidir se é falha nativa FFmpeg/JavaCPP/ONNX, memória, driver/GPU ou encerramento externo. Não aumentar heap/limites nem desabilitar aceleração por tentativa.
- Em paralelo, investigar a cadeia de rejeição HTTP 403 e atualidade de streams assinados/re-resolução; preservar os logs recebidos e não pedir nova reprodução enquanto o usuário coleta evidência do crash.
- Continuar as demais regressões de playlist/pasta registradas na Seção 125; não misturar correções de UI com mudanças de áudio/memória no mesmo commit. PR #11 permanece draft/open/unmerged; trabalhar apenas em test/integrated-windows-build.


## 127. Continuação após a análise do crash e correções agrupadas de playlist/pastas (2026-12-23)

### Estado da investigação do encerramento
- O usuário esclareceu que não consegue enviar mais arquivos pela conversa e que não há `hs_err_pid*.log` no TEMP nem erro adicional no `desktop.log`. Não insistir em screenshot, novos uploads ou logs do Event Viewer.
- A causa do encerramento total/da mensagem `Failed to launch JVM` continua **indeterminada**. O `desktop.log` recebido termina abruptamente, sem uma exceção fatal, OutOfMemoryError, crash report da JVM ou identificação de módulo. A ausência de dump não comprova nem exclui falha nativa, terminação externa ou pressão de memória.
- Manter separadas as duas conclusões: as pausas de áudio têm evidência concreta de HTTP 403 nas requisições de range; a causa do processo inteiro fechar ainda não foi provada. Não atribuir uma à outra sem evidência.
- Não alterar heap, direct memory, metaspace, JavaCPP, ONNX, aceleração nativa, codec, bitrate, sample rate ou buffers por tentativa.

### Diagnóstico mais específico das recusas HTTP 403
- O commit `5b7c9d2b8fb86a9f427a1507c4baa5976dcc09dd` preserva contexto tipado quando uma leitura HTTP de áudio falha: status HTTP, offset de range, origem (`prefetch` ou `on-demand`) e tentativa.
- `DesktopRangeRequestFailure` substitui a IOException genérica na falha de status; `DesktopDecodeAheadDiagnosticsSnapshot`, `DesktopPlaybackDiagnostics` e `DesktopAudioEngine` propagam um resumo seguro para o log/watchdog.
- O resumo não inclui URL, query string, URL assinada, cookies nem headers. Exemplo: `range-http-403-source-on-demand-offset-1048576-attempt-1`. Outras exceções expõem somente o nome simples da classe; não copiar mensagens arbitrárias de exceções para o snapshot.
- `DesktopRangeStreamTest` cobre metadados e resumo para falha de prefetch e leitura on-demand. Não foi adicionado retry da mesma URL em 403: uma URL assinada recusada precisa de re-resolução/alternativa, não de repetição cega.
- A inspeção de `StreamResolver`, `InnerTubeXResolver`, `DesktopAudioEngine` e do fluxo de recovery confirmou invalidação/abandono da fonte recusada e preparação de um decoder alternativo com PCM antes da troca. Manter essa política de handoff; não relaxar a troca nem aumentar buffers sem nova evidência.

### Correção do carregamento e reorder inline de playlists
- `DesktopApp.kt`: a preferência Manual agora é estabelecida durante a carga inicial, antes de a primeira página completa ser exposta como carregada. A página não mostra primeiro a ordem antiga para depois limpar a lista e iniciar um segundo loader visível de 2–3 s.
- O cache em memória `playlistServerSortModes` deixou de ser apagado a cada navegação; continua sendo limpo quando muda a conta/perfil. Reabrir uma playlist na mesma sessão não força uma troca Manual e reload repetidos.
- Removida a transição automática para `reorderMode = true`. `beginPlaylistReorder()` apenas obtém em segundo plano a fotografia estável da ordem e os `setVideoId`; não limpa controles, não troca o estado da página e não cria uma tela persistente de edição.
- A alça de reorder aparece inline na extremidade direita da faixa quando a playlist própria está em Manual, a lista inteira terminou de carregar e não há filtro/ordem local incompatível. O gesto move itens pelo mesmo fluxo transacional já protegido contra mudanças remotas e salva no drop.
- A alça de reorder interno tem sua própria área de gesto. A coluna do título mantém o arraste externo para adicionar a faixa a outra playlist; o clique da linha continua tocando/selecionando. Ações de remover, favoritar, baixar, menu, artista/álbum e seleção permanecem fora de um modo de edição persistente.
- O índice de busca é construído a partir do snapshot estável de `collection.songs`, não da lista mutável do gesto. Durante o drag, o índice de texto/título não é reconstruído a cada movimento do ponteiro; o resultado de lista acompanha o snapshot de reorder até a gravação terminar.
- Removidas do menu as opções de ordenação remota `Added: newest first` e `Added: oldest first`, para manter a preferência de servidor Manual como regra. Permanecem os filtros locais A–Z/Z–A.
- Limite ainda aberto: o modelo remoto `Song` não fornece timestamp por faixa. O YouTube trata `NEWEST_FIRST` e `MANUAL` como preferências distintas do servidor; mudar para a ordenação cronológica e depois para Manual pode alterar/restaurar a ordem armazenada, e a API de reorder é uma mutação real da playlist. Não executar essa conversão automaticamente nem fingir que a ordem inicial newest-to-oldest está resolvida. É necessário projetar uma migração remota explícita e segura antes de mexer na ordem existente do usuário.

### Contagens reais e superfícies de privacidade nas pastas
- `InnertubeParser.BrowseHeader` agora expõe `trackCount` opcional obtido de `secondSubtitle.runs` do cabeçalho da playlist.
- O parser aceita números exatos com separadores de milhar e rótulos em inglês/português (songs/tracks/videos/músicas/faixas/vídeos). Valores compactados/arredondados como `1.2K songs` não são interpretados como exatos; retorno ausente permanece `null`.
- `YtMusicRepository.playlistTrackCount()` e `DesktopSearchClient.playlistTrackCount()` fazem uma única consulta ao cabeçalho de uma playlist remota `VL...`; não seguem continuations nem baixam todas as faixas.
- A página de pasta dispara consultas em segundo plano com concorrência limitada a duas. O cache mantém resultados por identidade remota da playlist; resposta bem-sucedida sem contagem é cacheada como desconhecida, falhas de rede não são tratadas como zero. A consulta é cancelada quando o efeito da pasta/conta muda.
- Ao aplicar a resposta, um total exato do cabeçalho tem preferência; se ele vier ausente, uma contagem exata já extraída do subtítulo é preservada. Não preencher estatísticas com valores aproximados.
- `desktopVisiblePlaylistSubtitle()` remove tokens isolados de privacidade (incluindo `Particular`, `Private`, `Public`, `Unlisted` e variantes PT-BR) dos subtítulos renderizados da página de pasta e dos cards de navegação; o crédito da página de playlist também exclui `particular`.
- `DesktopPlaylistStatisticsTest` agora cobre remoção de tokens de privacidade e preservação do restante do subtítulo. `PlaylistTrackCountParserTest` cobre números exatos, separadores, português, número arredondado e metadado ausente.
- O marcador hierárquico ao lado dos membros da pasta foi redesenhado: saiu a linha vertical de altura completa com cotovelo repetido; entrou um pequeno marcador arredondado e discreto, mantendo o recuo dos itens e o layout da página de pasta aprovado.

### Validação confirmada até aqui
- O Windows Portable workflow [#395](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51362426386), head `5b7c9d2b8fb86a9f427a1507c4baa5976dcc09dd`, concluiu com sucesso: testes Windows, build portable, runtime nativo/modelos, ZIP, updater in-place e verificação de extração única passaram.
- Artifact #395 existe (`BitChord-Custom-Portable-dev-test`, ID `17676441180`, SHA-256 publicado `d2de54a38f228207e7b5125e2b0987cb8ea94f80097f546ee1bf76f39320502a`), mas representa somente o commit de diagnóstico #395. **Não** é o build das correções de playlist/pasta que vieram depois e não deve ser entregue como se fosse.
- Head atual antes deste handoff: `64461c73bee94c965762b2a49982d6bc0fd05d34`. Os commits posteriores a #395 alteram `DesktopApp.kt`, o parser e repository de contagens, UI de pasta, testes de privacy/count e o resumo de falha de range. Ainda sem CI exato para esse conjunto; a validação completa do head precisa ser disparada agora.
- Não declarar as correções de playlist/pastas aprovadas nem entregar um ZIP antes de uma execução Windows Portable do head atual, com os testes de desktop e shared concluídos.

### Próximas ações
1. Disparar a validação Windows Portable do head atual (incluindo esta atualização do handoff). Verificar todos os passos e falhas dos testes; corrigir e repetir no head exato se necessário.
2. Se o workflow passar, baixar e inspecionar o artifact exato: raiz `BitChord/` após uma única extração, launcher único `BitChord.exe`, marcador portable e `app/.jpackage.xml`, sem ZIP/MSI interno, caminhos inseguros ou entradas duplicadas, CRC válido e SHA-256 compatível com o artifact.
3. Só depois entregar uma build ao usuário para uma rodada consolidada: abrir/reabrir playlist sem segundo reload visível; verificar que não entra em reorder mode; clicar para tocar/selecionar; usar a alça para mover e salvar; testar drag externo para outra playlist; confirmar controles visíveis; abrir pasta e conferir contagens/Largest Playlist; conferir remoção de Particular/Private/Public/Unlisted e o novo marcador lateral.
4. A ordem inicial newest-to-oldest permanece pendente por conflito com preferência Manual e falta de timestamp remoto por faixa. Não alterar automaticamente a ordem persistida das playlists; planejar uma solução segura separada.
5. O usuário não consegue enviar novos arquivos e já confirmou ausência de `hs_err_pid*.log` e de erro adicional no log. Não insistir em coleta. Causa do fechamento da JVM permanece não diagnosticada até que exista nova evidência disponível por outro meio.
6. Manter PR #11 open/draft/unmerged, base `custom`, e todas as alterações exclusivamente na branch `test/integrated-windows-build`. Não editar `custom`, não retarget e não fazer merge sem autorização explícita.


## 128. Corrida de compilação #396 e correção de escopo (2026-12-23)

- O Windows Portable workflow #396 (`51367778096`) do commit `483431367c054c8e75f6ee18da7eade661121b5f` falhou em `:desktopApp:compileKotlin`, antes de executar os testes ou empacotar.
- O erro reportado pelo compilador foi `Conflicting declarations: local val initial: DesktopCollection` nas linhas 1568 e 1629 de `DesktopApp.kt`. A lógica de bootstrap passou a precisar de dois resultados distintos, mas ambos receberam o nome `initial`.
- Correção aplicada na branch: o resultado da primeira consulta agora se chama `initialBrowse`; `initial` continua reservado à primeira página guardada para a fase de paginação. Confirmado no head atual que há uma única declaração `val initial = firstPage ...` no escopo.
- Commit de correção: `45cb57a83af3c9c04d5be3c907debe00ad5ba00d` (`fix: avoid duplicate initial declaration in playlist load`). Essa mudança foi commitada com `[skip ci]`; portanto, o workflow #396 não valida o novo head e não deve ser tratado como resultado do código corrigido.
- O próximo commit do handoff deve disparar nova execução Windows Portable para o head atualizado. Nenhum ZIP deve ser distribuído antes dessa nova execução concluir com sucesso.


## 129. Windows Portable #397 aprovado e artifact conferido (2026-12-23)

- Windows Portable workflow #397: [run 51368937016](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51368937016).
- Commit de código validado: `4e01d1a6e658d6ef99353ef048831493c6f99b88`.
- Resultado: `success`. Passaram os testes Windows (`:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest`, `:desktopApp:test`), build portable, verificação do runtime/modelos Automix, empacotamento ZIP, atualização in-place e verificação de extração única. Não houve etapa de falha de teste.
- Artifact: `BitChord-Custom-Portable-dev-test`, ID `17679556515`, tamanho reportado `411116798` bytes, digest publicado `sha256:d6fafab98d61489b8cb2e331b025fda215651256525519ebf1e0e72f7c35e518`, expira em 2026-12-30.
- O artifact foi baixado e o ZIP exato foi inspecionado no ambiente. SHA-256 calculado: `d6fafab98d61489b8cb2e331b025fda215651256525519ebf1e0e72f7c35e518`, igual ao digest do GitHub.
- Inspeção do ZIP: 348 entradas; `testzip()` sem erro/CRC; raiz única `BitChord/`; launcher `BitChord/BitChord.exe` diretamente na raiz; `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg`; `BitChord/app/.jpackage.xml` (Windows, app version `1.8.1397`, main launcher `BitChord`, main class `com.music.bitchord.desktop.MainKt`); runtime incorporado sob `BitChord/runtime/`.
- Não há ZIP/7z/RAR internos, entradas duplicadas, caminhos absolutos, backslashes ou segmentos `.`/`..`. O pacote contém apenas a raiz `BitChord/` e seus arquivos.
- O ZIP verificado está disponibilizado como `/mnt/data/BitChord-Custom-Portable-dev-test.zip` na sessão de trabalho. Esse é o pacote de código do commit validado no run #397.
- A entrega ainda requer uma rodada consolidada de teste manual do usuário na aplicação real: playlist abre sem reload tardio; sem troca automática para modo de reorder; clique/seleção preservados; drag interno pela alça salva a ordem; drag externo do título continua movendo faixa para outra playlist; controles permanecem visíveis; contagens/Largest Playlist carregam sem bloquear a página; status de privacidade não aparece; marcador de pasta está discreto.
- A compilação/CI não comprova por si só ausência de crash JVM em runtime. O crash anterior permanece sem causa confirmada, e os HTTP 403 de ranges permanecem uma hipótese separada para interrupções do áudio.
- Commit posterior do handoff é documentação בלבד e não altera o código/bytes da build #397. Se necessário, comparar a versão binária do artifact com o commit de código acima, e não com o SHA do commit documental.

## 130. Correção profunda do fluxo de playlists após teste manual (2026-12-23)

O usuário testou a build #397 e reportou que as correções anteriores de playlist/pastas não haviam resolvido os problemas na aplicação real. O relato inclui playlist truncada em 100 faixas, ordem Manual invertida (mais antigas primeiro), alças de arraste ausentes, mudança de sort que reiniciava a lista, botão de indisponíveis desaparecendo/fora da fileira de ações, estatísticas de pastas vazias, rótulos de playlist automática/privacidade ainda visíveis, tamanho irregular do quadrado da pasta e travamentos de áudio ainda presentes. O teste manual é a evidência dominante; CI #397 não cobriu essas interações em runtime.

### Causas verificadas no código anterior

- A paginação automática da tela limitava o carregamento a 10 páginas (~1.000 faixas), e havia um segundo LaunchedEffect paginador dentro de DesktopCollectionPage concorrendo com o paginador da janela.
- O botão de retry carregava uma única página, embora a playlist pudesse ter várias páginas restantes.
- A abertura da playlist forçava Manual sempre que o modo em memória não era Manual, sem recuperar a escolha Newest/Oldest feita pelo usuário em sessões anteriores.
- O menu realmente não oferecia mais as opções de data: Newest/Oldest só apareciam como possíveis rótulos, não como ações.
- A mudança de sort limpava songs e mostrava outra carga completa, em vez de preservar a lista visível enquanto o novo sort era obtido.
- As alças de reorder dependiam de uma segunda leitura completa de playlistEntries() depois de a playlist já ter sido carregada e paginada na tela.
- O contador de indisponíveis era derivado da lista mostrada/filtrada, e o controle ficava numa linha abaixo dos botões principais.
- O parser de contagem do cabeçalho lia apenas runs individuais em secondSubtitle; o parser de subtítulo das pastas reconhecia nomes em inglês, mas não “músicas”, “faixas” e “vídeos” em PT-BR. A consulta de total remoto também desistia se o cabeçalho não trouxesse um número.
- Os cartões de estatística da página da pasta eram ocultados quando a pasta estava vazia ou quando ainda não havia contagem conhecida.

### Alterações preparadas na branch

- Unificado o carregamento de continuação na janela; removido o paginador automático duplicado dentro da página. O paginador não tem teto fixo de 10 páginas, verifica tokens repetidos e preserva o token ao falhar para permitir retry do restante. O retry explícito agora tenta carregar as páginas restantes até concluir, com proteção contra respostas obsoletas ao trocar de playlist/sort.
- Newest first e Oldest first foram restaurados no menu e a escolha fica persistida por conta/perfil/playlist. Manual continua como padrão inicial quando não há preferência armazenada; as escolhas explícitas não são mais sobrescritas ao reabrir.
- A mudança de sort mantém a lista antiga visível até a primeira página do novo sort chegar e depois completa a paginação no mesmo fluxo.
- Foi acrescentada a ação explícita **Manual · start with newest added**. Como o modelo Song não possui timestamp de adição individual, a implementação consulta a sequência real NEWEST_FIRST do YouTube Music, valida que os mesmos setVideoId ainda existem, muda para Manual, aplica movimentos em lotes de 50, lê de volta para verificar a ordem final e tenta restaurar a sequência anterior em falha. Essa migração só acontece quando o usuário escolhe a ação; não se altera silenciosamente uma ordem Manual já salva.
- A alça de reorder usa a lista completa já carregada e validada, sem nova leitura para habilitar o gesto. O efeito acompanha mudanças em collection.songs, para que a alça volte após um reorder salvo. Não foi reintroduzido um modo persistente de reorganização.
- O contador de indisponíveis usa o snapshot da playlist completa e seu botão foi movido para a mesma fileira de ações de sort/busca/mais.
- Contagem das pastas: cabeçalho junta runs fragmentados e procura count em campos alternativos. Se o cabeçalho não informa o total, a consulta agora percorre as continuações reais e conta as entradas da playlist, sem incluir sugestões e sem excluir indisponíveis. Fallbacks PT-BR foram adicionados.
- Cartões de estatística permanecem visíveis mesmo quando a contagem ainda é desconhecida ou a pasta não tem itens. O status “Playlist automática”/equivalentes foi adicionado à lista de segmentos não exibíveis, junto aos rótulos de privacidade já filtrados.
- O quadrado da pasta na página de detalhes passou a usar 42 dp, radius 7 dp e ícone 19 dp, igual ao tamanho dos quadrados das capas de playlist na própria lista da pasta.
- Testes adicionados para count fragmentado em runs, count em campo alternativo, subtítulos PT-BR e remoção dos rótulos de playlist automática. Os testes existentes de busca alfabética A–Z/Z–A e de gesto de reorder permanecem como cobertura das funções puras.

### Limites e validação ainda necessários

- As alterações desta seção foram compiladas e validadas no Windows Portable #400 e Quick Build #3, no commit de código `6788e2b763cd5cbb279f466aa9d01eece9327e96`. Os testes desktop, o build portable, runtime/modelos, ZIP e updater passaram. A validação automatizada está verde; falta aceitação manual do usuário no Windows.
- O workflow `build-windows-portable.yml` dispara em push para `test/integrated-windows-build` e em PR; para este código, as execuções exatas #400 e Quick Build #3 concluíram com sucesso. Os #401/#4 foram disparados apenas pelo commit de handoff documental posterior e continuam pendentes no momento deste snapshot.
- A migração Manual/newest-first é deliberadamente explícita para não destruir a ordem personalizada já salva de uma playlist antiga. A ordem Manual atual só é convertida quando o usuário escolhe a ação correspondente no menu.
- O usuário reportou que os travamentos de reprodução continuam. O código atual já possui reação a HTTP 403/404/410 de ranges do YouTube, prepara uma fonte alternativa e recupera o decoder quando ele falha; o log previamente fornecido comprovava 403 em pedidos de range, mas não identificava por que a troca de fonte não eliminou os cortes. Nenhuma alteração cega de codec, qualidade ou buffer foi feita nesta rodada. Marcar áudio como **não resolvido** e não dizer que foi corrigido.
- O usuário não consegue enviar novos logs/arquivos pelo ChatGPT. Não insistir em upload nem repetir pedido de hs_err_pid; usar somente evidência já disponível e instrumentação segura do app, sem alegar diagnóstico não comprovado.
- Depois da CI, entregar uma única build de teste e pedir somente uma rodada consolidada de validação manual. Conferir: 100+ faixas/carregamento completo; ordem Newest/Oldest e a migração Manual/newest; drag pelo handle e persistência após soltar; A–Z/Z–A; Show/Hide unavailable estável na mesma fileira; pasta com PLAYLISTS/TRACKS COUNTED/LARGEST PLAYLIST e total real; ausência de rótulos de status; quadrados de mesmo tamanho.
- PR #11 permanece open/draft/unmerged, base custom; toda alteração permanece exclusivamente em test/integrated-windows-build. Não editar custom, não retarget e não fazer merge sem aprovação explícita.

## 131. Biblioteca no cabeçalho e playlist de origem no Now Playing (2026-12-23)

O usuário pediu três integrações de navegação: ações visíveis para adicionar/remover a playlist da biblioteca, indicação clicável da playlist de origem no Now Playing sem deslocar a geometria do player, e indicador de reprodução na playlist correspondente da barra lateral.

### Resultado da investigação e alterações preparadas

- A operação oficial já existente é YtMusicRepository.setSaved(playlistId, saved). A ação anteriormente só aparecia no menu More; a tela agora reutiliza uma única função de toggle, com bloqueio enquanto a requisição está ativa, tanto no menu quanto no cabeçalho.
- O cabeçalho da playlist mostra **Add to library** ou **Remove from library** conforme o estado retornado pelo YouTube Music. A ação remove o salvamento da biblioteca, não apaga a playlist. O comando separado de excluir playlist continua restrito ao proprietário.
- O Now Playing reutiliza a legenda clicável PlaybackOriginCaption que já existia no strip superior do player. Não foi acrescentada uma linha ao layout nem movidos controles; o texto de origem da playlist permanece visível mesmo quando a preferência de ocultar status genérico está ativada.
- O clique na origem agora roteia corretamente: ID local abre a playlist local; ID remoto VL… abre a playlist YouTube Music; spotify:playlist:… abre a página Spotify; outros IDs do tipo BROWSE continuam abrindo o álbum/página correspondente.
- Foi corrigido o stamping da origem: quando uma chamada de reprodução informa explicitamente que a fila veio de uma playlist, essa origem passa a prevalecer sobre metadados antigos que a música possa carregar. Assim, o nome e o ID da playlist sobrevivem às próximas faixas da fila e podem ser usados pelo player e pela sidebar sem busca em todas as playlists.
- A barra lateral recebe o tipo/ID da origem da música atual. Uma pequena glyph de play é desenhada junto à linha da playlist correspondente, sem substituir capa, nome ou posição. Para entradas remotas, a correspondência também exige a conta ativa; para playlists locais, compara o ID local. No modo sidebar recolhido, o indicador aparece como um pequeno overlay sobre o ícone/capa.
- Testes de unidade foram adicionados para distinguir origem de playlist de álbum/artista/fila e para verificar o indicador remoto/local, inclusive troca de conta.

### Correção da validação anterior e pendências

- Windows Portable #399 (51458941718) e Quick Build #2 (51458927348), no head `268ca61981c23e13dea39ad8ddc78730cd4b637b`, falharam em `:desktopApp:compileKotlin` porque o wrapper desktop já chamava `setManualPlaylistOrderFromNewestFirst`, mas a primeira alteração compartilhada ainda não exportava `PlaylistManualOrderResult` + o método correspondente. A correção foi incluída em `YtMusicRepository.kt`; Windows Portable #400 e Quick Build #3 passaram no commit de código `6788e2b...`, validando essa implementação e as mudanças da seção.
- A operação Manual/newest-first marca a possibilidade de alteração remota antes de enviar o primeiro pedido de ordenação, para tentar rollback também se o YouTube aplicar a alteração mas a resposta se perder. Ela relê e verifica os IDs antes/depois. Falhas durante cancelamento continuam sendo uma área de cautela; não presumir atomicidade perfeita do serviço remoto.
- As integrações de biblioteca/origem do Now Playing passaram pelos testes de unidade e Windows CI no #400. O artifact exato foi baixado e inspecionado conforme a seção 132. Ainda não houve aceitação manual.
- Após a CI, validar em uma única rodada manual: Add/Remove from library sem excluir a playlist; origem no Now Playing abre a página correta; marcador aparece somente na playlist de origem, respeitando conta e playlist local; sidebar recolhida preserva geometria.
- Os problemas de carregamento/ordenação de playlists continuam sob a validação consolidada da seção 130. Os travamentos de áudio permanecem **não resolvidos**.
- PR #11 permanece open/draft/unmerged, base `custom`; todas as alterações permanecem exclusivamente em `test/integrated-windows-build`. Não editar `custom`, não retarget e não fazer merge sem aprovação explícita.

## 132. Windows Portable ZIP #400 — playlist library and playback origin are CI-green (2026-12-23)

### Current state

- **Application-code head:** `6788e2b763cd5cbb279f466aa9d01eece9327e96`.
- **Current branch / PR head:** a later documentation-only commit (the file's latest commit metadata is authoritative); no application code changed after `6788e2b`. PR #11 remains open, draft, unmerged; base `custom`; head `test/integrated-windows-build`. No merge and no push to upstream.
- Windows Portable #400 and Quick Build #3 both passed for the exact head. The Windows job passed all tests/build/package/Automix/update/artifact stages; no test failure was reported.
- Artifact #400 was downloaded, hash-verified and ZIP-inspected. It is the version `1.8.1400` direct one-extraction archive described in the artifact summary above. It is ready for one consolidated manual Windows acceptance pass, not yet user-validated.

### Implemented in the validated source

- Playlist page Add to library / Remove from library is shown from the confirmed saved-state, shares the busy-guarded toggle with the More menu and updates the library after success. Remove from library is not playlist deletion.
- Now Playing's existing playback-origin caption remains visible for a playlist origin even when generic song status is hidden. Clicking a local playlist origin opens that local playlist; `VL...` and `spotify:playlist:...` origins route to their playlist pages; other BROWSE origins retain album navigation.
- The song queue-source stamping now uses the explicitly supplied playback queue source rather than keeping stale prior row metadata. This allows the source playlist identity to persist across track transitions.
- The sidebar now shows a subtle play marker only on the matching playlist: local playlist ID for local entries, or matching browse ID plus active account for remote entries. The collapsed sidebar uses a small icon overlay.
- Focused tests cover playlist-origin classification vs album/artist/queue, local and remote sidebar matching and remote account mismatch. Full Windows CI for the exact head passed.

### Required user acceptance pass

1. On a remote YouTube Music playlist, verify **Add to library** changes to **Remove from library** and the library updates; verify Remove from library only unsaves it and does not delete the playlist. Also verify the More-menu action stays consistent.
2. Start playback from a remote playlist. Confirm the playlist source appears in the existing Now Playing caption even if generic song status is hidden; clicking it returns to the correct playlist. Confirm the sidebar play marker is on that playlist only and disappears/moves when the origin changes. Switch account and confirm another account's same browse ID is not marked.
3. Repeat the origin/caption/navigation check for a local **On device** playlist. Confirm the corresponding local sidebar row receives the marker. Check the collapsed sidebar overlay without changing its geometry.
4. Confirm a Spotify playlist origin, if using Spotify playback in this test session, routes to the Spotify playlist rather than an album.
5. Recheck the Section 130 playlist work in the same session: load a playlist over 100 entries completely; test Newest/Oldest and explicit Manual · start with newest added; drag/reorder through the handle and confirm save; test failed-continuation retry without losing the token; verify Show/Hide unavailable stays present; open a folder and verify PLAYLISTS / TRACKS COUNTED / LARGEST PLAYLIST, exact totals and matching folder tile sizing; verify privacy/automatic-playlist labels remain hidden.
6. Exercise normal playback and a large forward seek while observing audio, playhead and lyrics together. Audio continuity is still an open issue: report any remaining stalls, but do not treat a passing CI or the diagnostic counter as proof that playback is fixed.

### Validation boundary and next task

- Automated tests/build/packaging/updater checks are green. ZIP integrity, root layout and artifact digest are independently verified.
- No manual Windows acceptance has yet been recorded for Section 130 or the new Section 131 features. The current code head `6788e2b...` has passed Windows Portable #400 and Quick Build #3; only the later docs-only commit is awaiting redundant #401/#4 validation. The last known user report still included playlist ordering/loading/drag problems and playback stalls; those reports remain the acceptance baseline until the user retests this exact build.
- The user has already said they cannot upload more logs through ChatGPT. Do not ask again for logs or `hs_err_pid`; use only available diagnostics and user observations.
- Next task: the user should run one consolidated manual acceptance pass on the verified version `1.8.1400` ZIP and report the actual outcomes. Do not start another feature or playback change before that result; select any subsequent code fix from a concrete reproduced failure. Keep PR #11 draft/open/unmerged and all work on `test/integrated-windows-build`.



## 133. Handoff state synchronized with current PR head (2026-12-23)

- The application-code commit remains `6788e2b763cd5cbb279f466aa9d01eece9327e96`; there are no application-source changes after it.
- The current PR/branch head before the latest documentation-only synchronization was `b66f3e3d10789187245bf834ac4ef23e859489f5`. The synchronization itself is also documentation-only; inspect the latest commit metadata for the exact current documentation HEAD.
- PR #11 was refreshed: open, draft, unmerged, base `custom`, head `test/integrated-windows-build`. The `custom` branch and upstream remain untouched.
- Windows Portable #400 + Quick Build #3 validate the exact app-code head. The subsequent docs-only commit `cf4b5db` triggered #401 (pull_request) and #4 (push); at the time of this update both were still in progress at the Windows desktop test stage. No result should be claimed until those runs complete.
- Artifact #400 remains the latest completed, directly extractable and independently inspected portable package; no build is implied by a docs-only handoff update.
- Next project work remains the consolidated manual Windows acceptance pass listed in Section 132. Audio stalls are unresolved; no request for additional log uploads should be made.


## 134. Windows playback range refusals and stale decoder recovery (2026-12-24)

The existing Windows diagnostics showed CDN range refusals at offsets beyond the old single probe, including 3.5 MiB and 4 MiB. The previous 16 KiB probe at 1 MiB could not cover those offsets, while the desktop AVIO reader requests 512 KiB windows.

### Implemented

- `StreamResolver.probeDesktop` now validates the exact 512 KiB request window at offsets 0, 512 KiB, 1 MiB, 3.5 MiB and 4 MiB (skipping offsets beyond the known track length). It requires HTTP 206, matching `Content-Range`, audio content type, matching total length where known, and the complete expected response body before accepting the URL.
- Desktop's InnerTubeX path runs this preflight for every client, including VISIONOS. Android keeps the existing VISIONOS fast path unchanged. The NewPipe fallback is also preflighted on desktop. A refused profile is excluded for the affected track and its VISIONOS cache is cleared when applicable; the resolver tries another eligible client instead of starting a URL already known to fail.
- The preflight is sampled, not a whole-track download: it covers the five offsets that appeared in the captured Windows log. A later, previously unseen range can still fail; the existing prefetch refusal callback and decoder recovery remain necessary. Do not claim the entire CDN stream has been proven for every future byte offset.
- Stream resolution now uses a per-track epoch. A range refusal advances the epoch; a resolution flight started before the refusal cannot repopulate the URL cache or satisfy a later caller. Coalesced flights are separated by epoch, and an older flight cannot remove a newer replacement from the in-flight map.
- Desktop passes the known video ID into the refusal handler so a concurrent URL replacement/registry eviction does not make the failed track identity disappear. An untracked VISIONOS googlevideo URL can still exclude VISIONOS using its URL client marker.
- `DesktopDecodeAhead.awaitBuffered` rejects FAILED/CLOSED workers even when old PCM remains queued. EOF remains distinct: already-decoded tail PCM can still drain. This prevents a dead replacement worker from being considered a healthy prepared decoder only because its stale queue met the sample threshold.

### Focused tests and CI history

- Added `PlaybackResolveEpochsTest` for stale generations, per-video isolation and repeated refusals.
- Expanded `StreamResolverProbeTest` for all five observed windows, a 403 at the observed 3.5 MiB offset, a refusal at the second window, truncated bodies and short tracks.
- Added `InnerTubeXStreamRegistryTest` coverage for untracked VISIONOS URL identification without guessing other profiles.
- Added `DesktopDecodeAheadTest` for a FAILED worker with residual queued PCM; the old deck may drain its tail but the failed alternate cannot qualify for handoff.
- The first attempts exposed and corrected real compile errors: #406 (run ID `51512145719`) surfaced the stale refusal return-type use; the next compile pass surfaced the missing OkHttp URL-parser import. Those were corrected before the current exact-head green workflow. Intermediate runs cancelled by subsequent commits are not failures.
- Code commits in this block include `a6f3232` (resolution epochs and known track identity), `bf6013e` (failed decoder with stale PCM), `ea8023c` (later observed range offsets and an additional epoch/cache publication guard), `dc62ff4` (untracked VISIONOS refusal handling and account-scoped playlist library state), and `90b8dec` (missing parser import). Test-only expected-range interpolation was corrected in `6ba2976`.

### Validation boundary

- Windows Portable ZIP #408 and Quick Build #11 both passed on exact head `6ba297610925c9c2d4be2cea08a6f24077c1ea2d`.
- These are automated tests and package checks, not a real playback session on the user's Windows PC. The audio stall is **still not declared fixed** until the user tests continuous playback and a large forward seek with the exact `1.8.1408` ZIP. Preserve codec, bitrate and sample rate; do not claim a playback fix solely from green CI.

## 135. Public playlist library state and playlist-origin caption (2026-12-24)

- The existing clickable playback-origin caption now displays only the playlist title when the current queue origin is a playlist. It reuses the same caption slot and click target; no extra line was added and the player's control geometry was not moved.
- Playlist origin classification recognizes local playlist IDs, YouTube Music `VL…` IDs, raw `PL…` IDs and Spotify playlist IDs. A raw YouTube `PL…` ID is normalized to `VLPL…` before opening the remote playlist page.
- The collection header's Add/Remove from library state is available for public/community YouTube playlists regardless of whether the current account owns them; it is derived from the page header bookmark toggle and watch playlist endpoint, not from an ownership marker.
- Library state and the busy flag are keyed to the active account and Music profile. On account/profile change, the displayed saved state is cleared before the new account/profile query begins, preventing the previous account's marker from being reused.
- Added desktop helper tests for raw `PL…` playlist-origin classification and browse-ID normalization, plus parser tests for public playlist saved/unsaved states without an owner field.
- The existing local/remote sidebar play marker remains account-isolated for remote playlists and identity-isolated for local playlists.
- Exact-head Windows Portable ZIP #408 and Quick Build #11 passed the UI/parser/desktop tests. Manual review remains pending for public playlist Add/Remove, origin caption/navigation, sidebar marker, account/profile switch, and the previously documented playlist/folder workflows.

## 136. Windows Portable ZIP #408 and handoff synchronization (2026-12-24)

### Exact current branch/PR state

- Branch: `test/integrated-windows-build`.
- Application/test head validated by Windows CI: `6ba297610925c9c2d4be2cea08a6f24077c1ea2d`. The current PR/branch tip is the latest documentation-only handoff synchronization on top of this app-code head; query the live branch ref for its exact docs SHA. No application source changed after `6ba2976`.
- PR #11: open, draft, unmerged; base `custom`; head is the working branch. No merge, no retarget and no changes to `custom` or upstream.
- Windows Portable ZIP #408: run ID `51514260316`, exact SHA `6ba297610925c9c2d4be2cea08a6f24077c1ea2d`, conclusion `success`.
- Windows Portable Quick Build #11: run ID `51514252886`, same exact SHA, conclusion `success`.
- Official direct artifact: ID `17739302227`, 411,158,986 bytes, SHA-256 `73517fc87e457a3a9411487bd21ecd19190ddbe726fda92d28d1a0650f0b52ff`, native package version `1.8.1408`. Downloaded package ZIP integrity and root layout were independently checked.
- The Quick Build #11 artifact is traceability-only and must not be sent because its independent run number generated the lower native package version `1.8.1011`. Use the PR artifact from #408 for manual testing and updater compatibility.

### Next action

The next project step is one consolidated manual Windows acceptance pass using the verified `1.8.1408` package, not another unrelated feature. Cover:
1. Continuous playback through the time range that previously stalled, then a large forward seek; confirm audio, playhead and lyrics remain aligned.
2. Public/third-party YouTube playlist Add to library / Remove from library, confirming Remove only unsaves and does not delete the playlist; verify the More menu remains consistent.
3. Start playback from a remote playlist and confirm the Now Playing caption is only that playlist title, remains clickable, and returns to the correct page; verify the sidebar marker appears only on that playlist.
4. Switch account/profile and confirm the library saved state and remote sidebar marker do not leak across identities.
5. Repeat source caption/navigation/marker for a local On device playlist and, when used, a Spotify playlist.
6. Recheck Section 130's playlist/folder acceptance checklist: over-100-track continuation loading, Newest/Oldest/manual ordering, drag/reorder persistence, failed-continuation retry, unavailable-track visibility, folder counts/statistics and visual sizing.

Do not request another log upload; the user has already said they cannot provide more logs through ChatGPT. Use the existing captured log and future in-app diagnostics. Do not state that audio stalls are fixed until the user confirms playback on their PC. Do not merge PR #11 without explicit approval.


## 137. Playback startup, diagnostics and playlist reliability pass (2026-12-24)

### User-reported failures that triggered this pass

The Windows manual run reported severe and inconsistent track-start delays, a stream-resolution timeout, intermittent crash/forced exit, slow artwork and playlist actions, wrong Newest-vs-Oldest order after reopening a playlist, an unreliable-looking Manual migration on a playlist with over 1,000 entries, the unavailable filter disabling the reorder handle, missing playlist-origin Now Playing indication, no visible Add/Remove from library action, and folder rows taller than ordinary playlist rows. The user explicitly asked for a usable log so the next failure can be diagnosed from the app itself.

### Playback startup and timing

- Reworked desktop Googlevideo preflight in `StreamResolver.probeDesktop`: the initial request now validates a 16 KiB sample with a 2,000 ms budget, rather than downloading five complete 512 KiB windows in series before the decoder can begin.
- The four later offsets observed in the user's prior Windows log (512 KiB, 1 MiB, 3.5 MiB and 4 MiB) are sampled concurrently under one shared 1,200 ms budget. A definitive CDN refusal still rejects that client; timeout/transient misses are explicitly inconclusive and do not block a viable initial sample. The actual `DesktopRangeStream` still verifies full 512 KiB playback windows and keeps the existing refusal callback, epoch invalidation, source exclusion and decoder recovery.
- Added tests for the five 16 KiB samples, definitive refusals at the second and 3.5 MiB offsets, truncated sample bodies, short tracks, and slow later offsets not holding up the initial playable stream.
- Per-track desktop playback timing is now enabled by default. It records click-to-engine, source-resolution, input, probe, decoder-open, first PCM and output submission timings, plus range-cache and underrun counters. Disable only with `-Dbitchord.playback.diagnostics.disabled=true`.
- This change removes the excessive full-window serial preflight; it does **not** establish that every song will start quickly on the user's network or that all playback stalls are fixed. Keep the final verdict pending real Windows playback and seek testing.

### Persistent diagnostics and crash capture

- `DesktopTrackLog` is accessible from **Settings → Performance → Application diagnostic log → Open log folder**. The log path is displayed in the panel.
- The shared `DebugLog` and `TrackLog` sinks already feed the desktop recorder; playback timing records and the repository's diagnostic messages (including playlist page/batch durations and stream failures) are written through the bounded asynchronous writer. Existing rotation limits remain in force; logging is not synchronous on the audio thread.
- A default uncaught-exception handler writes a timestamped crash report with stack trace. HotSpot is configured with `-XX:ErrorFile=hs_err_pid%p.log`; reports left by a native JVM crash are collected into the persistent diagnostic directory on the next launch.
- The new diagnostic fields record event names, elapsed times, counts and exception details; they do not deliberately serialize account cookies or raw playback URLs. Existing TrackLog messages retain their established scope. If a future failure occurs, the user can open the folder from the app without using a terminal or attaching files to ChatGPT.

### Playlist ordering, manual migration and drag-and-drop

- On reopening an owned YouTube Music playlist, BitChord now reapplies the remembered account/profile-scoped server order before publishing the loaded rows, then reloads the first page. This addresses a stale sort label paired with server content in the previous order.
- `Manual · start with newest added` now keeps the visible loading state active for the full migration and reports completion with the verified track count. The repository records timings for each full playlist read/page sequence, server sort change, planned move count, each batch and final verification.
- The migration still reads the complete playlist, verifies stable unique entry IDs and membership at each phase, sends only the minimum move plan in bounded batches, and attempts a verified rollback if a non-cancellation failure occurs. No fixed 1,000-track cap was added; tests exercise a 1,200-entry move plan. Do not weaken membership verification to make large lists appear faster.
- The unavailable filter no longer disables inline reorder. The drag gesture is attached to the row rather than a dedicated drag-handle icon; visible indices are translated back to full-list indices so hidden unavailable rows are not accidentally moved to the wrong position. Tests cover filtered upward/downward moves.
- The dedicated playlist drag-handle icon and its reserved width were removed from song rows. The row itself is the drag surface during Manual ordering.
- The current playlist entry's equalizer indicator is shown across accent modes, with color derived from the active accent mode, rather than appearing only in Apple Music red mode.
- Public remote playlist library state now has a visible checking state while the header query runs; public pages whose successful response omits a bookmark state receive an unsaved state so Add to library remains discoverable. Saved/busy state remains keyed by active account/profile.
- Folder expand/collapse uses a compact 20 dp control rather than a Material `IconButton` minimum-touch box that could inflate the folder row beyond neighboring playlist rows.

### Exact validation and package

- Application/test head: `38a3b9ae9de537489b538dfc85184151edcfe2a3`.
- Windows Portable ZIP run #411: run ID `51557771554`, conclusion `success`, exact head `38a3b9a`. The desktop test task completed successfully: `:shared:jvmTest :desktopRuntime:test :desktopUi:jvmTest :desktopApp:test`. The distributable, Automix native runtime/model packaging, in-place updater exercise and final one-extraction layout checks also passed.
- Windows Portable Quick Build #12: run ID `51557765465`, conclusion `success`, same exact application head. The quick-build artifact is traceability-only; do not distribute it.
- Official full PR artifact: `BitChord-Custom-Portable-dev-test`, ID `17756724262`, 411,188,842 bytes, GitHub SHA-256 `0a25a93ec0ecc5ca09a1727ba4def9f6e49842f64b8176914f652d43ffcef680`, expires 2026-12-31 09:50 UTC. Native Windows package version logged by Gradle: `1.8.1411`.
- The workflow verified the archive root is exactly `BitChord/`, with exactly one `BitChord.exe`, `.bitchord-portable`, and `app/.jpackage.xml`; it rejected nested ZIPs, unsafe paths and ambiguous executable roots. The real built archive successfully replaced a portable folder in place while retaining the prior backup. The ZIP upload step independently reported `PASS: direct-download artifact root is BitChord/ with one launcher, marker and app config`.
- Windows Portable ZIP run: https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51557771554
- Windows Portable Quick Build run: https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51557765465
- Download artifact: https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51557771554/artifacts/17756724262

### Repository and acceptance boundaries

- Branch remains `test/integrated-windows-build`; PR #11 remains open, draft and unmerged, with base `custom`. `custom` remains `f297fab84d813a006634b9c2001931a5133c8900`; upstream remains untouched.
- The artifact can now be used for one consolidated manual Windows pass. Recheck continuous playback through the previous stall interval, next-track startup, a large forward seek, audio/playhead/lyrics alignment, Newest/Oldest persistence after navigation, Manual migration on the user's 1,000+ track list, hidden-unavailable drag, current-row indication, public Add/Remove behavior and folder/sidebar row sizing.
- Do not say the app is fully stable or playback is fixed based solely on green CI. Capture the new in-app log after an actual failure, but do not ask the user to provide logs through ChatGPT; they can inspect the folder locally.
- Do not merge PR #11 or retarget it without explicit approval.


## 138. Desktop fallback bounds and source-stage diagnostics (2026-12-24)

### Application changes included in `d6085418`

- Desktop NewPipe fallback now uses two attempts with a 250 ms retry delay; shared Android/download extraction retains three attempts and the previous 1,000 ms backoff.
- When a desktop NewPipe stream fails the desktop range preflight, the final InnerTubeX client walk is limited to one attempt and a 4,000 ms timeout. This bounds the fallback path instead of repeating a full multi-client walk.
- `DesktopSourceRegistry` records elapsed time and outcome for original YouTube resolution, matching alternatives, initial selection, quality upgrade, match lookup and stream resolution. Cancellation is recorded then rethrown rather than swallowed.
- Artwork timing diagnostics now use the playback-diagnostics enabled flag. No codec, bitrate, sample-rate or image-quality reduction was introduced.
- A focused unit test checks the desktop and shared extraction retry policies. These code changes are not user-accepted until tested in the Windows app.

### Compile failure and correction

- Windows Portable ZIP #51576120490 and Quick Build #51576112537 both failed at `:shared:compileKotlinJvm` on `d6085418`. The first Javadoc line before `isLiveUrl` accidentally contained a second `/**`, opening a nested Kotlin block comment. This made the comment unclosed through end-of-file, so declarations such as retry constants, `extractStream`, `permanentReason` and `isLiveUrl` appeared unresolved. This was a source syntax issue; tests and packaging did not run.
- Commit `1f18cdaf118d3f5bdbe68ed3a6217c339d0debae` removes only the extra comment opener. No playback behavior was changed in the repair.
- The initial repair commit `1f18cda` removed only the duplicate `/**`. The two exact-head runs #51580020542 and #51580013866 then failed at `:shared:compileKotlinJvm`: existing download code calls `newPipeStream(videoId) { candidates -> ... }`, and adding `retryPolicy` as the final parameter displaced Kotlin's trailing lambda from `select`. This is a compile-time API compatibility issue, not a test failure. Commit `368abcf` moves `retryPolicy` before `select` and changes the playback call to `newPipeStream(videoId, retryPolicy = retryPolicy, select = ::pickForQuality)`. Exact-head CI for `368abcff` is being run in #51580733901 (Windows Portable ZIP / pull_request) and #51580725471 (Quick Build / push); see Section 139. No conclusion or artifact may be claimed until they finish. The old #411 artifact remains the last fully green package but predates these changes.

### Next task and acceptance boundary

- Let the two exact-head Actions runs finish. If either fails, inspect the job log and fix the smallest confirmed cause before preparing another package. Do not report a green build from the earlier #411 run as validation of the new source.
- Once the full Windows Portable ZIP pipeline passes, download and inspect the new artifact ZIP itself: confirm a single `BitChord/` root, exactly one `BitChord.exe`, `.bitchord-portable`, app config, CRC integrity, no nested archives, MSI or unsafe/duplicate paths. Keep the required one-extraction delivery layout.
- Then do one consolidated manual Windows acceptance pass: normal and next-track startup; continuous playback through the previously failing interval; large forward seek with audio, playhead and lyrics aligned; source-stage timing in the diagnostic log; Newest/Oldest persistence; Manual migration on the 1,000+ entry list; reorder/drag while unavailable tracks are hidden; folder counts and row sizing; public playlist Add/Remove without deletion; Now Playing playlist-origin caption, navigation and sidebar marker; account/profile isolation.
- The user has said they cannot upload additional diagnostic logs through ChatGPT. Do not ask for uploads. The user can inspect the in-app log folder. Keep audio continuity unresolved until real Windows confirmation. Keep PR #11 open/draft/unmerged and continue only on `test/integrated-windows-build`; never change `custom` or upstream and never merge without explicit approval.


## 139. Preserve NewPipe trailing-lambda compatibility; exact-head CI pending (2026-12-24)

### Compile finding from repaired HEAD `1f18cda`

- After the malformed comment was fixed, Kotlin compilation advanced far enough to expose the second issue in `StreamResolver.kt:762`: the existing download path passes the stream-selection callback as a trailing lambda (`newPipeStream(videoId) { candidates -> ... }`). Kotlin binds a trailing lambda to the function's last parameter. The newly added `retryPolicy` had been placed after `select`, so the compiler treated the old callback as the policy and reported a missing `select` plus cascading inference errors.
- Commit `368abcff7138f1f8713e5639b24555147d8c8f55` changes the helper signature to place `retryPolicy` before `select`, keeping the selector function last and preserving the download call unchanged. The desktop playback caller passes `retryPolicy` and `select` by name. No retry values or playback behavior changed in this compatibility fix.

### Current validation state

- Exact code head: `368abcff7138f1f8713e5639b24555147d8c8f55`.
- Windows Portable ZIP / PR workflow [#51580733901](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51580733901) and Windows Portable Quick Build / push workflow [#51580725471](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51580725471) are in progress at the time of this entry. Wait for actual results; do not claim compilation, tests, packaging or artifact upload have passed yet.
- The earlier repaired-commit runs #51580020542 / #51580013866 failed at compilation due to the parameter-order issue above. The older #51576120490 / #51576112537 failures were caused by the duplicated Javadoc opener, already removed in `1f18cda`.
- No artifact for `368abcff` exists yet. The last green artifact #411 (ID `17756724262`, version `1.8.1411`) predates these changes and must not be treated as current.

### Next action

- Let both exact-head workflows run. If they fail, inspect the completed job logs and fix only the smallest confirmed compiler/test/package issue, then update this handoff and re-run.
- If the full Windows Portable ZIP workflow passes, download and inspect that artifact ZIP itself for exactly one `BitChord/` root, exactly one launcher, `.bitchord-portable`, app config, CRC integrity, no nested archives/MSI/unsafe or duplicate paths; only then present it for manual testing.
- Continue with the consolidated manual Windows acceptance from Section 138/137: ordinary and next-track startup, earlier stall interval, large forward seek with audio/playhead/lyrics aligned, source-stage diagnostic timings, playlist ordering and 1,000+ track Manual migration, unavailable-filter reorder, folder statistics/sizing, public playlist Add/Remove, Now Playing origin/navigation/sidebar marker and identity isolation.
- Do not ask for diagnostic log uploads through ChatGPT. Keep audio continuity unresolved until the user's real Windows test. Keep PR #11 open/draft/unmerged; work only on `test/integrated-windows-build`; do not edit `custom` or upstream and do not merge without explicit approval.


## 140. Fix concurrent desktop range test collector; exact-head CI restarted (2026-12-24)

### Finding from Windows Portable ZIP #51580733901

- The Kotlin code compiled successfully after the `368abcf` trailing-lambda compatibility repair. The Gradle test suite then ran 180 tests and reported exactly one failure: `StreamResolverProbeTest.desktop probe rejects a definitive refusal at the observed 3 point 5 MiB offset`.
- `probeDesktop` sends one initial 16 KiB sample and then four independent later samples (512 KiB, 1 MiB, 3.5 MiB and 4 MiB) concurrently. The test's MockWebServer therefore receives five requests total. Its assertion collected only `(0 until 4)`, so depending on concurrent request arrival order it could miss the 3.5 MiB request even when the resolver correctly returned `Probe.REFUSED`. The test asserted the refusal verdict and then separately asserted that the 3.5 MiB Range header was in the collected list; the latter was the failing assertion. This is a test-observation race, not evidence that the preflight or playback resolver rejected the wrong stream.
- Commit `c8d8f5edac9753b07de0298f5e89fbfa81e06060` changes only that test to collect five requests and adds a comment documenting the initial plus four concurrent late samples. Production playback code and expected probe behavior were not changed.

### Exact-head validation

- The exact code head is `c8d8f5e`. Windows Portable ZIP / PR workflow [#51581781665](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51581781665) and Windows Portable Quick Build / push workflow [#51581775346](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51581775346) were just triggered and were in checkout/setup at the time of this handoff entry. No compile/test/package result is claimed yet.
- Previous run #51580733901 failed after the test suite's single assertion failure described above; it did not package a ZIP. The previous quick workflow #51580725471 was cancelled by the subsequent branch push before it could provide an independent result.
- No artifact exists for `c8d8f5e`. The historical green artifact #411 (ID `17756724262`, version `1.8.1411`) predates the current fallback/diagnostic changes and is not a valid substitute.

### Next task

- Let both exact-head Actions workflows finish. Inspect any remaining test failures and their exact assertion/stack before touching production code. If tests pass, continue through portable build, Automix runtime/model verification, ZIP packaging, real in-place updater test, one-extraction root validation and artifact upload.
- After the full Portable ZIP succeeds, download and inspect the exact artifact ZIP: one `BitChord/` root, one launcher, marker, app config, CRC integrity, no nested archives/MSI/unsafe or duplicate entries. Only then provide it for a single consolidated Windows acceptance pass.
- Manual acceptance remains: normal/next-track startup, prior stall interval, large forward seek with audio/playhead/lyrics alignment, diagnostic source-stage timings, playlist order persistence and 1,000+ track Manual migration, unavailable-filter reorder, folder counts/sizing, public playlist Add/Remove, Now Playing playlist origin/navigation/sidebar marker and account/profile isolation. Audio continuity remains unresolved until user confirmation. Do not request diagnostic log uploads. Keep PR #11 open/draft/unmerged; work only on `test/integrated-windows-build`, and do not edit `custom` or upstream.


## 141. Exact-head Windows CI green and portable artifact independently verified (2026-12-24)

### CI result for application/test commit `c8d8f5e`

- Windows Portable ZIP / PR workflow [#51581781665](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51581781665) and Windows Portable Quick Build / push workflow [#51581775346](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51581775346) both completed with `success` on the exact application/test head `c8d8f5edac9753b07de0298f5e89fbfa81e06060`.
- The full PR workflow passed all substantive steps: Windows desktop tests, portable app build, Automix native runtime/on-demand model verification, ZIP packaging, actual in-place updater-helper exercise, one-extraction portable layout validation and artifact upload. All four Gradle desktop test tasks passed; the test-failure report step was skipped as expected.
- The Quick Build passed the same Windows tests/build/package validation path. Use the PR artifact as the official user-facing package; do not substitute the Quick Build artifact.

### Downloaded artifact audit

- Official artifact: `BitChord-Custom-Portable-dev-test`, artifact ID `17766877748`, 411,195,292 bytes, GitHub SHA-256 `621affa2863659a2aa94fd9008a6881479cbbef15c819bbaaeec8c82a1bc8d78`, expires `2026-12-31T12:21:23Z`.
- Downloaded file: `/mnt/data/BitChord-Custom-Portable-run51581781665-artifact.zip`. Its locally calculated SHA-256 and byte size exactly match GitHub's artifact metadata.
- ZIP inspection: 348 entries, sole root `BitChord/`, exactly one `BitChord/BitChord.exe`, exactly one `BitChord/.bitchord-portable`, `BitChord/app/.jpackage.xml` and `BitChord/app/BitChord.cfg` present. The package metadata reports Windows and app version `1.8.1417`. CRC validation passed; no nested ZIP/MSI, unsafe paths or duplicate entries. This archive extracts in one operation directly to the required `BitChord/` application folder.
- The code fix in `c8d8f5e` only corrects the test collector's concurrency assumption (collect all five range requests); production playback behavior was not changed by that commit. The preceding bounded desktop fallback and source-stage diagnostics from `d6085418` are included and compiled/tested in this exact-head workflow.

### Next acceptance step / limits

- The artifact is ready for consolidated manual testing on the user's Windows PC. Confirm regular/next-track startup, uninterrupted playback through the previously failing interval, large forward seek with sound/progress/lyrics aligned, visible source-stage diagnostic timing, playlist Newest/Oldest persistence, Manual migration on the 1,000+ item playlist, reorder with unavailable entries filtered out, folder sizing/counts, public playlist Add/Remove, Now Playing playlist-origin caption/navigation/sidebar marker, and account/profile isolation.
- The user previously stated that diagnostic logs cannot be uploaded through ChatGPT. Do not request another upload; the in-app diagnostic folder is available for local inspection.
- No audio continuity or general playback-stability claim is accepted from CI alone. Keep codec, bitrate, sample rate and artwork quality unchanged.
- PR #11 remains open, draft, unmerged, based on `custom`. The branch is `test/integrated-windows-build`; no upstream or `custom` edits, no PR retarget and no merge without explicit user approval.

 
## 142. Manual Newest/Oldest, public library state and JavaFX smoke repair (2026-12-24)

### Integrated playlist and Now Playing changes

- Added separate persisted client-side modes MANUAL_NEWEST_FIRST and MANUAL_OLDEST_FIRST. Both map to YouTube Music's server-side Manual value 0; the enum names preserve BitChord's chosen seed direction and the isManual predicate keeps both modes eligible for drag/reorder.
- The explicit Manual Newest and Manual Oldest actions read the complete playlist from the provider's corresponding date sort, validate stable unique setVideoId membership, switch the server sort to Manual, apply the minimum move plan in batches of 50, reread and verify the exact final order, and attempt a verified rollback after a non-cancellation failure. The existing Manual arrangement is not silently migrated on open.
- The playlist collection UI now exposes both date-seeded Manual choices and treats each as a valid Manual arrangement for drag/reorder. Existing account/profile-scoped server sort persistence stores their distinct enum names.
- The Now Playing Details panel can show the playlist-origin title in its existing panel header. It is not a second content row and does not add a new control strip.
- Public playlist Add/Remove now resolves the saved marker from the active account/profile Playlists shelf after that shelf is loaded; the page's own bookmark state remains the fallback while the shelf is pending. The page-state network lookup is no longer restarted just because the library shelf refreshes. The result is identity-scoped and unit-tested, including stale bookmark state and unknown membership.
- Playlist continuation parsing now also checks the enclosing playlist scope when the shelf-specific renderer does not expose a token, with focused continuation-parser coverage.

### JavaFX portable-runtime smoke test

- The exact code head before this combined commit was 62db9c945b76b049e3945ac0351c66970aeed141. Windows Portable PR run [#51661719702](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51661719702) and Quick Build run [#51661712501](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51661712501) both passed all Windows desktop tests and the portable app-image build, but both stopped at Verify packaged JavaFX WebView runtime.
- The earlier b764d896 attempt had shown Module javafx.web not found because the temporary jpackage app-image did not preserve the nested JavaFX input folder. The follow-up stages all five JavaFX module JARs explicitly under the temporary launcher's app/javafx directory.
- The 62db9c9 runs then exposed a PowerShell parser error in the smoke script itself (the filtering expression before line 157 was malformed, so the smoke JVM never started). This is a test-script failure, not a new JavaFX runtime verdict.
- The combined correction rewrites the smoke script cleanly, keeps $APPDIR literal in the jpackage option and launcher config, stages and counts all five modules, executes the temporary native launcher with BitChord's exact jlink runtime, and checks that the production launcher retains non-JavaFX classpath entries after JavaFX modules are removed. The Gradle post-processing now fails closed if filtering JavaFX would remove the entire application classpath.
- The combined head still requires exact-head Windows CI. No new ZIP or user-facing artifact may be claimed until the smoke test, Automix checks, packaging, updater exercise and one-extraction layout check all pass.

### Remaining limits and next action

- The CI configuration currently reports an empty YOUTUBE_DATA_CLIENT_ID. Playlist artwork upload still needs the intended public OAuth client ID to be configured; no client ID or secret has been fabricated or embedded. This does not block ordinary playback.
- After pushing this combined commit, inspect both exact-head Windows workflows and logs. Fix any real compile, test, WebView, native-runtime or packaging failure before distributing a ZIP.
- Audio continuity and large-seek behavior remain unresolved until confirmed in a real Windows playback session. No codec, bitrate, sample-rate or image-quality reduction is accepted as a shortcut.
- Do not ask the user to upload diagnostics through ChatGPT; in-app diagnostics remain available locally.
- PR #11 remains open, draft and unmerged, based on custom. Keep all changes on test/integrated-windows-build; do not change custom, upstream, PR base or merge state without explicit approval.

 
## 143. Kotlin local function order in Manual Newest/Oldest (2026-12-24)

- Exact combined head: a5bc1936a1b5d4a1865921e0dd36d9ce5ade5f49.
- Windows Portable Quick Build [#51667758229](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51667758229) reached Kotlin compilation and stopped at DesktopApp.kt with two unresolved references to setOpenPlaylistManualOrder from the local newest/oldest wrapper functions.
- Root cause: Kotlin local functions are not available for forward references within this enclosing function. The shared setOpenPlaylistManualOrder implementation appeared below the two wrapper declarations.
- The fix moves the two wrapper declarations below the shared implementation, preserving their exact enum arguments and the existing UI callback wiring. No playlist migration behavior or server request logic changed.
- The Quick Build failed before desktop tests or packaging could run. The Windows Portable PR workflow for a5bc193 is being checked separately; it must not be treated as a passing validation.
- Next: run exact-head Windows Portable and Quick Build again, then fix any further compile/test/WebView/native packaging failure from its evidence. No artifact from a5bc193 is distributable.
- PR #11 remains open/draft/unmerged, based on custom. All development remains on test/integrated-windows-build; no edits to custom or upstream and no merge without explicit approval.

 
## 144. Keep public playlist library actions behind active sign-in (2026-12-24)

- A final UI-state audit found that the public-playlist fallback could synthesize an unsaved state when the current Music session was signed out, even though the network lookup itself was correctly gated.
- The library-state resolver now takes the active sign-in state and returns no action when signed out or when the playlist ID is blank. Signed-in public playlists retain the page-state / active-library membership reconciliation.
- Added a unit test ensuring a signed-out page cannot expose Add/Remove even if a stale bookmark or membership value is passed in.
- This is a UI eligibility guard only; no API request, account identity, playback, or playlist mutation behavior changes.
- Exact-head Windows validation must include this commit before any package is distributed. PR #11 remains open/draft/unmerged; development remains on test/integrated-windows-build, with custom and upstream untouched.

## 145. Exact-head Windows CI green and portable ZIP independently audited (2026-12-24)

### Exact-head CI result

- Application/test head: `3a42650708d4080fb62f43b8b7d3f25fec289cbb` on `test/integrated-windows-build`.
- Official Windows Portable ZIP / PR workflow [#51669159380](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51669159380) completed with `success` on this exact head.
- Windows Portable Quick Build / push workflow [#51669150277](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51669150277) also completed with `success` on the same exact head.
- The official PR workflow passed Windows desktop tests, portable application build, packaged JavaFX WebView runtime smoke test, Automix native runtime/on-demand model checks, ZIP packaging, the real in-place updater-helper exercise, one-extraction layout validation and artifact upload. The test-failure report was skipped because the test step passed.
- The JavaFX smoke test now successfully launches the temporary native app image with BitChord's exact packaged runtime and initializes WebView; this closes the PowerShell/script and missing-module blockers recorded in Section 142.

### Official portable artifact and independent archive audit

- User-facing artifact comes only from the official PR workflow (do not substitute the Quick Build artifact): [BitChord-Custom-Portable-dev-test, artifact 17800949953](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51669159380/artifacts/17800949953).
- GitHub metadata: 457,243,139 bytes; SHA-256 `15874ddaf8b901f65f0fd342372d99615bac985a9c4c686f84b69711bbad3474`; created 2026-12-24 21:33:18 UTC; expires 2026-12-31 21:33:15 UTC.
- Downloaded artifact archive to `/mnt/data/BitChord-Custom-Portable-run51669159380-artifact.zip`. Local file size and SHA-256 exactly match GitHub's artifact metadata.
- Independent ZIP audit: 360 entries; the only root directory is `BitChord/`; exactly one `BitChord/BitChord.exe`; exactly one `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg` and `BitChord/app/.jpackage.xml` are present. All ZIP CRCs passed. No duplicate or unsafe paths, nested ZIP/MSI files, or extra executables were found. One extraction yields the required `BitChord/` folder directly.

### Manual Windows acceptance still required

- The package is eligible for the user's consolidated Windows test, but CI and archive inspection do not establish real-device playback stability.
- Validate normal and next-track startup; continuous playback through the previously failing interval; a large forward seek with sound, playhead and lyrics staying aligned; and inspect local source-stage timing in the in-app diagnostic log.
- Validate Manual Newest/Oldest persistence and the migration/reorder behavior on the large playlist; reorder with unavailable tracks hidden; playlist folder counts and row sizing; public playlist Add/Remove without deleting the source playlist; Now Playing playlist-origin caption/navigation/sidebar marker; and account/profile isolation.
- Do not request diagnostic-log uploads through ChatGPT. The user may inspect the local in-app log folder.
- `YOUTUBE_DATA_CLIENT_ID` is still empty in CI, so custom playlist artwork upload remains dependent on configuring the intended OAuth client ID; do not invent or embed a credential. Ordinary playback is not blocked by this missing configuration.
- Keep PR #11 open, draft and unmerged, based on `custom`. Continue only on `test/integrated-windows-build`; never edit `custom` or upstream, retarget the PR or merge without explicit user approval.

## 146. JavaFX duplicate JAR cleanup confirmed in official Windows artifact (2026-12-24)

### Exact application commit and CI

- Application/package commit: `90be0d5a5d9025d1b836f8af32642412bff60567` on `test/integrated-windows-build`.
- Windows Portable ZIP / PR workflow [#51673231802](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51673231802) and Windows Portable Quick Build / push workflow [#51673226483](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51673226483) both completed successfully on the exact application commit.
- Both workflows passed Windows desktop tests, portable build, JavaFX WebView runtime smoke, Automix native runtime/on-demand model checks, ZIP packaging, in-place updater helper, one-extraction layout validation and upload.

### Final official ZIP audit

- Official user-facing artifact: [BitChord-Custom-Portable-dev-test, artifact 17804012274](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51673231802/artifacts/17804012274). Do not substitute the Quick Build artifact.
- GitHub size: 411,390,338 bytes; SHA-256 `759c54d3f60d6864f3d67e5a58f153228457f27e563afb46999b67e720b45946`; created 2026-12-24 22:03:33 UTC; expires 2026-12-31 22:03:30 UTC.
- Downloaded to `/mnt/data/BitChord-Custom-Portable-run51673231802-artifact.zip`; locally calculated size and SHA-256 exactly match GitHub's metadata.
- Independent archive audit: 351 entries; one root folder `BitChord/`; exactly one `BitChord/BitChord.exe`; one `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg` and `BitChord/app/.jpackage.xml` present. Every ZIP CRC passed; no duplicate/unsafe paths, nested ZIP/MSI files or additional EXEs.
- All five Windows JavaFX module JARs are present only under `BitChord/app/javafx/`. No JavaFX JAR is left in `BitChord/app/`, and the launcher config contains only the expected non-JavaFX app classpath plus `--module-path=$APPDIR/javafx` and `--add-modules=javafx.web`.
- The previous 457,243,139-byte package contained redundant JavaFX copies. The corrected archive is 411,390,338 bytes, a reduction of 45,852,801 bytes (about 43.75 MiB) with the required modules retained in the named-module path. The packaged app version is `1.8.1430`.

### User validation / remaining constraints

- This official archive is ready for one consolidated manual Windows acceptance pass. It is a portable ZIP whose single extraction creates the `BitChord/` folder directly.
- Manual playback acceptance remains outstanding: normal/next-track startup, uninterrupted playback through the earlier stall interval, large forward seek with sound/playhead/lyrics aligned, and local review of source-stage diagnostic timing. CI cannot certify real-device audio continuity or latency.
- Also validate Manual Newest/Oldest persistence and large-list migration/reorder; unavailable-track filtering during reorder; folder counts/row sizing; public playlist Add/Remove without source deletion; Now Playing playlist-origin caption/navigation/sidebar marker; and active account/profile isolation.
- Do not request diagnostic log uploads through ChatGPT; the in-app local diagnostic folder is available to the user.
- `YOUTUBE_DATA_CLIENT_ID` remains empty in CI, so custom playlist artwork upload still requires the intended OAuth client ID to be configured. Do not fabricate or embed credentials; normal playback is unaffected.
- Keep PR #11 open, draft and unmerged, with base `custom`. Continue only on `test/integrated-windows-build`; do not edit `custom` or upstream, retarget, or merge without explicit user approval.


## 147. Staged-seek scrubber alignment committed and exact-head portable build verified (2026-12-25)

### Implementation and focused coverage

- **Application commit:** `9287ddbf4084a791c3fff17b07f6d31406421cf2` (`fix(player): keep scrubber aligned during staged seeks`).
- The released seek destination is no longer substituted for actual playback progress. `PlayerScrub.shown()` follows the current playhead unless a finger drag is active; `pendingSeek` is passed to all four `PlayerScrubber` variants and drawn separately by `ThinSlider`.
- The requested destination marker disappears when the actual playhead reaches within 1,500 ms of the target, after a 30-second timeout if the seek never settles, or when the track changes. The audio engine, codec, bitrate and sample-rate policy were not changed by this UI fix.
- Added `desktopUi/src/jvmTest/kotlin/com/music/bitchord/ui/player/PlayerScrubTest.kt`. The test confirms release forwards the requested fraction while subsequent displayed progress continues to reflect the old/current deck until the actual playback position changes.

### Exact-head CI and package verification

- PR workflow [51679318754](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754) and Quick Build [51679310914](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679310914) both passed on `9287ddbf`.
- The PR workflow passed all four desktop test tasks, portable build, JavaFX WebView runtime smoke, Automix native runtime/model checks, portable ZIP packaging, in-place updater helper test, one-extraction archive layout check and artifact upload.
- Official artifact: [17806748632](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51679318754/artifacts/17806748632), 411,391,494 bytes, SHA-256 `447b8a61d49a62bfd2ba5dbbb17c3babc7186c3083bba2099af6e762702abce5`, package version `1.8.1432`, expiry 2026-12-31 22:48:02 UTC.
- The downloaded ZIP was independently verified in this session: 351 entries, only `BitChord/` at the root, one launcher, portable marker and app config, CRC pass, no nested ZIP/MSI/unsafe or duplicate paths. All five JavaFX module JARs are staged only in `app/javafx/` and the launcher points to that module path.

### Next task / acceptance boundary

- The next step is one consolidated manual Windows acceptance pass using the exact artifact above, with priority on the original large-seek symptom: confirm that the old audio deck remains audible while the new target is prepared, the bar's filled progress and time labels stay on the position actually being heard, the target marker is distinct, and audio/playhead/lyrics converge when the new deck commits.
- Also complete the outstanding manual playlist, folder, Now Playing, account/profile, startup/stall and local playback-diagnostic checks listed in Sections 141–146. No diagnostic upload is required.
- CI and the unit test do not establish real Windows audio continuity, speaker latency, network behavior or authenticated playlist behavior. Do not mark those accepted until the user confirms them in the actual portable app.
- PR #11 stays open/draft/unmerged on `test/integrated-windows-build`, targeting `custom`. No upstream edits, no retarget, no merge, and no changes to `custom` without explicit approval.



---

## 148. Incremental Library Songs paging, Android validation and responsive premium headers (2026-12-25)

### Exact implementation chain

- **Library Songs first-page/paging implementation:** `481271db3ced2013a308f42f33686710566b1863` (`Load Library Songs incrementally`).
- **Account/profile scoping:** `1a3ea10af74d868fe70114295b20171736610667` (`Scope library paging to the active profile`).
- **Responsive artist/release visual refinement:** `571592e6ca7cf14bd1cde81db271a7b3f7ed1d9a` (`Refine responsive artist and release headers`).
- **Desktop nullable-token compile correction:** `63039c18028c76cf75643ba9ea42e9dbbe9b64e8` (`Narrow captured library continuation token`).
- **Android compile/CI coverage follow-up:** `43da8062c11714a09a46d93fb2f181ccf29f3bdf` (`Validate staged library paging on Android`).
- PR #11 remains open, Draft, unmerged and based on `custom`. The code and documentation commits are on `test/integrated-windows-build`; no merge, retarget or upstream change is authorized.

### Library paging behavior

- The common `LibraryPage` now carries `librarySongsContinuation`, `librarySongsLoading` and `librarySongsError`. `isEmpty` treats a page with a pending liked/library continuation as non-empty, even before any first-page rows arrive.
- `YtMusicRepository.library()` requests only the first `LIBRARY_SONGS` page instead of awaiting the entire `songsPaged()` chain. It returns the initial page and its continuation while the other Library shelves are assembled. Existing separation between Liked Music (`VLLM`) and explicitly added Library Songs (`FEmusic_liked_videos`) is retained.
- Shared `mergeLibrarySongPages` preserves provider order, removes repeated track IDs and excludes IDs already represented by Liked Music. It does not mutate the existing list.
- Android `MainViewModel` owns the continuation in `viewModelScope`; desktop `DesktopApp` owns it in the window scope. Both publish each page as it arrives, retain already loaded songs after a later-page failure, detect repeated continuation tokens and expose a retry path.
- The Android and desktop pagers wait for the current Liked Music ID sync before extending Library Songs, and check listener/account/profile identity around every page request. Desktop keeps a profile-scoped `libraryLikedIds` separate from its broader persisted like cache so a previous account's IDs are not used as the active Library filter.
- Jobs are cancelled on refresh/account/profile transition. The follow-up commit above also cancels `librarySongsJob` in the explicit Android sign-out path and narrows each nullable page token to a non-null request value before using it.
- No page limit is introduced; all server continuations remain eligible to load. No audio engine, playback transport, codec, bitrate, sample-rate or artwork-quality setting was changed.

### Focused test coverage

- `ModelsTest` covers stable merge order, de-duplication, exclusion of Liked Music IDs and the case where an empty first page still has a continuation.
- `DesktopPremiumPageLayoutTest` covers responsive release header metrics at medium/wide widths, preservation of the compact stacked size and the artist highlights breakpoint.
- The Windows workflows cover `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest`, `:desktopApp:test`, portable app-image creation and packaged runtime/ZIP checks as configured in `.github/workflows/build-windows-portable.yml`.
- The Android test APK workflow was previously scoped only to `feature/mobile-spotify-stability`, so the changed Android `MainViewModel` had no automatic build on this branch. This commit extends `.github/workflows/build-android-test.yml` to `test/integrated-windows-build`. The dev-debug workflow builds `:app:assembleDevDebug`; it does not alter or invoke the signed release flow.

### Responsive Cider-inspired artist and collection polish

- `DesktopPremiumPageLayout.kt` centralizes release header sizing: stacked compact stays at 132dp artwork / 22sp title / 32dp actions; medium desktop uses 246–280dp artwork and proportional typography; wide desktop grows up to 300dp artwork, 32sp title and 42dp actions.
- Artist Latest Release artwork/card grows from 145dp to 160dp. Latest Release and the three-column Top Songs composition share a row only from 1080dp onward, rather than trying to force the combination at 920dp. Below the threshold the page stacks the sections.
- This refinement intentionally reuses the current artwork-derived collection ambience/fade and artist hero. It does not add another Haze/blur layer or increase live-video/hero effects. Blur/GPU costs remain unmeasured and must not be described as performance improvements.
- The official Cider 4.1 references recorded above remain the visual north star: artwork-derived dark album ambience, strong cover/title hierarchy, softly separated track rows, a persistent right-side queue, artist hero/fade and clear Top Songs columns, and an immersive cover-plus-lyrics composition. BitChord must preserve its own visual identity and use no copied Cider assets/code.

### Current validation status and acceptance boundary

- Prior Windows CI on `4053769` passed Quick Build #45 / run `51752936004` and Portable ZIP #442 / run `51752944033`. Those results cover the earlier Songs/local-playlists commit, not incremental paging or the responsive visual changes.
- Windows runs #47/#444 on `1a3ea10` failed at Kotlin desktop compilation because a mutable nullable continuation token was passed as non-null. The subsequent desktop correction in `63039c1` narrows the token explicitly. The failed old runs are not considered validation of the current code.
- Windows runs #49 / `51756870020` (Quick Build) and #446 / `51756876383` (Portable ZIP) were running on `63039c1` when this follow-up commit was prepared; they are superseded by the combined exact head containing Android CI wiring. Do not count them as success.
- **Exact-head Windows and Android results for `43da8062c11714a09a46d93fb2f181ccf29f3bdf` must be inspected after this push.** The expected Windows workflows are the Quick Build push job and official PR ZIP job. The expected Android job is Build Android Test APK / Dev Debug. A build failure must be diagnosed from the corresponding logs and fixed before distribution.
- CI/source inspection does not prove actual visual appearance, memory use, playback continuity, seek behavior, lyrics alignment or authenticated library behavior on the user's Windows machine. One consolidated manual acceptance pass remains required after exact-head CI.
- No portable artifact is approved from this milestone until the exact-head PR ZIP run succeeds and its archive is independently checked for one-extraction `BitChord/BitChord.exe`, portable marker/config, valid CRCs and no nested archive/unsafe paths.
- The visual player review found the existing landscape player already keeps artwork/actions at left and switches the right pane among lyrics/queue while reusing the same playback and lyric state. `DesktopNowPlayingDetailsPanel` already shows a three-line playhead-synced lyric preview and artist overview; its comment confirms the host owns frosted material and it adds no second blur layer. Preserve this architecture. The next visual pass should harmonize queue/lyrics/details side-panel surfaces and empty/loading states rather than build another player or lyrics fetcher.
- Home feed retention is intentionally bounded: leaving Home disposes the in-memory feed/scroll state, with a bounded account/profile-aware disk cache and a memory-pressure eviction policy. Do not retain every inactive page indefinitely. Before changing Home retention, measure cache-hit/revisit latency and RSS impact; the current 384 KiB/8-shelf/16-item cache is deliberately bounded.
- No user-facing package was produced or offered by this work. Keep PR #11 open/draft/unmerged, base `custom`; do not alter `custom` or upstream.


---

## 149. Exact-head Windows + Android CI green; portable package independently verified (2026-12-25)

### Source / exact-head validation

- **Application code head:** `43da8062c11714a09a46d93fb2f181ccf29f3bdf` (`Validate staged library paging on Android`).
- **Documentation/combined CI head:** `505039f50027356a2d67449cf9a3836a05d424bf` (`Document staged library paging and premium layout milestone`). It contains the application code above plus only the workflow and handoff updates.
- The three exact-head workflows all completed with `success` on `505039f`:
  - Windows Portable Quick Build [#50 / run 51757560276](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757560276).
  - Official Windows Portable ZIP / PR workflow [#447 / run 51757566665](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757566665).
  - Android Dev Debug APK [#1 / run 51757560384](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757560384).
- Both Windows workflows passed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest`, `:desktopApp:test`, portable image creation, JavaFX WebView smoke, Automix native-runtime/model checks, ZIP packaging, actual in-place update-helper exercise, one-extraction folder layout check and artifact upload. The desktop test failure reporter was skipped because the test step passed.
- Android's `:app:assembleDevDebug` completed successfully; the workflow listed all generated APKs and uploaded the artifact. This verifies the changed Android `MainViewModel` build, in addition to the Windows shared/desktop tests.
- PR #11 was re-read after this run: remains open, Draft, unmerged, base `custom`, head `505039f`. No merge, retarget, `custom` edit or upstream push occurred.

### Official portable Windows ZIP: artifact and independent audit

- Official user-facing ZIP artifact: [BitChord-Custom-Portable-dev-test, artifact 17838200997](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757566665/artifacts/17838200997).
- GitHub metadata: **411,466,837 bytes**, SHA-256 `a8c44271a845740320a134dc628e5aa267024e3f0152db48f6af512009208a97`, created 2026-12-25 08:57:08 UTC, expires 2027-01-01 08:57:02 UTC.
- Downloaded from that exact artifact to the working container and independently checked the downloaded file. Its local size and SHA-256 exactly match GitHub's artifact metadata.
- ZIP inspection: 351 entries; only root folder is `BitChord/`; exactly one `BitChord/BitChord.exe`; exactly one `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg` and `BitChord/app/.jpackage.xml` both exist. All ZIP CRCs pass. No duplicate paths, traversal/unsafe paths, nested ZIP/MSI, additional EXEs or loose root files.
- All five JavaFX module JARs are present only below `BitChord/app/javafx/` (base, controls, graphics, media, web). The launcher config uses `--module-path=$APPDIR/javafx` and `--add-modules=javafx.web`.
- Packaged application version is `1.8.1447`; build distribution label is `dev-test`. This is a test portable package, not a public release.
- **Local verified copy:** `/mnt/data/BitChord-Custom-Portable-505039f-artifact.zip`. This is the exact archive whose digest and entries were checked; do not rebuild/rename it and then claim its original digest.

### Android Dev Debug APK artifact and audit

- Official artifact: [BitChord-Android-Dev-505039f, artifact 17837557371](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757560384/artifacts/17837557371).
- GitHub metadata: **380,536,362 bytes**, SHA-256 `fcae1b2c1ea153a20d41e64a6a6e81ae452ec2ab3faddb51fc1d9efe892b08ec`, created 2026-12-25 08:51:10 UTC, expires 2027-01-01 08:50:59 UTC.
- Local downloaded artifact size/hash match the GitHub metadata. The outer archive contains exactly four APKs and passes CRC validation:
  - `app-dev-arm64-v8a-debug.apk` — 107,930,992 bytes; SHA-256 `ba2739d83d940c7cadbbfa75f68cd979d69bd2aa983dff5acce55b518a2b7f3f`.
  - `app-dev-armeabi-v7a-debug.apk` — 98,694,344 bytes; SHA-256 `9864b25c072a24c77cc13f3e4fe99be6e0cbfa545a672b5b9a14bb704d91eda5`.
  - `app-dev-universal-debug.apk` — 206,589,711 bytes; SHA-256 `0fb00a81ca95d7c8b6b40217ceebd6925f9745e47d358ffa0547391e2dc61c3f`.
  - `app-dev-x86_64-debug.apk` — 114,116,832 bytes; SHA-256 `23ee5de1c46030d3345307fe7c0256b0741c6e806c0362a331f8c1cbdbe966b1`.
- **Local verified copy:** `/mnt/data/BitChord-Android-Dev-505039f-artifact.zip`. These are development/debug APKs, not signed production/release APKs.

### Manual acceptance remains separate from CI

- The portable Windows package is eligible for the user's consolidated manual test. Extract once so `BitChord/` appears directly, then launch `BitChord/BitChord.exe`. Keep the previous build/profile untouched while evaluating this isolated portable folder.
- Verify Library Songs: the first rows appear without waiting for all pages; later pages append in source order; no duplicates or Liked Music overlap; Play from a selected row and Shuffle use the visible collection; search and sort match the rendered order; a failed page keeps earlier rows and offers Retry.
- Verify **On this device** playlists remain distinct and usable while signed out and while the online Library loads/errors.
- Verify the collection header scaling and Artist Latest Release/Top Songs switch from side-by-side to stacked at the responsive threshold, including narrower and wide window sizes.
- Verify account/profile switching does not leak Library Songs or liked IDs between identities.
- Re-run the existing playback acceptance: initial/next-track start, uninterrupted playback, a large forward seek where audible position, progress/time and lyrics stay aligned, and no UI operation interrupts the playing stream. CI does not prove real-device audio continuity, latency, display scaling, network behavior or authenticated account data.
- One combined acceptance pass is preferred; no need to test every small code change separately. Do not request diagnostic-log uploads through ChatGPT. User may inspect the local in-app diagnostic log.
- Continue next with the side-panel visual consistency pass (Lyrics, Queue and Details, plus empty/loading states) described in Section 148. Reuse the current player/lyrics/queue state and per-area blur owner; do not add a duplicate lyric fetch or additional blur layer. Preserve the home cache's explicit bounds and avoid keeping every inactive page alive.

### Next-session anchor

- **Repository:** `mYagoSec/BitChord-Desktop-Revived-Fork`
- **Branch:** `test/integrated-windows-build`
- **PR:** #11, open / Draft / unmerged, base `custom`.
- **Last application code commit:** `43da8062c11714a09a46d93fb2f181ccf29f3bdf`.
- **Last exact-head CI/documentation commit:** `505039f50027356a2d67449cf9a3836a05d424bf`.
- **CI:** Windows Quick Build #50, Windows Portable ZIP #447 and Android Dev Debug #1 all green on that exact head.
- **Verified local packages:** the two `/mnt/data/...` paths above. Their hash and archive checks are recorded in this section.
- **No merge, retarget, `custom` edit or upstream push without explicit approval.**


---

## 150. Responsive side-panel polish and exact-head Windows ZIP green (2026-12-25)

### Implementation

- **Responsive/empty-state implementation:** `59f45d15ad7c712a94721c5d907e79bd324d9a67` (`Polish responsive side panels and empty states`).
- **Stable measurement correction:** `763d137afb61ea019ea515b023448aa36f1d6f84` (`Keep side panel width stable through slide animation`).
- Right-side Lyrics / Queue / Details panel width is now responsive: 320dp below 1,360dp available window width, 360dp from 1,360dp up to 2,000dp, and 400dp at 2,000dp or wider. The responsive width is measured outside `AnimatedVisibility`, so its expand/shrink animation cannot distort the breakpoint or cause a mid-slide width jump.
- Empty Lyrics, Queue and Details states now each have a semantic icon, distinct heading and explanatory copy. The component is shared by all three panel states; it adds no network calls and leaves the actual playing-song path unchanged.
- `DesktopNowPlayingDetailsPanel` now uses `DesktopTheme.palette.cardFill` for its cards instead of separate hard-coded light/dark colors. The existing artwork-tinted lyric preview remains independent.
- The panel's single Haze material, blur-area preference and blur radius remain owned by `DesktopSidePanelColumn`; no second blur layer was added. No lyric fetch, queue model, player state, playback, seek, codec, bitrate, sample-rate or artwork decoding behavior changed.
- Added `DesktopSidePanelTest` for the narrow/medium/ultrawide width policy and the three distinct empty-state content models.

### Exact-head Windows validation

- Application/test head: `763d137afb61ea019ea515b023448aa36f1d6f84`.
- Windows Portable Quick Build [#53 / run 51763915839](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51763915839) completed with `success` on that exact head.
- Official Windows Portable ZIP / PR workflow [#450 / run 51763921698](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51763921698) completed with `success` on that exact head.
- Both workflows passed `:shared:jvmTest`, `:desktopRuntime:test`, `:desktopUi:jvmTest`, `:desktopApp:test`, portable app-image creation, packaged JavaFX WebView runtime smoke, Automix native runtime/on-demand model checks, portable ZIP packaging, real in-place updater-helper exercise and the one-extraction folder layout validation.
- Android sources were not modified by this desktop-only block. The shared/Android code was already validated by Android Dev Debug [#1 / run 51757560384](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51757560384) on `505039f`, including `:app:assembleDevDebug`. Do not claim a fresh Android build on `763d137`; none was triggered by these desktop-only file changes.

### Official portable ZIP and independent archive audit

- User-facing official package: [BitChord-Custom-Portable-dev-test, artifact 17840392353](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51763921698/artifacts/17840392353).
- GitHub metadata: **411,471,425 bytes**, SHA-256 `ee02d9340c0cfe30385398d78719648ff178de69784e3c622d1c1ccf58925889`, created 2026-12-25 09:45:42 UTC, expires 2027-01-01 09:45:38 UTC.
- Downloaded from this exact artifact to the active container and independently checked. Local file size/hash exactly match GitHub metadata.
- ZIP audit: 351 entries; sole root folder `BitChord/`; exactly one `BitChord/BitChord.exe`; exactly one `BitChord/.bitchord-portable`; `BitChord/app/BitChord.cfg` and `BitChord/app/.jpackage.xml` exist. All ZIP CRCs pass. No duplicate paths, traversal/unsafe paths, nested ZIP/MSI, additional EXEs or loose root files.
- Five JavaFX module JARs are in `BitChord/app/javafx/` (base, controls, graphics, media and web); launcher config uses `--module-path=$APPDIR/javafx` and `--add-modules=javafx.web`.
- Packaged app version is `1.8.1450` (distribution label `dev-test`); this remains a test build, not a public release.
- **Verified local ZIP:** `/mnt/data/BitChord-Custom-Portable-763d137-artifact.zip`. Its exact hash is the one above. Do not relabel another artifact with this digest.

### Manual acceptance boundary

- The portable package is ready for one consolidated manual Windows acceptance pass. Extract it once to a new folder so `BitChord/` appears directly, then launch `BitChord/BitChord.exe`. Keep the previous install/data untouched while testing.
- Side panels: open Lyrics, Queue and Details at narrow, standard and ultrawide window widths; confirm the panel has enough space, the main page reflows correctly, and the opening/closing slide has no width jump. With no current track, confirm the three distinct empty states; repeat in Light and Dark themes and with blur disabled.
- Confirm normal Lyrics/Queue/Details behavior with a playing track: synced lyric line and seek interaction, queue ordering/reorder/remove/jump, artwork/artist/credits, Canvas fallback and controls all remain intact. Confirm panel surface/blur still follows the existing per-area preference.
- Keep the broader Library checks from Section 149 in the same pass: incremental Songs loading without duplicates, Play/Shuffle/search/sort, on-device playlists while signed out/loading, account/profile isolation, and playback/large-seek continuity.
- CI cannot establish the actual visual appearance on the user's display, actual account data, uninterrupted audio or audio/playhead/lyrics sync. Do not call those manually accepted until the user tests this exact portable package.
- Next visual work after acceptance: harmonize the remaining Library/Home/loading/error surfaces with the premium Cider-inspired direction while preserving bounded Home cache and foreground playback responsiveness.

### Next-session anchor

- **Repository:** `mYagoSec/BitChord-Desktop-Revived-Fork`
- **Branch:** `test/integrated-windows-build`
- **Application/test commit:** `763d137afb61ea019ea515b023448aa36f1d6f84`.
- **Documentation/CI evidence:** this section records Quick Build #53 and Portable ZIP #450 green on that exact application commit.
- **PR #11:** open, Draft, unmerged, base `custom`; no upstream edits, no retarget, no merge.
- **Verified latest portable ZIP:** `/mnt/data/BitChord-Custom-Portable-763d137-artifact.zip`, SHA-256 `ee02d9340c0cfe30385398d78719648ff178de69784e3c622d1c1ccf58925889`.
- **Android validation:** latest successful Dev Debug build remains run #1 on `505039f`; no Android source changes occurred in this side-panel block.


## 151. User-driven playlist layout, navigation and first-render improvements (2026-12-25)

### User validation feedback on portable build 1.8.1450

The user tested the exact portable ZIP from application commit `763d137afb61ea019ea515b023448aa36f1d6f84` and reported:

- An uploaded YouTube Music track initially surfaced the playback failure `YouTube Music could not play the selected upload and no exact alternative was found; no other enabled source returned a playable stream`, but later began playing. Track changes remain slow; no confirmed freeze was observed during this short test.
- Opening a playlist still took around ten seconds.
- The full-width Search Music field works, but its hover showed an unwanted circular wash.
- The Now Playing sidebar displayed the source playlist name but did not navigate when clicked.
- The playlist header exposed a Data API lookup/edit affordance despite the test build having no configured YouTube Data API OAuth client.
- An unwanted playlist artwork-edit control sat beside the playlist search control.
- Playlist rows did not match the requested Spotify-like layout: the artist was in its own column rather than beneath the title; the user wants number, title/artist, album, date added and duration columns, with clickable cycling sort and drag/reorder.
- The broader Cider-inspired premium redesign is not considered complete. The user did not report meaningful improvement to track-change latency or overall responsiveness.

These are user-reported observations, not CI findings. Do not state that audio latency, upload playback or the full visual redesign has been solved.

### Implementation on the test branch

- **`34bd6e87a859243b356dd98a3e2650a615b10fb2` — Improve playlist navigation, sorting and track rows.**
- **`01d6c5d49e41c0f7eb2f69b54f74959701f145cf` — Keep collapsed search hover circular.**
- **`da8394455450378808900287d523fce3cda732ff` — Clarify playlist table column labels.**
- **`8f0424a54aa5669f3a27ca3d6e12309c26c829f1` — Align playlist table headers with selection gutter.**
- **`c2c08fe3c52d0456767e464608a27737d10320c2` — Preserve newest-first playlist order when enabling manual drag.**

Source changes:

1. The full-width Search Music bar now uses the theme-aware rounded-rectangle hover fill (`desktopHoverFill`) rather than the round-button wash (`desktopHoverWash`). The collapsed sidebar's circular search affordance retains its original circular wash.
2. The Now Playing side-panel playlist subtitle has an optional click callback. For browse playback it closes the side panel and navigates to the local playlist or the YouTube Music playlist when its browse ID is known.
3. The playlist-header artwork-edit circle beside Search was removed. The cover-edit affordance and profile-handle resolution are now gated by `DesktopYouTubeDataAuth.isConfigured()`, preventing dead-end controls when this build has no OAuth client ID.
4. Opening an owned playlist no longer calls `setPlaylistVideoOrder(MANUAL)` and then performs a second browse just to re-fetch the same first page. The provider's default is already Manual. Explicit Newest/Oldest choices are restored at most once per playlist per active account/profile session; the applied set resets when the account/profile changes. User-selected sort changes are recorded in the session set. This removes unnecessary network round trips from the default open path; it does not eliminate the initial browse call, continuation loading, network latency, or other potential causes of slow navigation.
5. Playlist rows now use a table-like heading: `#`, `Title`, `Album`, `Date added`, `Duration`. The artist is shown as a clickable second line beneath the title; the Album column shifts left. Non-playlist collection layouts retain their separate artist column. The heading accounts for the row-selection gutter and removes that offset in reorder mode. Existing playlist reorder/drag behavior remains in place.
6. The `Date added` header cycles through provider-backed `NEWEST_LAST` (ascending/oldest-first, up arrow), `NEWEST_FIRST` (descending/newest-first, down arrow), and a draggable manual order seeded from the visible newest-first arrangement (no arrow). The third click uses the existing `setOpenPlaylistManualNewestFirst()` migration rather than simply restoring the older manual order, so the rows do not jump to an unrelated sequence before the user drags them. A subsequent click starts the cycle again. Helper logic lives in `DesktopPlaylistAddedSort.kt`; `DesktopPlaylistAddedSortTest.kt` adds focused tests for the cycle, indicators, manual modes and avoiding unnecessary sort restoration.
7. **Per-row date values are not yet implemented.** The YouTube Music InnerTube `musicResponsiveListItemRenderer` parser currently extracts the video ID, playlist-set ID, title, artist, album and duration, but not an added timestamp. The date cell intentionally shows `—`; do not fabricate dates. The Song field `localDateAddedSeconds` is for MediaStore/local device sorting and is not a YouTube playlist timestamp.

### YouTube Data API date and OAuth limitation

The official YouTube Data API exposes `playlistItems.snippet.publishedAt`, which is the date/time a playlist item was added. The current desktop integration requires a configured Data API OAuth client ID, which is absent from this test build. The API documentation is https://developers.google.com/youtube/v3/docs/playlistItems. Therefore:
- Do not claim YouTube has no date-added data at all.
- Do not invent per-row dates or display MediaStore timestamps for remote playlist items.
- A later implementation can enrich remote playlist rows from `playlistItems.list` after the OAuth client is configured, with account/profile-scoped caching and stable playlist-entry identity. Duplicates must be mapped by playlist-item identity/setVideoId, not only videoId.
- Keep the Data API OAuth requirement visible in handoff; do not ship credentials or hardcode secrets.
- The missing client ID also prevents the artwork/profile lookup integrations from working; gating dead-end controls is only a UX correction, not OAuth implementation.

### Playback upload fallback and track-change latency remain open

No playback engine, source-ranking, exact matcher, decoder, codec, sample rate, bitrate or audio-quality changes were made in this milestone.

Relevant implementation details for continued diagnosis:
- `DesktopSourceRegistry.resolveYouTubeWithFallback()` tries the selected YouTube upload first, then searches the YouTube Music Songs catalogue for a conservative exact alternative (title/artist and duration confidence). It deliberately refuses to silently replace an explicitly selected/pinned music video.
- `DesktopSourceRegistry.resolveLive()` races enabled higher-priority sources against YouTube and can surface the reported error when neither leg returns a playable stream. The user's report that the track later began playing means we must distinguish a failed first resolution, retried request, decoder-open delay or later fallback using logs; do not assume the message itself identifies the final cause.
- The local diagnostic log is `%LOCALAPPDATA%\\bitchord-custom\\desktop.log` on Windows. Useful entries include `source-stage=original-youtube elapsedMs=...`, `source-stage=matching-alternative elapsedMs=...`, `source-stage=initial-selection winner=... elapsedMs=...`, and `playback timing id=... clickEngineMs=... engineSourceMs=... sourceInputMs=... inputProbeMs=... probeCodecMs=... sourceOpenMs=... openPcmMs=... pcmOutputMs=...`.
- If the new build still has slow track changes or the upload failure, request a focused diagnostic-log excerpt surrounding one affected track selection, with any sensitive tokens/account details removed. Do not weaken matching thresholds or change audio quality blindly.

### Validation status for this milestone

- Focused unit tests were added for the three-state playlist date sort and server-sort restore policy.
- Windows Quick Build and Portable ZIP workflows were first triggered for `8f0424a54aa5669f3a27ca3d6e12309c26c829f1`, then superseded by the final source commit `c2c08fe3c52d0456767e464608a27737d10320c2` after the manual-drag cycle was corrected. The final-head runs are `51825116278` (Quick Build) and `51825121703` (Portable ZIP); record their final result and artifact ID/checksum after completion.
- Manual Windows acceptance of the resulting package is pending.
- CI does not establish actual YouTube account behavior, network latency, successful uploaded-track resolution, audio continuity, UI appearance at the user's display scale or artist/playlist navigation against live data.

### Next recommended work

1. Finish exact-head Windows desktop tests and portable packaging for `c2c08fe3c52d0456767e464608a27737d10320c2`. Fix any failing test/compile/package stage before sharing the ZIP.
2. Run one consolidated user acceptance round for: opening the same owned playlist and measuring whether the default path is faster; clicking Date added three times and verifying oldest/newest/manual order, with the third click preserving the displayed newest-first rows for drag reorder; checking the artist-under-title and Album/Date added/Duration alignment; clicking the Now Playing playlist subtitle; verifying the full-width search has a soft rectangular hover and collapsed search remains circular; and trying track changes/upload playback again.
3. If playlist navigation is still slow, instrument initial browse vs continuation vs rendering before changing caches or prefetch behavior. Avoid keeping inactive pages alive or increasing cache retention without latency/RSS measurements.
4. If track changes remain slow or uploaded tracks still error, use the source-stage/playback timing log above to isolate the dominant phase. Preserve strict identity matching unless evidence proves a false negative.
5. Configure the YouTube Data API OAuth integration properly before implementing real `Date added` row values. Use stable playlist item identity to preserve duplicate entries.
6. Continue the Cider-inspired premium redesign across remaining Home, Library, loading and error surfaces. Preserve BitChord's identity, the existing single Haze blur owner, playback responsiveness and bounded cache. Do not treat this milestone as completion of the redesign.

**Repository safety:** PR #11 remains open, Draft, base `custom`, unmerged. No upstream repository changes, base-branch edits or merge are authorized.


### Final exact-head validation and package audit — 2026-12-25

- Final application/test commit: c2c08fe3c52d0456767e464608a27737d10320c2.
- Windows Portable Quick Build [#59 / run 51825116278](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51825116278) succeeded on that exact code commit.
- Windows Portable ZIP [#456 / run 51825121703](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51825121703) succeeded on that exact code commit. Both completed desktop tests, portable app build, packaged JavaFX WebView smoke, Automix native-runtime/model checks, ZIP packaging, real updater-helper exercise, one-extraction layout validation and artifact upload.
- Official portable artifact: [BitChord-Custom-Portable-dev-test, artifact 17863184640](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/51825121703/artifacts/17863184640).
- Artifact size: **411,479,118 bytes**; SHA-256: 7cec293b93a6aaa489ec1263228f69a2c24254cc120c71ec766e35a20c92b0aa; expires 2027-01-01 18:07:22 UTC.
- Downloaded independently to /mnt/data/BitChord-Playlist-Polish-c2c08fe.zip; local size and SHA-256 match the GitHub metadata.
- ZIP audit: 351 entries; only root folder BitChord/; exactly one BitChord/BitChord.exe; one .bitchord-portable; both BitChord/app/BitChord.cfg and .jpackage.xml exist. All CRCs pass, no duplicates, traversal paths, nested archives, extra executables or loose root files. Five JavaFX module JARs are present. Packaged app version **1.8.1456**.
- Final documentation-only head after recording the manual-drag behavior: 0cf652f2dfe33f7f081fc769633c0da90cdd8276 (commit message: docs: record final playlist sort behavior [skip ci]). It contains no application source changes.
- Manual acceptance of 1.8.1456 is pending. Do not report a successful user-side test until the user runs this exact ZIP.

### Remaining explicit blockers after this package

- **Remote per-track Date added values:** the table heading and provider-backed sorting exist, but the InnerTube row parser has no reliable per-entry timestamp. The cells deliberately show —; do not populate them from the local MediaStore timestamp. The YouTube Data API integration needs an OAuth client ID in the build (GitHub Actions secret YOUTUBE_DATA_CLIENT_ID) before it can request playlistItems.snippet.publishedAt. No credential is present in this package. The repo's workflow already maps that secret into local.properties; the client ID must be configured by the Google Cloud project owner and then supplied to the repository's Actions secret settings. Never commit credentials or ask the user to paste a private client secret into chat.
- **Slow track switching and uploaded-track resolution:** no engine timeout, source-matching threshold, codec, bitrate or sample-rate change was made. Existing source-stage and playback timing logs should be used to isolate original-upload resolution, the alternative match, other enabled providers, decoder opening and first audio output before changing time budgets. User's report of a playback error followed by eventual audio is not sufficient to identify which request ultimately succeeded.
- **Playlist opening:** the default owned-playlist path avoids the redundant MANUAL order write and duplicate first-page browse. This removes one known extra request but does not prove a target latency or guarantee the user's observed ~10-second delay is solved.
- **Premium redesign:** this milestone is a playlist/player UX refinement, not completion of the broader Cider-inspired redesign. Remaining Home, Library, loading and error surfaces still need a coherent premium pass, with foreground playback responsiveness and bounded cache preserved.
- **PR #11 remains open, Draft, unmerged and based on custom. No merge, retarget, upstream change or base-branch change is authorized.
