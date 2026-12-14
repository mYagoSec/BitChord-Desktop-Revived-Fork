# BitChord fork — project handoff

> **Read this file first when resuming the project in a new ChatGPT conversation.**
>
> This is the current handoff / source-of-truth snapshot. It must be updated after meaningful implementation changes, CI runs, or scope decisions. Do not assume that an old chat summary is newer than the repository state.

## 1. Project identity

- **Repository:** [mYagoSec/BitChord-Desktop-Revived-Fork](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork)
- **Upstream (read-only; do not push changes there):** [Bntagaaa/BitChord-Desktop-Revived](https://github.com/Bntagaaa/BitChord-Desktop-Revived)
- **Working branch:** `test/integrated-windows-build`
- **Integration target branch:** `custom`
- **Integration PR:** [#11 — Integration: custom desktop build with isolated data and playback improvements](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/pull/11)
- **Snapshot date:** 2026-12-14
- **Branch HEAD before this handoff refresh:** `0f30827e4fa255b3e0953aaaffada0bdff0df82d` (documentation-only updates after the current application code).
- **Current application-code commit:** `61d084d009a9b762195845b494b562a520e5d49b`; it includes the UX pass in `6d957ba`, the BrowseRow/Typeahead correction in `62c0f57`, and the JVM setter-clash fix for global drag state.
- **Latest Windows Portable ZIP workflow:** [#49364879997](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49364879997) completed successfully on application commit `61d084d`. All workflow steps passed: Windows desktop tests, portable application build, Automix runtime/model verification, ZIP packaging, portable updater exercise, and artifact upload.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,219,435 bytes (about 279.2 MB), artifact ID `16797167625`; SHA-256 `a4cda6c2fd5c889b6a5c9045fa0be8ec20316bebb930c09d5d79bc38c135ec0c`. Expires `2026-12-21 19:01:59 UTC`. Download from [the workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49364879997/artifacts/16797167625) or [direct ZIP API URL](https://api.github.com/repos/mYagoSec/BitChord-Desktop-Revived-Fork/actions/artifacts/16797167625/zip).
- **Manual Windows validation:** pending. The ZIP is now ready for the user to test; CI success does not prove every drag/selection/artwork behavior in the user's environment.

The integration branch is intentionally separate from `custom`. PR #11 is open and draft. **Do not merge it** until the Windows build is green, the user has tested the portable ZIP, and the accepted requirements have been reviewed. Do not modify the upstream repository.

## 2. User constraints — do not lose these

- Deliver **Windows portable ZIP only**. Do not spend time on Linux, Android, MSI, setup installers, or other packaging targets unless the user explicitly changes this requirement.
- Preserve the original app's behavior, audio quality, image quality, and general visual identity. Do not degrade bitrate, sample rate, or audio engine quality as a performance shortcut.
- Do not recommend hardware upgrades as a solution. Work with the existing code and current target.
- Work incrementally: preferably one coherent feature/fix per commit, then run the relevant tests/CI before stacking unrelated changes. Large batches make failures difficult to isolate and cancel/restart CI unnecessarily.
- Do not silently expand scope. The approved work below is the scope; rejected ideas must stay rejected unless the user explicitly re-approves them.
- Be honest about status: distinguish implemented, compiled, CI-tested, packaged, and manually tested. A source change is not proof that the feature works in the user's Windows environment.
- Never merge the integration branch into `custom` just to make progress. Keep the integration PR draft until release criteria are met.

## 3. Current build / CI state — highest priority

### Latest Windows run — UX/regression pass (successful)

- **Workflow run:** [#49364879997](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49364879997)
- **Commit tested:** `61d084d009a9b762195845b494b562a520e5d49b` (`fix(desktop): avoid drag state setter signature clash`).
- **Result:** completed successfully on 2026-12-14. Every workflow step passed: Windows desktop tests, build portable application, verify Automix native runtime/on-demand model packaging, package portable ZIP, exercise the real portable updater helper, and upload the ZIP.
- **Artifact:** `BitChord-Custom-Portable-dev-test`, 279,219,435 bytes (about 279.2 MB), artifact ID `16797167625`; SHA-256 `a4cda6c2fd5c889b6a5c9045fa0be8ec20316bebb930c09d5d79bc38c135ec0c`. Expires `2026-12-21 19:01:59 UTC`. Use [the workflow artifact](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49364879997/artifacts/16797167625) or [direct ZIP API URL](https://api.github.com/repos/mYagoSec/BitChord-Desktop-Revived-Fork/actions/artifacts/16797167625/zip).
- **Remaining validation:** user's manual Windows testing of the reported UX issues. Do not mark them user-verified until feedback is received.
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

### Latest failed Windows run — move feature

- **Workflow run:** [#49205433055](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49205433055)
- **Commit tested:** `aa7bd5768b2383a712bc362042098fdc68b28e21`
- **Result:** failed at `:desktopApp:compileKotlin`. The log identified a suspend function called from the non-suspending local-playlist drop handler at `DesktopApp.kt:2340`. Earlier module/native tasks passed; the ZIP and packaging steps were skipped.
- **Fix in progress:** launch account-source removal in the app coroutine scope, but only after the destination's local playlist save has succeeded.

### Current immediate next action

Run [#49364879997](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49364879997) is green and has uploaded artifact `16797167625`. The next action is for the user to download and manually validate that exact ZIP on Windows: click-to-play versus explicit drag handle; New/Trending selection and drag; Top Songs menu plus selection; filled checks/row highlight/tooltips; stats hidden on narrow windows; persistent sidebar outlines, hovered-target fill and auto-scroll; artwork loading/retention after navigation; artist section “View all” navigation; and view counts only where explicitly supplied.

After the user reports those results, fix any remaining UX regressions. Then validate cross-playlist moves (local-to-local, account-to-account and account-to-local), including duplicate tracks and stale-source conflicts, before implementing unified cross-playlist Undo.

The move implementation uses verified origins: owned account playlists use stable set-video IDs; local playlists use saved indices plus Song snapshots. Local-to-local moves persist both lists in one update. Cross-boundary moves add and verify the destination before removing the source. Source removal re-checks current entries and refuses to delete rows that changed, disappeared or cannot be uniquely identified. Unowned account playlists, non-playlist pages and incomplete/unresolved YouTube selections remain copy-only. Focused tests cover repeated account tracks, duplicate local occurrences, transactional local moves and stale-source refusal; the current Windows CI run passed.

**Unified cross-playlist Undo is still not implemented.** Current history behavior is partial: account-to-account moves can produce separate destination ADD and source REMOVE entries; account-to-local moves record the account-source removal but not the local destination addition; local-to-account moves suppress the destination add history and local source removal has no account-style history record; local-to-local moves are not recorded. Once the ZIP move behavior is manually validated, implement one conflict-aware Undo operation for the full move and add focused regression tests before running Windows CI again.
Remote YouTube Music playlist reconstruction remains an open follow-up, separate from local JSON restore.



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
| Group actions and context menus | Implemented in branch | Play, queue, download, add selection to playlist, and other applicable actions. Must skip unavailable tracks safely. |
| Drag tracks into playlists from other screens | Partial; move CI green, manual validation pending | Search, Home, artist views/discographies/top songs and Library remain copy-only. Dragging from an identifiable playlist carries exact source IDs/indices. Local-to-local moves save both lists in one update; cross-boundary moves remove the source only after destination verification. Windows Portable ZIP CI passed on HEAD `40ad959`; user testing is pending. Unified cross-playlist Undo remains outstanding. |
| Draggable scrollbar | Implemented in branch | Dragging the thumb and middle-button auto-scroll exist. |
| Click scrollbar track to move about one screen | Implemented; CI green | Quick primary-button clicks outside the thumb page by roughly one viewport. Thumb dragging and middle-button autoscroll remain available. Manual Windows validation is pending. |

### B. The eight additional feature groups explicitly approved by the user

| Feature | Snapshot status | Remaining work |
|---|---|---|
| Playlist change history | Implemented; Windows CI green | History records rename/reorder/add/remove. The active playlist receives a temporary action-specific notice with Undo and conflict/failure feedback, reusing the existing safe undo handler. Manual Windows validation is pending. |
| Unavailable-track detector | Partial | Parser detects YouTube's greyed-out/unavailable marker and can recover playlist entry identifiers from the removal endpoint. UI marks unavailable tracks and disables unsupported actions; removal stays available. Availability is persisted and included in JSON/CSV. **Matching replacement suggestions and a user-controlled replace flow are not implemented.** |
| Undo actions | Implemented; Windows CI green | Existing undo checks remain in use. The playlist page surfaces a short-lived Undo action after a recorded rename, reorder, add or remove; verify visual timing and failure feedback in Windows. |
| Export and backup | Partial | JSON and CSV export exist. Local restore from BitChord JSON v1 validates app/schema/count/entry positions and reconstructs exported Song metadata in a new On device playlist. Windows CI passed in run #49181751986; user validation is pending. It does not back up audio files or recreate a remote YouTube Music playlist. |
| Duplicate-track finder | Implemented in branch | Duplicate grouping and a dialog to choose entries to remove exist; tests are present. Verify behavior with repeated songs that have distinct playlist-entry IDs. |
| Drag/move tracks between playlists | Implemented in branch; Windows CI green, manual validation pending | Eligible playlist-origin drags add/verify the destination before source removal. Local-to-local is a single saved update; account/local cross-boundary moves are verified sequentially and leave the source intact on destination verification failure. Removal conflicts are reported and leave tracks in both playlists rather than silently losing them. Run #49206358826 passed and produced a portable ZIP; user testing is pending. Unified cross-playlist Undo is still missing; unowned/ambiguous sources remain copy-only. |
| Optional playlist statistics | Implemented; CI green | Compact summary sits on the **right side of the playlist header**, in the empty space beside the title/actions area. It does not occupy the existing Now Playing / Lyrics / Artist / Credits / Queue sidebar. Lightweight counts update as pages load; expensive duplicate scans are not run for the header. Manual validation is pending. |
| Improved playlist search | Partial | Local filtering by title/artist/album exists for currently loaded songs. Search should be reviewed for very large playlists and whether the user's expected results include pages that have not yet loaded. |

### User-reported UX regressions and current fix status (2026-12-14)

| Report | Change in commit `6d957ba` | Validation still required |
|---|---|---|
| Clicking a song could accidentally start dragging | Native drag source was removed from full clickable song rows/cards in CompactTrackRow, search result rows, collection rows, and desktop song rows. A small explicit drag handle now owns the source. | Confirm normal click always plays/selects and dragging still works from the handle on Home, New/Trending, artist, album, playlist and search surfaces. |
| Trending/New rows could not be dragged or selected | New/Trending now builds the Song snapshots and selection candidates needed by CompactTrackRow. | Test selection and drag from the Trending shelf to account/local playlist targets. |
| Artist Top Songs ellipsis disappeared when selection affordance appeared | CompactTrackRow renders the selection toggle and context-menu action independently; it no longer swaps one for the other. | Hover Top Songs and verify both menu and selection indicator remain accessible. |
| Selected check was hard to see or appeared delayed | Selected rows now receive an accent-tinted background/border; selected circles are filled; the toolbar icons have hover descriptions. | Select/deselect quickly across different surfaces and verify the check, row tint and count all update together with no stale check. |
| Playlist header stats overlapped at narrow widths | Statistics are now hidden below a 1,280 dp available-width threshold; the below-header fallback was removed. A threshold unit test was added. | Resize the Windows window across the threshold and verify the title/actions never overlap. |
| Sidebar drag targets lost outlines and the sidebar could not scroll during drag | Drag activity is tracked globally so every playlist stays outlined; hovered target retains its own fill. Top/bottom edge targets auto-scroll the sidebar during a valid song drag. | Drag toward playlists below the fold; verify scrolling works and only the hovered row receives hover fill. |
| Artwork loaded slowly or disappeared after navigation | Decoded artwork cache increased from 6–8 MiB to a 16–32 MiB heap-scaled bound; concurrent decoded loads reduced from 12 to 8; Coil memory/disk budgets increased to 32/192 MiB; retry layers were reduced to avoid long stacked waits. | Revisit artist/album/playlist pages and verify covers remain present, load promptly, and recover from transient misses. Network/CDN behavior still needs real Windows validation. |
| Artist page section headings could not open full lists | SectionTitle now accepts click actions; artist shelves with YouTube `moreBrowseId` expose the heading and a “View all” action. Top Songs uses the artist page's official `moreSongsBrowseId`. | Open Albums, Singles & EPs, videos/live sections, and Top Songs; verify each opens its full list rather than a fabricated route. |
| Top Songs lacked view counts | Added optional `Song.viewCountText`, parsed only when the subtitle has an explicit “views” tally; display is wired into Top Songs and collection rows. | Confirm counts appear only where YouTube supplies views; plays and track totals must not be mislabeled as views. |

**Automated tests added/updated in this pass:** responsive-statistics width threshold; view-count parsing distinguishing `views` from `plays`/track totals; updated decoded-artwork and Coil cache-budget assertions. Windows CI run #49364879997 passed for the current app-code commit. All listed fixes are **CI-built/tested**, but their visual/interaction behavior remains **pending user verification** on Windows.

**Follow-up fixes:** commit `62c0f57` removes the accidental `selected` reference from `BrowseRow` (a non-song navigation row) and puts the selected-row highlight on `TypeaheadSongRow`. Commit `61d084d` renames the drag-state helper to `setDragInProgress` to avoid the JVM setter collision caught by Windows CI. Run #49364879997 is the authoritative validation for current app code.
### Latest user clarification — playlist statistics placement (2026-12-13)

- User clarified that playlist statistics must **not** open in a separate side panel and must **not** occupy the existing BitChord playback sidebar.
- On a wide desktop layout, place a compact statistics block on the far right of the playlist header. The left side keeps playlist artwork, title, privacy/metadata and existing controls; use the otherwise empty right side of this header.
- Keep it visually small and polished, with pleasant hover feedback on each metric. Initial lightweight metrics: track count, duration, and artist count.
- When the playlist is still loading, label the figures as loaded/partial and explain that they update as more pages load. Avoid running the expensive duplicate scan just to paint the always-visible header.
- At narrower widths, **hide the statistics entirely** when the available header width is insufficient. Do not wrap them below the header, overlap the title, or squeeze the actions; current implementation hides them below 1,280 dp and has a threshold unit test.
- Keep the existing right-hand playback sidebar exclusively for Now Playing, lyrics, artist info, credits and queue.
- Remove the old `PLAYLIST_STATS` side-panel mode and the old overflow-menu action; stats should be visible directly in the playlist header.

### C. Approved aesthetic improvements

These are approved, but not all are complete:

- Two album-art-derived ambience modes: one for the whole app and one subtle mode for playlist headers.
- Better playlist header layout.
- Smooth color transitions when changing playlists.
- Album-cover hover glow / movement.
- Change a playlist cover from inside the app and sync it back to YouTube Music.
- Compact playlist statistics on the **right side of the playlist header**, in the otherwise empty header space near the search/overflow controls. Keep the existing playback sidebar for Now Playing, lyrics, artist information, credits and queue; do not create a second stats sidebar.
- More polished multi-selection action bar.
- Better notifications, especially Undo.
- Scrollbar visual refinements.

Some cover palette/blur/glow/header behavior already exists in the codebase, but do not assume the two selectable ambience modes, all transitions, and cover synchronization are complete. Cover synchronization must be investigated against the existing authentication/API permissions before implementation; never claim it works without testing the real account/API flow.

### D. Approved performance work

Preserve audio and image quality. The approved performance work is:

- Reduce expensive recalculation for very large playlists.
- Improve cover cache behavior and avoid repeated image decoding.
- Suspend/pause Canvas work while it is not visible or the app is minimized, where safe.
- Better manage background tasks.
- Provide accessible CPU/RAM/cache diagnostics.
- Gradually modularize the large `DesktopApp.kt` without a risky rewrite.

Some existing infrastructure already uses lazy lists, image caching/disk caching, and decode-concurrency controls. That is not proof that the requested large-playlist and background-task optimizations are complete. Measure and test before/after where possible.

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

## 8. Recommended execution order

1. **Resolve Windows CI for UX commit `6d957bae57ab8d6602b04c9c104c85a3a1e2cf8e`**. Fix any compile/test failure before adding further changes. Do not claim a new ZIP until its exact run has passed and uploaded an artifact.
2. Manually test that new portable ZIP on Windows: click-to-play vs explicit drag handle; New/Trending selection and drag; Top Songs menu plus selection indicator; selected row/check/toolbar tooltip feedback; playlist-statistics hide/show while resizing; persistent red outlines, hover fill and sidebar auto-scroll; cover loading after navigating away/back; clickable artist headings and official “View all” destinations; and actual view-count labels.
3. After the user validates move behavior, implement **unified cross-playlist Undo** so a move reverts both source and destination as one conflict-aware operation. Cover local↔local, account↔account, account↔local, duplicate entries, order, concurrency and partial-failure recovery with focused tests; then run Windows CI.
4. Implement unavailable-track replacement candidates and a manual user-confirmed replacement flow. Keep removal available and do not silently replace tracks. Add parser/UI/state tests and run Windows CI.
5. Review search semantics for very large playlists, including not-yet-loaded pages. Remote YouTube Music playlist reconstruction remains separate from local JSON restore.
6. Finish approved visual work: selectable app-wide and playlist-header ambience modes, remaining color transitions, cover hover effects, multi-selection action bar polish and remaining notification/scrollbar refinements. Investigate cover sync feasibility against current API permissions before coding it.
7. Profile remaining performance work: large-playlist recalculation, cover caching/decode reuse, pausing Canvas while hidden/minimized, background task management, CPU/RAM/cache diagnostics, and incremental `DesktopApp.kt` modularization. Preserve audio/image quality and measure changes.
8. Produce and manually validate a final Windows portable ZIP after implementation/CI passes. Run full regression checklist: Discord Rich Presence, Windows SMTC seek, Island, playlist loading/sorting/reorder/removal, multi-selection, drag/drop and unified Undo, JSON/CSV export/import, history, unavailable-track replacement, search and very long playlists.
9. Only after current CI and user validation, review PR #11 and merge into `custom` **only with the user's explicit approval**. Keep the PR draft and never modify upstream.

Already implemented and Windows CI-green on earlier commits (manual validation still pending): playlist statistics in the requested header position, scrollbar track-click paging, large-playlist search-status messaging for loaded items, local BitChord JSON restore, and playlist-history Undo feedback for rename/reorder/add/remove. The current UX pass modifies some of these and therefore requires a new successful build plus manual checks.

Keep work incremental. Resolve a red build before layering unrelated work.
## 9. How to resume in a new ChatGPT chat

The user can start the next chat with:

> Continue my BitChord fork project. First read `PROJECT_HANDOFF.md` from the branch `test/integrated-windows-build` in `mYagoSec/BitChord-Desktop-Revived-Fork`. Then refresh the actual branch HEAD, PR #11 and latest Windows Actions run because this handoff is a snapshot. Resolve any failure in the current cross-playlist move commit before adding another feature. Keep the work Windows-portable-only, incremental, and do not merge into `custom` or touch upstream without my approval. Update this handoff after each meaningful change so another chat can resume.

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
