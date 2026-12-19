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

## Contributing

Please open an issue before proposing major architectural changes. Never commit access tokens, passwords, signing keys, or other secrets.

## License

MIT. See [LICENSE](LICENSE).
