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
- [x] Retrieve workflow job logs and inspect build artifacts in Android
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

Never commit the keystore or passwords. On Android with Termux, you can generate a keystore locally (keep the password private):

```sh
pkg install openjdk-17 coreutils
keytool -genkeypair -v -keystore "$HOME/droidforge-release.jks" -alias droidforge -keyalg RSA -keysize 3072 -validity 10000
base64 -w 0 "$HOME/droidforge-release.jks" > "$HOME/droidforge-release.base64"
```

Copy the contents of `$HOME/droidforge-release.base64` into the `ANDROID_SIGNING_KEY_BASE64` Actions secret. Add the keystore and key passwords as their matching secrets and set `ANDROID_KEY_ALIAS` to `droidforge`. Keep both the original `.jks` file and passwords in a secure private backup. The release workflow skips release compilation until all four secrets exist. A release signed with a different certificate from an already-installed debug build requires a one-time uninstall/reinstall; after that, matching signed releases can update in place while preserving app data.

## Contributing

Please open an issue before proposing major architectural changes. Never commit access tokens, passwords, signing keys, or other secrets.

## License

MIT. See [LICENSE](LICENSE).


## Cloud Development Workspace

The Android app can dispatch two fixed tasks to a temporary GitHub Actions Ubuntu runner:
- **Environment inspection:** reports runner OS, architecture, CPU, memory, disk, Java and Git versions.
- **Android debug build:** builds the project and uploads the APK as a short-lived artifact.

The app's connected fine-grained GitHub token needs **Actions: read and write** permission for the repository to dispatch workflows. The workflow itself has read-only repository contents permission. This is a task runner, not a persistent interactive Linux desktop or arbitrary shell.


## Cloud Development Workspace 0.7.0

The in-app Cloud Workspace now offers six controlled jobs:
- Environment inspection
- Android debug APK build
- Unit test task
- Android lint analysis
- Dependency tree report
- Project structure audit

Reports are uploaded as short-lived GitHub Actions artifacts. Unit tests and lint run against the project's current Gradle configuration; they do not imply that test cases already exist. The cloud runner remains temporary and is not an interactive persistent Linux desktop.

## Editor additions

- Insert starter snippets for Java, Python, HTML, JSON and Markdown.
- Jump directly to an existing editor line.


## GitHub browser UI v2

The Android repository browser now includes:
- A README preview (decoded from GitHub's repository README API).
- Releases with release notes and tag information.
- Tags with links to the tagged source tree.
- Recent repository activity (last seven days).
- Quick links for opening the repository, creating an issue, and opening the pull-request form.
- More consistent rounded repository list cards.

These are repository-scoped views. Creating issues, pull requests, branches, and file commits still uses the connected fine-grained token and GitHub's permission checks. Branch browsing and README previews are read-only.


## GitHub issue and pull request details

- Tap an Issue or Pull Request title to open its in-app detail view.
- Shows title, state, author, description, labels and discussion comments.
- Pull requests also show base/head branches, changed-file count, commits, additions and deletions.
- Add comments using the GitHub Issues Comments API with the connected token.
- Review, merge, label, assignee and close/reopen controls link to the corresponding GitHub web page; they are not simulated in-app actions.


## DroidForge 1.1.0 — GitHub management batches 6–10

This release groups five GitHub workflow improvements:

- **Repository file manager entry points:** the Code and Dashboard views provide quick access to create or update repository files. The existing commit form writes through the GitHub Contents API and requires a connected token with Contents write permission. Android SAF file-picker upload is not included yet; file content is currently entered in the in-app form.
- **Git management:** branch listing and branch preview remain available, with a direct create-branch action from the Branches view. Branch deletion, rename and compare/diff are not yet implemented in-app.
- **Pull request management:** create pull requests from the GitHub tools, inspect PR details and comments, and open GitHub's review, merge, changed-files and close controls. Review/merge itself is handled on github.com.
- **Issue management:** create issues, inspect details and comments, add comments, and filter the list by All, Open or Closed. Label, assignee and close/reopen management opens the GitHub web page.
- **GitHub dashboard:** repository overview shows visibility, default branch, description, stars, forks, open issues and watchers, with shortcuts to key sections.

Write operations require a fine-grained GitHub token and matching repository permissions. Public repository browsing remains available without signing in. The current release is version 1.1.0 (versionCode 10).


## DroidForge 2.0.0 — Developer Studio batches 11–20

This milestone adds a unified Developer Studio entry point and groups ten Android-first feature areas:

- **Batch 11 — Editor productivity:** indent, unindent, duplicate current line and select all, alongside the existing tabs, syntax coloring, find/replace, snippets and line navigation.
- **Batch 12 — Project Explorer:** reuses Android's Storage Access Framework project browser, recursive filename search and file opening. Advanced tree multi-select and bulk operations remain future work.
- **Batch 13 — Local console:** a restricted built-in command console supports `help`, `pwd`, `ls`, `find`, `info` and `clear`. It deliberately does not execute arbitrary shell commands or require root.
- **Batch 14 — Build System:** provides direct access to predefined debug build, unit-test, lint, dependency-report and audit jobs.
- **Batch 15 — Diagnostics:** displays DroidForge-owned diagnostic records. Android does not grant ordinary apps unrestricted access to other apps' Logcat.
- **Batch 16 — Cloud Workspace:** links to the existing temporary GitHub Actions task runner and workflow inspector.
- **Batch 17 — Remote Development:** links into the existing GitHub repository, branch, file, issue, pull-request and Actions tools. This is API-based repository work, not a persistent remote IDE session.
- **Batch 18 — Build Automation:** saves one preferred predefined cloud task profile on-device and can dispatch it again.
- **Batch 19 — Project templates:** creates one Java, Python, Node.js or Android Gradle starter file in the selected project folder.
- **Batch 20 — Coding Assistant:** includes an offline, rule-based source-context helper for basic file summaries and TODO/FIXME searches. It is not a generative AI model, compiler, or full bug detector.

The release is version 2.0.0 (versionCode 11). Existing application ID and signing configuration are preserved. Cloud tasks still run on temporary GitHub Actions runners; artifacts and logs are accessed through Actions.


## DroidForge 3.0.0 — Project Suite batches 21–30

This milestone adds ten feature areas while preserving the existing Android package ID and signing configuration:

- **Batch 21 — Project Agent:** local project inventory, file-type counts, source-file readability checks and TODO/FIXME marker counts. This is deterministic static analysis, not a generative AI agent or compiler.
- **Batch 22 — Local AI Model Library:** import and persist a SAF document reference to a GGUF file, inspect its name/size and clear the reference. A GGUF inference runtime is not bundled, so the app does not load or run the model yet.
- **Batch 23 — Settings Center:** persist editor font size, word-wrap preference and a validated default repository name.
- **Batch 24 — Plugin Manager:** toggle built-in module flags. Third-party plugin packages or scripts are not downloaded or executed.
- **Batch 25 — Workspace Experience:** exposes a unified 3.0 control center and quick access to editor/workspace preferences.
- **Batch 26 — Advanced Templates:** starter README, .gitignore, HTML, Python requirements/package and Node.js manifest files. Existing files are not overwritten.
- **Batch 27 — Backup & Restore:** create ZIP snapshots in the selected workspace and restore ZIP entries into the selected folder. Restore rejects absolute paths, traversal-like names and excessive entry/size counts. Keep backups outside the project folder after creation.
- **Batch 28 — Security Center:** inspect local credential/model/workspace boundaries and clear the encrypted GitHub token record plus its Android Keystore alias.
- **Batch 29 — Performance Center:** inspect open editor document count, adjust font/wrapping preferences and clear undo/redo history. It does not alter Android system scheduling or memory limits.
- **Batch 30 — Integration Center:** review workspace, GitHub credential, model reference, cloud workflow and app identity status.

The release is **3.0.0 (versionCode 12)**. The package remains `app.droidforge`; the existing Gradle signing configuration is unchanged. Project scanning and backup/restore operate through Android's Storage Access Framework. Cloud builds still run on temporary GitHub Actions runners.


## DroidForge 3.1 — Code Editor Pro (Batches 32–33)

- Match nested brackets while ignoring quoted strings and common line/block comments.
- Toggle // comments for selected lines while preserving indentation.
- Move the current line up or down.
- Remove trailing spaces and tabs without changing line endings.
- Pure text operations are covered by JVM unit tests. These remain editor conveniences, not a language server or compiler.


## DroidForge 3.2 — Git Integration (Batches 34–35)

- Inspect commit metadata, author/date, aggregate additions/deletions, changed files and bounded patch excerpts.
- Compare two branch names or commit references through GitHub's compare API.
- View ahead/behind counts, commits, changed files and patch excerpts in a mobile-friendly layout.
- Diff previews are bounded by line count and line length to reduce memory and UI pressure on Android devices.
- Full review, merge, and advanced staging operations remain available through GitHub web where not implemented natively.


## DroidForge 3.3.0 · Batches 36–40
- **UI system refresh:** consistent page header, settings shortcut, card spacing, typography, touch targets and selected bottom navigation.
- **Home dashboard:** simplified workspace cards and live local status indicators.
- **Testing & Quality Center:** one-tap dispatch for unit tests, Android build, lint, dependency report and project audit through GitHub Actions.
- **Debug Center:** deterministic source-health checks for TODO/FIXME markers, trailing whitespace, long lines and tab indentation, plus app diagnostics.
- **Coding Assistant refresh:** clearer offline capability boundaries and direct source-health integration. This is not generative AI.
- **Workspace Center:** consolidated project, editor, GitHub, model-reference and cloud-build shortcuts.
- **Theme:** shared app theme and system bar styling for a more consistent Android experience.

Cloud Actions jobs are temporary. Model Library still stores a GGUF document reference; it does not load or execute the model.


## DroidForge 3.4.0 · Desktop IDE Experience (Batches 41–50)

- **UI/navigation polish:** improved selected navigation states, scroll behavior, touch targets and accessibility labels.
- **Workspace dashboard:** Home surfaces open-document and unsaved-document counts, with a shortcut to continue editing.
- **Editor tab management:** long-press a tab to close it with Save/Discard/Keep Open handling; close the active tab from the editor toolbar.
- **Save All:** persist dirty documents through their original Android Storage Access Framework URIs and report documents that need attention.
- **Close Saved Tabs:** close only clean documents; unsaved tabs remain open.
- **Quality safeguards:** document dirty-state and active-index behavior are covered by JVM unit tests.
- Git staging and arbitrary shell execution are not simulated; repository operations remain API-based and the local console remains restricted.
- Application ID and signing configuration are unchanged; version 3.4.0 uses versionCode 16.


## DroidForge 3.5.0 · Advanced Code Editor (Batches 51–60)

- Language detection and keyword highlighting for Java, Kotlin, Python, JavaScript/TypeScript, JSON, HTML, CSS, Markdown, XML, shell and plain text.
- Context completion combines language keywords with identifiers from the current source; this remains local/static and is not an LSP.
- Added collapsible outline pane and Go to Symbol navigation for common declarations and Markdown headings.
- Find & Replace supports optional case-sensitive matching and literal replacement.
- Added editor preferences for font size, word wrap and outline preference.
- Added a 2 MiB source-file opening safety limit to protect Android memory.
- Existing SAF save, multi-tab, Save All and undo/redo workflows remain.
- Application ID/signing unchanged; version 3.5.0 uses versionCode 17.

## DroidForge 3.6.0 — Advanced Project & File Management

- File Explorer supports multi-select, bulk rename with a preview, bulk delete confirmation, and SAF-based copy/move operations where the storage provider supports them.
- Added favorites and a recent-files list, plus file metadata details.
- Added filters for folders, code, text, images, and other files, and sorting by name, modified date, size, or type.
- File operations use Android Storage Access Framework document URIs. Copy/move support depends on the selected document provider; failed operations are reported instead of silently treated as successful.

## DroidForge 3.7.0 — Terminal & Development Environment

- Three persistent local terminal sessions with bounded output buffers.
- Command history (last 60 commands), selectable history entries, and a command palette.
- Local environment variables using `set KEY=VALUE`, `env`, and `unset KEY`. These values stay on the device and are not sent to GitHub Actions.
- Safe predefined task runner: `run environment`, `run android-build`, `run unit-tests`, `run android-lint`, `run dependency-report`, and `run project-audit`.
- `doctor` checks project selection, repository configuration, locally stored GitHub credential presence, and the temporary-runner model.
- Build-log shortcut opens the repository's GitHub Actions page. The console remains an allowlisted project console, not a general Linux shell; no arbitrary shell, root, or package-install commands are executed.


## DroidForge 3.8.0 — IDE & Terminal Workflow (Batches 81–90)

- **Batch 81 — Safe command batches:** run up to 20 allowlisted local console commands, one per line. Unsupported commands are skipped; this is not shell scripting.
- **Batch 82 — Terminal output tools:** search displayed output and copy it to the Android clipboard.
- **Batch 83 — File operations:** existing SAF bulk operations remain provider-dependent and report individual failures; no background queue or cancellation is claimed.
- **Batch 84 — Editor navigation:** existing editor navigation and selection tools remain; true multi-cursor editing is not included.
- **Batch 85 — Folding:** code folding is not advertised as implemented in this release.
- **Batch 86 — Project symbol index:** recursively scans common Java/Kotlin/Python/JavaScript/TypeScript/Markdown files with bounded depth, file size and result count; regex-based symbol discovery only.
- **Batch 87 — Git staging:** no local Git index is maintained; GitHub API file commits remain the supported remote workflow.
- **Batch 88 — Git history:** existing commit and compare views remain available.
- **Batch 89 — Build notifications:** workflow status is still inspected in GitHub Actions; no background push notification service is claimed.
- **Batch 90 — Regression polish:** bounded scans and policy helpers are covered by unit tests.

Version 3.8.0 uses versionCode 20. Application ID and signing configuration are unchanged.


## DroidForge 4.0.0 — Advanced IDE foundations (Batches 91–100)

- Project-wide search & replace: bounded SAF scan of supported text files, preview/count before confirmation, depth/file/size limits. Writes directly to selected files; make a backup first.
- Build output analyzer: paste Gradle/javac output and extract common error lines for triage. It does not run builds locally.
- Existing editor tabs, outline, symbols, find/replace and go-to-line remain available.
- Git history and compare remain available through GitHub API; no local Git staging/index is claimed.
- Build execution still uses temporary GitHub Actions runners.
- This release does not claim true multi-cursor, syntax-aware folding, native local Git, or a full language server.

Version 4.0.0 uses versionCode 21. Package ID and signing configuration are unchanged.


## DroidForge 4.1.0 — Split Compare (Batch 91 follow-up)

- Added a read-only split comparison view for two open editor documents.
- Shows both documents side by side in horizontally scrollable panes and reports differing line positions.
- Comparison is a lightweight line-position summary, not a semantic diff or merge tool. It does not modify either document.
- Existing project-wide search/replace and build output analyzer remain available.

Version 4.1.0 uses versionCode 22. Package ID and signing configuration are unchanged.
