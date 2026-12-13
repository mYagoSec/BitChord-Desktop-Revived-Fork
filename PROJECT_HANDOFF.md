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
- **Snapshot date:** 2026-12-13
- **HEAD before this update:** `db510af6ccf1f371a88969cd3b98bdaf7ced3462` (documentation-only handoff commit)
- **Current code change:** `fix(models): preserve availability in legacy Song constructor` (refresh the actual branch HEAD on GitHub; this handoff is committed with that code change).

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

### Last confirmed failing baseline

- **Workflow run:** [#49167178755](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49167178755)
- **Commit tested:** `15479a38a2f414b8b52ba7a11e7cf93a4479da92`
- **Result:** failed during `Windows desktop tests` at `:desktopApp:compileKotlin`.
- **Compiler errors were in:**
  - `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopPersistence.kt:289`
  - `desktopApp/src/main/kotlin/com/music/bitchord/desktop/DesktopPlaylistDownloads.kt:320`
- Both readers used the legacy `Song(fromAutoplay = ...)` secondary constructor and also supplied the newer `isAvailable` parameter. The secondary constructor did not yet accept that newer parameter.
- **Effect:** build, packaging checks, ZIP creation, updater exercise, and upload were skipped. That run produced no ZIP.

### Fix committed in the current branch update

- The legacy `Song` secondary constructor now accepts optional `isAvailable: Boolean = true` and forwards it to the primary constructor. This keeps old call sites source-compatible and preserves the availability flag when legacy playlist/download rows are decoded.
- Added a shared model regression test verifying that the legacy constructor maps `fromAutoplay = true` to `QueueTier.AUTOPLAY` and retains `isAvailable = false`.
- **Workflow run #49168317281** was triggered by the preceding documentation-only commit `db510af6ccf1f371a88969cd3b98bdaf7ced3462`; it still used the code with the known constructor mismatch and was in progress when this fix was prepared. Do not count it as validation of this fix.
- A new Windows workflow should be triggered for the fix commit. Refresh the branch HEAD and Actions runs; only report success when a run whose head SHA includes this code change completes successfully. No new ZIP is confirmed at this snapshot.

### Previous green run (older code only)

- [Windows workflow run #49163385129](https://github.com/mYagoSec/BitChord-Desktop-Revived-Fork/actions/runs/49163385129) succeeded on older commit `d4548cc9538ff94492e7228975de4ca3e5667791`.
- It produced a portable ZIP artifact of approximately 279 MB.
- This does **not** validate the later unavailable-track detector commits. Do not present it as proof that HEAD is currently green.

### Workflow

- `.github/workflows/check.yml` was simplified to run the Windows Portable ZIP workflow only.
- Intended sequence: Windows tests → build portable app → verify Automix native runtime/on-demand model packaging → package portable ZIP → exercise in-place portable updater → upload portable ZIP.
- Do not claim a release ZIP exists until a successful run for the current HEAD (or its exact tested descendant) has uploaded the artifact.

### Current immediate next action

Refresh GitHub Actions for the newest branch HEAD and confirm the Windows portable workflow result for the constructor compatibility fix. Do not start another feature until that run has completed. If successful, continue with the scrollbar track-click/page-jump behavior; if failed, diagnose its exact first failing step.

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
| Drag tracks into playlists from other screens | Partial | Drag/drop from search, Home, artist views/discographies/top songs, library and playlists has been added, including selections. Current transfer action is explicitly `Copy`; it adds to the destination. It is **not yet a confirmed transactional move** that also removes from the source. |
| Draggable scrollbar | Implemented in branch | Dragging the thumb and middle-button auto-scroll exist. |
| Click scrollbar track to move about one screen | Needs verification / likely missing | Do not mark complete until the track-click/page-jump behavior is inspected and tested. |

### B. The eight additional feature groups explicitly approved by the user

| Feature | Snapshot status | Remaining work |
|---|---|---|
| Playlist change history | Partial | History infrastructure records rename/reorder/add/remove and supports Undo. Improve/verify the details of which tracks changed, coverage of playlist mutations, and immediate user-facing Undo notification. |
| Unavailable-track detector | Partial | Parser detects YouTube's greyed-out/unavailable marker and can recover playlist entry identifiers from the removal endpoint. UI marks unavailable tracks and disables unsupported actions; removal stays available. Availability is persisted and included in JSON/CSV. **Matching replacement suggestions and a user-controlled replace flow are not implemented.** |
| Undo actions | Partial | Undo for supported history actions exists. Verify safety for conflicts, collisions, and partial server failures; improve notification/feedback. |
| Export and backup | Partial | JSON and CSV playlist export exist. JSON import/restore and reconstruction of playlists are not confirmed implemented. A playlist backup is metadata/playlist structure, not a backup of downloaded audio files. |
| Duplicate-track finder | Implemented in branch | Duplicate grouping and a dialog to choose entries to remove exist; tests are present. Verify behavior with repeated songs that have distinct playlist-entry IDs. |
| Drag/move tracks between playlists | Partial | Adding/copying to a destination exists. Safe move semantics (add destination successfully, then remove source, with recovery if either operation fails) remain to be implemented or explicitly resolved with the user. |
| Optional playlist statistics | Partial / needs UI verification | Statistics code/panel and tests exist: track count, duration, unique tracks, artists, albums, duplicate groups and extra copies. Confirm optional/on-demand behavior and the requested right-side panel presentation. |
| Improved playlist search | Partial | Local filtering by title/artist/album exists for currently loaded songs. Search should be reviewed for very large playlists and whether the user's expected results include pages that have not yet loaded. |

### C. Approved aesthetic improvements

These are approved, but not all are complete:

- Two album-art-derived ambience modes: one for the whole app and one subtle mode for playlist headers.
- Better playlist header layout.
- Smooth color transitions when changing playlists.
- Album-cover hover glow / movement.
- Change a playlist cover from inside the app and sync it back to YouTube Music.
- Optional right-side playlist information/statistics panel.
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

1. **Restore a green build first.** The `Song` legacy-constructor compatibility fix is now committed with a regression test; confirm the Windows workflow for that exact code commit. If it fails, inspect the new logs before changing anything else.
2. Finish scrollbar track-click/page-jump behavior and verify the statistics panel presentation/on-demand behavior.
3. Complete large-playlist search behavior and JSON import/restore.
4. Finish history detail/Undo feedback and strengthen failure/conflict tests.
5. Decide and implement safe cross-playlist **move** semantics (not just copy).
6. Implement unavailable-track replacement candidates and a manual user-confirmed replacement flow.
7. Complete the approved ambience/header/transition/hover polish; investigate cover sync feasibility before coding it.
8. Profile and complete the approved performance work, preserving audio/image quality.
9. Build the final Windows portable ZIP and test it on the user's machine, including Discord Rich Presence, Windows SMTC seek, Island integration, playlist loading/sorting/reordering/removal, multi-selection, drag/drop, export/import, history/undo, unavailable tracks, and long playlists.
10. Only after CI and user validation, review PR #11 and merge into `custom` with the user's approval.

Keep work incremental. If an intermediate feature is ready but the overall build is currently red, first resolve the build failure rather than layering new unrelated changes on top.

## 9. How to resume in a new ChatGPT chat

The user can start the next chat with:

> Continue my BitChord fork project. First read `PROJECT_HANDOFF.md` from the branch `test/integrated-windows-build` in `mYagoSec/BitChord-Desktop-Revived-Fork`. Then refresh the actual branch HEAD, PR #11 and latest Windows Actions run because this handoff is a snapshot. Start with the currently documented compiler failure before adding another feature. Keep the work Windows-portable-only, incremental, and do not merge into `custom` or touch upstream without my approval. Update this handoff after each meaningful change so another chat can resume.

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
