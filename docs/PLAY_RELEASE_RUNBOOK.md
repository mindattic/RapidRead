# Google Play release runbook: RapidRead (RR-T21)

RapidRead-specific steps, from [MindAttic's Play guide](https://github.com/mindattic/MindAttic.Docs/blob/main/docs/guides/PLAY_STORE_RELEASE_GUIDE.md) and the TrekUI runbook. Everything in the repo is ready; what is left is listed under [What only the owner can do](#what-only-the-owner-can-do).

Related: [PLAY_CONSOLE_PROMPT.md](PLAY_CONSOLE_PROMPT.md) (one prompt for Claude in Chrome), [STORE_LISTING.md](STORE_LISTING.md), [RELEASE.md](RELEASE.md), [../PRIVACY.md](../PRIVACY.md), `fastlane/metadata/android/en-US/`.

## 1. Decisions you cannot undo (recommended answers)

| Decision | Answer | Why it is permanent |
|---|---|---|
| Package name | `com.mindattic.rapidread` | Identifies the app on Play forever; cannot be reused even after deletion. |
| Free or paid | **Free** | **A free app can never become paid.** The owner's charter says free, no word cap, no subscription. If there is any chance of charging up front, stop and create it as Paid instead. (Selling something inside a free app stays possible later.) |
| Developer account | **Organization** account (MindAttic LLC; needs a D-U-N-S number) | Decides the store name and testing rules; moving an app later is slow. |
| Upload key | Created once, backed up twice | Every update is signed with it; a lost key means a days-long reset. |

Developer name shown on the store: MindAttic LLC. Credit GunGreenEyes in the description (already there).

## 2. Build the bundle

1. Create the upload key (once): `.\scripts\release\create-upload-key.ps1`. It writes `signing\rapidread-upload.jks` and `keystore.properties` (both gitignored). **Back both up now, in two places away from the PC** (password manager plus offline copy). Never commit them.
2. Build: `.\scripts\release\build-release.ps1`. It runs `:app:bundleRelease` and files `dist\<versionCode>\RapidRead-<versionName>-<versionCode>-release.aab`, `mapping.txt` and prints the SHA-256.
3. Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` before every later upload; every upload, even a failed one, uses its version code up. The first release is versionCode 1, versionName 1.0.0.
4. Build facts: minSdk 24 (Play rejects lower), targetSdk 35 (check Google's current target-API requirement before uploading; it rises every August), R8 minify and resource shrinking on, no native code (so no 16 KB page issue).

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or the environment variables `RAPIDREAD_KEYSTORE_PATH`, `RAPIDREAD_STORE_PASSWORD`, `RAPIDREAD_KEY_ALIAS`, `RAPIDREAD_KEY_PASSWORD`. With neither, the bundle is unsigned and Play will reject it.

## 3. Privacy policy URL

`docs/privacy.html` is a static page generated from `PRIVACY.md`. To get a public URL, the owner enables GitHub Pages for `mindattic/RapidRead` (Settings > Pages > Deploy from a branch > `main` / `/docs`). The URL will be **https://mindattic.github.io/RapidRead/privacy.html**. Open it in a private window to confirm it loads before pasting it into Play Console. Edit `PRIVACY.md` and `docs/privacy.html` together.

## 4. Create the app in Play Console

All apps > Create app. Name `RapidRead: RSVP Speed Reader`, default language English (United States) en-US, **App** (not game), **Free**, accept the Developer Program Policies and US export laws declarations. Never use "Make your app free" or change pricing afterwards.

## 5. App content answers

| Form | Answer |
|---|---|
| Privacy policy | https://mindattic.github.io/RapidRead/privacy.html |
| Ads | **No**, no ads |
| App access | All functionality is available without login or special access |
| Content rating | Category: Reference, news or educational (or Utility/Productivity if offered). No violence, sexuality, profanity, controlled substances or gambling. **No user-generated content shared with other users**, no user interaction, no location sharing, **no digital purchases**. Unrestricted web access: answer honestly (the URL import fetches a page the user types; the app has no in-app browser or sharing between users). Use the owner's email for the questionnaire. |
| Target audience | **13+ (or 18+)**. Not directed at children, so the Families policy does not apply. |
| Data safety | **No data collected, no data shared.** Everything stays on the device; the one network use is a direct request to a page the user typed, nothing goes to the developer. Encryption in transit: not applicable (nothing collected). Data deletion request: not applicable (no account, nothing collected); users clear storage or uninstall. |
| Advertising ID | **No** (no ads or analytics SDK) |
| News, government, financial, health, COVID-19 | No / none |

If the Data safety form insists on a value for URL fetching, the answer is still: the app does not collect it, it only fetches the page the user asked for.

## 6. Permissions and declarations

The manifest has **INTERNET only** (normal permission, no declaration, no video). No sensitive permissions (no SMS, call log, accessibility, all-files, location, `QUERY_ALL_PACKAGES`). If Play shows any declaration form, stop and check the manifest before answering.

## 7. Store listing

Text is in `fastlane/metadata/android/en-US/`: `title.txt` (28 of 30 characters), `short_description.txt` (77 of 80), `full_description.txt` (about 2200 of 4000, plain text, no trademarks), `changelogs/1.txt` (release notes, under 500 characters). Copy them exactly. Category: Books & Reference or Productivity. Contact email: a MindAttic address (not personal). Website: https://github.com/mindattic/RapidRead.

### Graphics checklist (PNG everywhere)

| Asset | Required | Exact size | Status |
|---|---|---|---|
| App icon | Yes | 512 x 512, 32-bit PNG, up to 1 MB, full square | Placeholder in `assets/store/hi-res-icon-placeholder.png`; **owner supplies the real one** |
| Feature graphic | Yes | 1024 x 500 PNG, no transparency, text away from the edges | Placeholder in `assets/store/feature-graphic-placeholder.png`; **owner supplies the real one** |
| Phone screenshots | 2 to 8 | Each side 320-3840 px, long side at most 2x the short side (pad tall 20:9 captures) | Captured in `images/phoneScreenshots/`; **owner approves** |
| 7-inch tablet screenshots | Recommended | Same limits, e.g. 1200 x 1920 | Captured in `images/sevenInchScreenshots/`; **owner approves** |
| 10-inch tablet screenshots | Recommended | Same limits, e.g. 2560 x 1600 | Captured in `images/tenInchScreenshots/`; **owner approves** |
| Foldable screenshots | 3 to 8 recommended | Each side 960-3840 px: one 1:1 inner screen, one 4:3 landscape inner screen, one 10:16 portrait outer screen | Captured in `images/foldableScreenshots/`; **owner approves** |

Capture from the release build on emulators (Pixel, Pixel Tablet 7"/10", Foldable 1:1 and 4:3 profiles) with the demo-mode status bar (10:47, full battery) and invented or public-domain sample text. Put them under `fastlane/metadata/android/en-US/images/` (`phoneScreenshots`, `sevenInchScreenshots`, `tenInchScreenshots`) and check every image by eye.

### Large-screen checklist

- [ ] Fills the window in portrait and landscape, split screen and unfolded; no letterboxing
- [ ] Reading position, text and playback survive rotation, fold/unfold and resize
- [ ] Resize then rotate, and fold then rotate, both work
- [ ] Usable in split screen in every fold state
- [ ] External keyboard shortcuts, mouse and trackpad work
- [ ] Android 16+: layout does not depend on a locked orientation or aspect-ratio limit
- Test with `adb emu fold` / `adb emu unfold` on the foldable emulators.

## 8. Tracks

1. **Internal testing** (instant, no review, up to 100 emails): install the signed bundle on your own devices first.
2. **Closed testing**: needed before production only if the developer account is **personal** (created after 13 Nov 2023): 12 testers opted in for 14 continuous days, then Dashboard > Apply for production. An **organization** account is not covered by that rule on Google's page, so the plan is internal then straight to production; recheck Google's current wording when you reach the Dashboard, and if Play asks for the closed test, run it (the app is free, so testers install without any $0 sale).
3. **Production**: staged rollout at 10 to 20 percent, watch Android vitals for a day or two, then 100 percent.
4. Release name = the version (`1.0.0`). Paste the release notes as `<en-US>` ... `</en-US>`. Accept Play App Signing. Upload `mapping.txt` with the bundle. Check the package (`com.mindattic.rapidread`) and version code (1) Play shows.
5. Read the pre-launch report before production. First reviews often take several days.

## What only the owner can do

- [ ] Create the **upload key** (`create-upload-key.ps1`) and **back it up** twice; never commit it
- [ ] Create or use the **Play Console organization account** (fee, identity, D-U-N-S) and set the contact email
- [ ] **Enable GitHub Pages** (main, `/docs`) so the privacy URL loads
- [ ] Supply the **real icon (512 x 512)** and **feature graphic (1024 x 500)**
- [ ] Approve the captured **screenshots** (phone, 7", 10", foldable)
- [ ] Run `build-release.ps1` with the key present, and attach the `.aab` and `mapping.txt` (Claude in Chrome cannot attach files)
- [ ] Confirm **free forever** before creating the app
- [ ] Give the content-rating email, and say "go" before anything is sent for review
- [ ] After launch: check vitals, answer reviews, raise `targetSdk` each August
