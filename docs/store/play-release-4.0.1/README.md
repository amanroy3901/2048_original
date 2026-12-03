# Google Play release 4.0.1: stability hotfix + new screenshots

Package `com.avfusionapps.game_2048` · versionCode 11 · versionName 4.0.1 · branch `hotfix/4.0.1`

## What's in this release

Fixes the top Crashlytics issues from 4.0.0:
- Home screen crash on Android 8.1–11 (`Duration.toMinutesPart`)
- Shooter freezes (ANRs) once tiles got very large (Int overflow in the unlock target loop)
- Crash when a level unlock couldn't reach Firestore while offline
- Rare crash in the sprite animations (cubic easing "no solution")

## Files

| File | Play Console field |
|---|---|
| `phone/phone-1 … 7` | Phone screenshots, 7 × 1080 × 1920. Upload **in order**: they form one continuous panorama. |
| `panorama-full.png` | The uncut 7560 × 1920 source (for social posts / the website) |
| `preview-play-listing.png` | How the set looks side by side in the listing |
| Tablet screenshots, icon, feature graphic | Unchanged: keep the 4.0.0 ones (`../play-release-4.0.0/`) |

The panorama is generated, not hand-made: `promo-video` → composition `Store-Panorama`
(`src/StorePanorama.tsx`), raw captures in `promo-video/public/store-shots/`.

```bash
cd promo-video && npx remotion still Store-Panorama out/store-panorama.png --frame=0 && python3 tools/slice_panorama.py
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
5. **Grow → Store presence → Main store listing → Phone screenshots**: remove the 8 old phone shots, upload `phone-1 … 7` in order, save. Listing changes go through review separately from the release.
6. Merge `hotfix/4.0.1` into `master`.
