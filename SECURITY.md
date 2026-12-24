# Security Policy

## Supported Versions
Only the latest published release on the `main` branch (`v1.x`) receives security updates.

## Security Architecture Highlights
- **100% Local-First:** No developer backend servers, no analytics, and `android:allowBackup="false"`.
- **Android Keystore Encryption:** Garmin Personal API tokens are encrypted locally via AES-256-GCM (`ApiKeyCipher`) and excluded from plain-text JSON backups.
- **Flavor Isolation:** `REQUEST_INSTALL_PACKAGES` and `FileProvider` exist strictly in the `github` flavor; the `galaxy` flavor explicitly removes `REQUEST_INSTALL_PACKAGES`.
- **Updater Integrity:** The GitHub In-App Updater selects only signed `*-github-release.apk` (fallback `*-release.apk`, never `*-unsigned.apk` or `*-galaxy-*`) and validates file size, ZIP/APK header, and `com.garnew.app` package archive metadata before launching Android's installer.

## Reporting a Vulnerability
If you discover a security or privacy vulnerability, **please do not open a public GitHub Issue**.
Instead, report it privately via **GitHub Security Advisories** ("Report a vulnerability" in the repository's **Security** tab) with:
- A clear description of the issue and affected component,
- Steps to reproduce or proof-of-concept,
- Suggested remediation if you have one.

We aim to acknowledge reports promptly and release a fix in the next update.
