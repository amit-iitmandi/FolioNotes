# Google Play Store Deployment Guide — Folio Notes

Folio Notes is preconfigured to meet current Google Play requirements:
- **Target API Level**: Android 16 (**API 36**) — required for new apps & updates since August 31, 2026.
- **Min API Level**: Android 7.0 (API 24) for wide device reach.
- **App Bundle format**: Ready for `.aab` release with R8 minification & resource shrinking.
- **Privacy / Permissions**: No storage permissions (uses Android Storage Access Framework), no `USE_EXACT_ALARM`, zero trackers or analytics.

---

## 1. Change Your Unique Application ID (Before Publishing)
Replace `com.folionotes.app` with your own reverse-domain ID (must be globally unique on Google Play):
1. `app/build.gradle.kts` → update `applicationId` (e.g., `com.yourname.folionotes`).
2. Optionally update `app_name` in `app/src/main/res/values/strings.xml`.

## 2. Generate Your Upload Keystore (Do This Once & Back It Up!)
Run on your computer:
```bash
keytool -genkey -v -keystore upload-keystore.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
Copy `keystore.properties.example` to `keystore.properties` and fill in your passwords/path.
> **Important:** `keystore.properties` and `*.jks` are in `.gitignore`. Keep a secure offline backup of both the keystore and passwords!

## 3. Build the Signed Release App Bundle (`.aab`)
```bash
./gradlew bundleRelease
```
Your Play Store bundle will be created at:
`app/build/outputs/bundle/release/app-release.aab`

For sideload testing on your own phone first:
```bash
./gradlew assembleDebug
# or assembleRelease for minified testing
```

## 4. Create Your Google Play Developer Account
1. Go to [play.google.com/console](https://play.google.com/console).
2. Pay the one-time **\$25** developer registration fee and complete identity verification.
3. **Note for new personal accounts:** Google requires a **closed test** with at least **12 testers opted in for 14 consecutive days** before unlocking Production access. Organization accounts can skip this step.

## 5. Host Your Privacy Policy
Host `PRIVACY_POLICY.md` at a public HTTPS URL (e.g., GitHub Pages, Google Sites, or your website), replacing the contact email placeholder first. Paste that URL into **Play Console → App content → Privacy policy**.

## 6. Store Listing Assets Checklist
- **App icon**: `512 × 512 px` PNG (max 1 MB)
- **Feature graphic**: `1024 × 500 px` PNG/JPEG (no transparency)
- **Phone screenshots**: Minimum **2** (recommend 4–6 showing Home, Markdown Editor, Checklist, Dark Mode, Settings/App Lock) — 16:9 or 9:16, 1080×2400 px works great.
- **Short description** (max 80 chars): *Private offline notes, checklists, Markdown, reminders & PIN/biometric lock.*
- **Full description**: Highlight offline privacy, zero ads, Markdown preview, folders/tags, color coding, recurring reminders, App Lock, and JSON backup/restore.

## 7. Play Console "App Content" Declarations
- **Data safety**: *Does your app collect or share any user data types?* → **No** (100% offline-first, no third-party SDKs).
- **Ads**: *No, my app does not contain ads.*
- **App access**: Mention App Lock is optional and disabled by default so reviewers can access everything immediately.
- **Content rating**: Fill out the IARC questionnaire (Productivity / Everyone).
- **Target audience**: 13+ or 18+ (avoids extra Families Policy requirements unless you specifically target children).

## 8. Uploading Updates Later
For every new release, bump `versionCode` (integer, strictly increasing) and `versionName` in `app/build.gradle.kts`, then rebuild `./gradlew bundleRelease` and upload to Play Console.
