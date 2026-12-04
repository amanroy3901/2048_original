# Google Play release 4.0.1: stability hotfix + new screenshots

Package `com.avfusionapps.game_2048` · versionCode 11 · versionName 4.0.1 · branch `hotfix/4.0.1`

## What's in this release

Fixes the top Crashlytics issues from 4.0.0:
- Home screen crash on Android 8.1–11 (`Duration.toMinutesPart`)
- Shooter freezes (ANRs) once tiles got very large (Int overflow in the unlock target loop)
- Crash when a level unlock couldn't reach Firestore while offline
- Rare crash in the sprite animations (cubic easing "no solution")

## Phone screenshots

**Chosen: B · Evolution Posters**, copied to `phone/phone-1 … 7`. Upload them **in this order**: each sprite crosses the seam into the next card.

### All options

| Folder | Idea |
|---|---|
| `options/A-pastel-flow/` | One continuous pastel gradient, each card tinted by an element; sprites sit on the seams and peek from behind the phones; Lilita One headlines with a colour pill |
| `options/B-evolution-posters/` | Bold colour block per evolution stage (2 → 2048) with a giant tone-on-tone numeral; the next stage's sprite steps across each seam; condensed poster caps |
| `options/v1-neon-path/` | First round (dark sky + glowing path), kept for comparison |

Each folder has the 7 phone screenshots (1080 × 1920), `panorama-full.png` and `preview-play-listing.png`.
Tablet screenshots, icon and feature graphic: keep the 4.0.0 ones (`../play-release-4.0.0/`).

Generated from `promo-video` (compositions `Store-A-PastelFlow`, `Store-B-EvolutionPosters`, source in
`src/store/`, raw captures in `public/store-shots/`):

```bash
cd promo-video && npx remotion still Store-A-PastelFlow out/Store-A-PastelFlow.png --frame=0
```

## Release steps

1. **Build the signed bundle from `hotfix/4.0.1`** (not `master`, which is still 4.0.0):
   Android Studio → Build → Generate Signed App Bundle → `app`, release, your upload key.
   Check it says **4.0.1 (11)** before uploading.
2. Play Console → **Test and release → Production → Create new release**, upload the `.aab`.
3. Release notes (en-US):

   ```
   Stability update: fixes a crash on some Android 8–11 phones, freezes in Shooter mode on very long runs, and a crash when playing offline. Thanks for the reports!
   ```
4. Roll out to **20%**, watch Crashlytics for 4.0.1 for a day or two, then go to 100%.
5. **Grow → Store presence → Main store listing → Phone screenshots**: remove the 8 old phone shots, upload `phone/phone-1 … 7` in order, save. Listing changes go through review separately from the release.
6. Merge `hotfix/4.0.1` into `master`.
