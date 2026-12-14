# Play Store submission report — BrainSpark: 3-Min Focus Games
Generated 14 December 2026 · package `com.michaelsam94.brainspark` · versionCode 1 (1.0) · targetSdk 36

## 1. Audit
| Severity | Finding | Status |
|---|---|---|
| ERROR | The static audit read the root Gradle file and reported no release signing | The app module already signs release builds from `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`. `jarsigner -verify` succeeded. |
| WARN | Audit could not parse targetSdk | `targetSdk` is 36. |
| WARN | R8 minification is off | Left off for this first upload. Turn on `isMinifyEnabled` later and ship the mapping file with that build. |
| WARN | No in-app privacy link | Added under Insights → Account, with Delete account. |
| INFO | `allowBackup=true` | No local tokens. Habits and sessions live in Cloud Firestore. |
| INFO | Firebase Auth, Cloud Firestore, Google Sign-In | Named in the privacy policy and Data safety form. No ads, Analytics, or Crashlytics. |
| INFO | Keystore files were not gitignored | `*.jks`, `*.keystore`, `upload-key.properties`, and `keystore.properties` are gitignored. |

## Done by this run
- Upload key: `/Users/michael/Desktop/BrainSpark/my-upload-key.jks` — passwords only in `/Users/michael/Desktop/BrainSpark/upload-key.properties` (not copied here)
- Release bundle: `app/build/outputs/bundle/release/app-release.aab` — `jarsigner -verify` OK
- Privacy policy: https://michaelsam94.github.io/brainspark-privacy/privacy-policy.html — HTTP 200 on 14 December 2026
- README: `README.md` with the phone screenshots, pushed
- Workflows: `.github/workflows/release-apk.yml`, `.github/workflows/play-publish.yml`
- Actions secrets set: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS` (values not copied here). `PLAY_SERVICE_ACCOUNT_JSON` is not set. No Play service-account JSON was on disk.

## 2. Hosted pages (GitHub Pages)
- Privacy policy: https://michaelsam94.github.io/brainspark-privacy/privacy-policy.html — verified 200 on 14 December 2026
- Account deletion: https://michaelsam94.github.io/brainspark-privacy/account-deletion.html
- Repo: https://github.com/michaelsam94/brainspark-privacy

The app repo is already named BrainSpark, so the pages live in a separate repo. GitHub treats those names as the same repository.

## 3. Asset inventory
| Asset | File | Spec check |
|---|---|---|
| App icon | graphics/icon-512.png | 512×512 RGBA |
| Feature graphic | graphics/feature-graphic.png | 1024×500 RGB, no alpha |
| Phone screenshots | graphics/phone/ (4) | 1080×1920 RGB |
| Tablet screenshots | graphics/tablet-7/, tablet-10/ | optional, not included |
| Listing text | listing/en-US/ and listing/ar/ | lengths checked |
| Release bundle | app/build/outputs/bundle/release/app-release.aab | signed with the upload key |

Store category to select: App → Health & Fitness. Free, no ads, no in-app purchases. Target audience: 18 and older.

## 4. What you still do in Play Console
The README, the release-APK workflow, and the Play workflow are already pushed. Do not upload the AAB or paste the listing by hand.
1. Create the app once → name BrainSpark: 3-Min Focus Games, default language English (United States), app, free. The workflow sends the listing, graphics, and Data safety after the service account exists. Enter the privacy policy URL once under App content → Privacy policy: https://michaelsam94.github.io/brainspark-privacy/privacy-policy.html
2. Play Console → Setup → API access → create a service account with release permission. Then `gh secret set PLAY_SERVICE_ACCOUNT_JSON < account.json` (do not commit the file).
3. In Firebase, add the upload certificate SHA-1 `C9:2A:2D:9F:D8:9B:AD:00:F8:98:91:6F:E4:45:D3:49:0B:95:6E:07` to the Android app `com.michaelsam94.brainspark`. After the first Play upload, also add the App signing certificate SHA-1 from Play Console → App signing. Download the updated `google-services.json` into `app/`. Google Sign-In for this package has a web client and does not yet have an Android OAuth client tied to a certificate.
4. Run the **Publish to Play** workflow on the `internal` track. Smoke-test from Play. Content rating, ads (No), target audience (18+), and the health declaration (user-entered habit logs, not a medical device, no Health Connect) stay one-time forms in App content. Reviewer access: any Google account, no password. Steps are in `declarations/app-content.md`.
5. Closed testing applies only if this Play developer account was created after 13 Nov 2023 and does not already have production access: ≥12 testers opted in for 14 continuous days, then apply for production. An account that already ships other apps to production does not repeat that gate.
6. Run **Publish to Play** with track `production` only after internal testing. Staged rollout stays in Play Console. Raise `versionCode` before each later upload.
7. After approval: add the Play link to `playstore-submission/site/index.html` and push that site repo.

## 5. Keep safe (not in any repo)
- `/Users/michael/Desktop/BrainSpark/my-upload-key.jks` and `/Users/michael/Desktop/BrainSpark/upload-key.properties` — back both up offline. Play App Signing holds the app signing key; this pair is the upload key. Losing it blocks later updates.
