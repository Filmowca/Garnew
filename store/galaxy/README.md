# Publishing Garnew to Samsung Galaxy Store (`galaxy` flavor)

Garnew provides a dedicated **`galaxy`** product flavor tailored for Samsung Galaxy Store compliance while preserving the exact same `applicationId` (`com.garnew.app`) and signing key as the `github` edition.

## Key Differences in `galaxy` Flavor
- `BuildConfig.ENABLE_IN_APP_UPDATER = false` — the GitHub Releases In-App Updater UI and logic are completely hidden/disabled.
- `app/src/galaxy/AndroidManifest.xml` explicitly removes `REQUEST_INSTALL_PACKAGES` (`tools:node="remove"`), and `FileProvider` is declared only in `src/github/AndroidManifest.xml`.
- All core features (Demo Mode, Garmin Personal API, all 6 local analytics engines, 8 themes + AMOLED True Black, EN/PL localization, JSON SAF backup, Glance widget, Garmin watch notifications, and the optional voluntary support card) remain 100% identical.

## Building & Downloading the Signed Galaxy Release APK

### Via GitHub Actions (Recommended)
1. Ensure signing secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) are configured in repository **Settings → Secrets and variables → Actions**.
2. Push a version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) or run the **Release** workflow manually (`workflow_dispatch`).
3. Download the **`garnew-v<version>-galaxy-store-apk`** artifact from the workflow summary — this contains `garnew-v<version>-galaxy-release.apk`.

### Locally
```bash
KEYSTORE_FILE=/path/to/garnew-release.jks \
KEYSTORE_PASSWORD=... \
KEY_ALIAS=... \
KEY_PASSWORD=... \
./gradlew assembleGalaxyRelease
```
Output APK: `app/build/outputs/apk/galaxy/release/app-galaxy-release.apk`.

## Pre-Submission Checklist (Samsung Seller Portal)
1. Confirm merged manifest contains **no** `REQUEST_INSTALL_PACKAGES`:
   ```bash
   grep REQUEST_INSTALL_PACKAGES app/build/intermediates/merged_manifests/galaxyRelease/processGalaxyReleaseManifest/AndroidManifest.xml
   ```
   (must return no matches).
2. Upload `garnew-v<version>-galaxy-release.apk` to **Samsung Galaxy Store Seller Portal**.
3. Link the bilingual privacy policy URL: `https://github.com/Filmowca/Garnew/blob/main/PRIVACY_POLICY.md`.
4. Note in review notes that the app ships with a 45-day offline **Demo Mode** enabled out of the box so reviewers can inspect every screen without needing a Garmin account or API token.
