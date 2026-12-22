# Google Play release runbook: RapidRead (RR-T21)

RapidRead-specific steps, from [MindAttic's Play guide](https://github.com/mindattic/MindAttic.Docs/blob/main/docs/guides/PLAY_STORE_RELEASE_GUIDE.md) and the TrekUI runbook. Everything in the repo is ready; what is left is listed under [What only the owner can do](#what-only-the-owner-can-do).

Related: [PLAY_CONSOLE_PROMPT.md](PLAY_CONSOLE_PROMPT.md) (one prompt for Claude in Chrome), [STORE_LISTING.md](STORE_LISTING.md), [RELEASE.md](RELEASE.md), [../PRIVACY.md](../PRIVACY.md), `fastlane/metadata/android/en-US/`.

## Quick path: PlayPublish

PlayPublish (checked out beside this repo) fills in every page below from this repo and uploads the images and the bundle.

```powershell
cd D:\Projects\MindAttic\RapidRead
.\scripts\release\publish.ps1            # build the signed bundle, check it against Play's rules, write the submission script
.\scripts\release\publish.ps1 -SkipBuild -Run   # submit it to the internal testing track
```

The run leaves the last two buttons, "Save and publish" and "Send for review", for a person to press. `-Only <step>` repeats one
step and `-Track closed` or `-Track production` moves a later release on. The rest of this page is the manual route and the reasons for each answer.

## 1. Decisions you cannot undo (recommended answers)

| Decision | Answer | Why it is permanent |
|---|---|---|
| Package name | `com.mindattic.rapidread` | Identifies the app on Play forever; cannot be reused even after deletion. |
| Free or paid | **Free** | **A free app can never become paid.** The owner's charter says free, no word cap, no subscription. If there is any chance of charging up front, stop and create it as Paid instead. (Selling something inside a free app stays possible later.) |
| Developer account | **MindAttic Interactive**, the personal account that holds the TrekUI apps (set in PlayPublish's `profiles/developer.json`) | Decides the store name and testing rules; moving an app later is slow. |
| Upload key | Created once, backed up twice | Every update is signed with it; a lost key means a days-long reset. |

Developer name shown on the store: MindAttic Interactive. Credit GunGreenEyes in the description (already there).

## 2. Build the bundle

1. Create the upload key (once): `.\scripts\release\create-upload-key.ps1`. It writes `signing\rapidread-upload.jks` and `keystore.properties` (both gitignored). **Back both up now, in two places away from the PC** (password manager plus offline copy). Never commit them.
2. Build: `.\scripts\release\build-release.ps1`. It runs `:app:bundleRelease` and files `dist\<versionCode>\RapidRead-<versionName>-<versionCode>-release.aab`, `mapping.txt` and prints the SHA-256.
3. Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` before every later upload; every upload, even a failed one, uses its version code up. The first release is versionCode 1, versionName 1.0.0.
4. Build facts: minSdk 24 (Play rejects lower), targetSdk 36 (required for new apps since 2026-08-31; it rises every August), R8 minify and resource shrinking on, the only native code is two AndroidX libraries, already aligned for 16 KB pages.

Release signing reads `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or the environment variables `RAPIDREAD_KEYSTORE_PATH`, `RAPIDREAD_STORE_PASSWORD`, `RAPIDREAD_KEY_ALIAS`, `RAPIDREAD_KEY_PASSWORD`. With neither, the bundle is unsigned and Play will reject it.

## 3. Privacy policy URL

`docs/privacy.html` is a static page generated from `PRIVACY.md`, live at **https://mindattic.com/privacy/com.mindattic.rapidread.html**. After changing both files together, copy `docs/privacy.html` to `mindattic.com/privacy/com.mindattic.rapidread.html` and, in MindAttic.Deploy, run `npm run deploy -- --site mindattic-privacy`.

## 4. Create the app in Play Console

All apps > Create app. Name `RapidRead: RSVP Speed Reader`, default language English (United States) en-US, **App** (not game), **Free**, accept the Developer Program Policies and US export laws declarations. Never use "Make your app free" or change pricing afterwards.

## 5. App content answers

| Form | Answer |
|---|---|
| Privacy policy | https://mindattic.com/privacy/com.mindattic.rapidread.html |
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
| App icon | Yes | 512 x 512, 32-bit PNG, up to 1 MB, full square | `assets/store/icon.png` |
| Feature graphic | Yes | 1024 x 500 PNG, no transparency, text away from the edges | `assets/store/feature-graphic.png` |
| Phone screenshots | 2 to 8 | 16:9 or 9:16, each side 320-3840 px, no transparency | `images/phoneScreenshots/` |
| 7-inch tablet screenshots | Recommended | Same limits | `images/sevenInchScreenshots/` |
| 10-inch tablet screenshots | Recommended | 16:9 or 9:16, each side 1080-7680 px | `images/tenInchScreenshots/` |
| Foldable screenshots | 3 to 8 recommended | Each side 960-3840 px: one 1:1, one 4:3, one 10:16 portrait | `images/foldableScreenshots/` |

`scripts/release/make-store-art.py` draws the icon and feature graphic. `scripts/capture/store-shots.py` takes the screenshots on one emulator, with public-domain books as the text. Check every image by eye.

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
2. **Closed testing**: a **personal** developer account created after 13 Nov 2023 needs 12 testers opted in for 14 continuous days, then Dashboard > Apply for production. The Dashboard says whether that applies to this account.
3. **Production**: staged rollout at 10 to 20 percent, watch Android vitals for a day or two, then 100 percent.
4. Release name = the version (`1.0.0`). Paste the release notes as `<en-US>` ... `</en-US>`. Accept Play App Signing. Upload `mapping.txt` with the bundle. Check the package (`com.mindattic.rapidread`) and version code (1) Play shows.
5. Read the pre-launch report before production. First reviews often take several days.

## What only the owner can do

- [ ] **Back up the upload key** in two places away from the PC: `signing\rapidread-upload.jks` and the password in `keystore.properties` (second copy on this PC: `%APPDATA%\MindAttic\PlayPublish\signing\com.mindattic.rapidread\`)
- [ ] Look over the icon, feature graphic and screenshots
- [ ] Confirm **free forever** before creating the app
- [ ] Sign in to the Play Console in PlayPublish's window, run `publish.ps1 -SkipBuild -Run`, and press "Save and publish" and "Send for review"
- [ ] After launch: check vitals, answer reviews, raise `targetSdk` each August
