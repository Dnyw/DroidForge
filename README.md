# DroidForge

**A PC development environment in your pocket.**

DroidForge is an Android-first, open-source development workstation designed to help people build software from a phone, with optional cloud compute through GitHub Actions.

## Project principles

- **Phone-first:** the Android device is the primary control surface.
- **Cloud optional:** local editing and project management should remain useful offline.
- **Safe by design:** workflows use fixed, reviewed tasks; no unauthenticated arbitrary command execution.
- **Accessible:** document setup clearly and keep the first workflow simple.
- **Open source:** build in public and welcome contributions.

## Initial milestone: Linux runner proof

The first milestone verifies that a GitHub Actions Ubuntu runner can:
1. Check out this repository.
2. Report its operating system and available tool versions.
3. Upload a small diagnostic report as an artifact.

This is a short-lived CI job, not a persistent Linux desktop or terminal session.

## Roadmap

- [x] Create project repository
- [ ] Verify Ubuntu runner
- [ ] Define Android app architecture
- [ ] Add project/file workspace
- [ ] Add GitHub connection with least-privilege permissions
- [ ] Add safe, predefined build jobs
- [ ] Retrieve build logs and artifacts in Android
- [ ] Add local/offline workflows

## GitHub connection in DroidForge

The Android app supports encrypted on-device storage for a user-provided fine-grained GitHub token. The token is encrypted with Android Keystore (AES-GCM) and is never committed to the repository.

For write actions, create a fine-grained token in GitHub Settings and restrict it to only the repositories you intend to use. Grant:
- Metadata: Read-only
- Contents: Read and write
- Issues: Read and write
- Pull requests: Read and write

Enter the token only inside DroidForge's GitHub connection screen. Never paste it into an issue, chat, source file, or Actions log. You can disconnect it from the same screen.

DroidForge can browse public repository data without signing in. Creating issues, branches, files/commits, and pull requests requires the token and appropriate repository permissions.

## APK updates and signing

Android accepts an in-place update only when the application ID and signing certificate match and the new version code is higher. The current debug workflow creates a debug APK and is not a safe long-term update channel because runner-generated debug keys are not guaranteed to persist.

For repeatable updates, create one private release keystore and keep a secure offline backup. Configure these repository Actions secrets:
- `ANDROID_SIGNING_KEY_BASE64`: base64 of the keystore file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Never commit the keystore or passwords. The release workflow uses these secrets only when all are present. A release signed with a different certificate from an already-installed debug build requires a one-time uninstall/reinstall; after that, matching signed releases can update in place while preserving app data.

## Contributing

Please open an issue before proposing major architectural changes. Never commit access tokens, passwords, signing keys, or other secrets.

## License

MIT. See [LICENSE](LICENSE).
