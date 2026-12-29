# Pageport

**Plain-text notes that travel with you.** Every note is a real Markdown file inside a
`Pageport/` folder of *your own* Google Drive, so switching phones, reading notes on a PC or
walking away from the app never means losing them.

- **Android app**: Kotlin + Jetpack Compose (Material 3) in `app/`.
- **Desktop app** (Windows x64, Linux x64/ARM64, macOS Intel/Apple Silicon): Compose
  Multiplatform (JVM) in `desktopApp/`.
- **MCP server** (`mcp/`): standalone stdio MCP server (`pageport-mcp` jar) so AI agents and
  editors can read/write notes directly in Drive.
- **License**: Apache License 2.0 (see [LICENSE](LICENSE)).
- **Shared core**: `shared/` (pure Kotlin JVM): Markdown format, offline-first sync engine,
  Drive REST client, loopback + PKCE OAuth flow and typed OAuth errors. Unit tested.
- **Local storage**: SQLite on both platforms (same `notes` + `folders` schema), fully offline-first.
- **Sync**: Google Drive API v3 with the `drive.file` scope (the app only sees the files and
  folders it created itself; no Google verification or CASA audit required).
- **Languages**: Android UI is localized in English and Spanish, and Android's ⋮ → **Language**
  lets you pick **System default** (initial setting), **English** or **Español**. The choice is
  global and remembered; date formatting follows the chosen language. Desktop remains
  English-only for now. Task statuses are stored as canonical English keys (`todo`,
  `in-progress`, `on-hold`, `done`) in the Markdown files regardless of the UI language, so a
  PC in English and a phone in Spanish show the same task correctly translated.
- **Task board**: any note can become a task by giving it a `status:` in its front matter
  (`todo`, `in-progress`, `on-hold`, `done`), either from the editor's **Task** dropdown (Android
  and desktop) or with **+ New task** on the board. Android has a dedicated **Tasks** screen
  (button in the top bar): horizontally scrollable columns Todo / In progress / On hold / Done,
  card menus to change/remove status, swipe-worthy big cards, auto-refresh on resume + every
  minute while visible. **Long-press a card and drag it onto another column** to change its
  status. A lock button toggles a persisted **Read-only** mode (no drag, no status menus, no
  new-task button, cards don't open the editor) to avoid accidental changes. That makes an old
  Android phone a handy always-on desk board: install Pageport, open **Tasks**, turn on the
  read-only lock and leave it plugged in; the board syncs/refreshes on resume and every minute
  while visible, and taps cannot edit anything. Desktop has a **Tasks** view in the top bar with the same four
  columns, card menus and new-task dialog. Tasks are still plain Markdown files in your Drive;
  status changes sync like any other edit and the docs-folder bridge writes them back.
- **Markdown preview**: eye button in the Android editor; Preview/Edit toggle in the desktop
  app (`Ctrl+Shift+V`), rendered natively from the shared parser (headings, bold/italic,
  inline code, code blocks, lists and tasks, quotes, tables, links, dividers).
- **Docs hub (desktop)**: outline panel (click a heading to jump), clickable links
  (`[text](note.md)` relative paths and `[[Wiki note]]`, which creates the note if missing),
  backlinks panel, search box with result snippets and `tag:name` filters, and tags edited
  as a comma-separated field, stored in the front matter (Android keeps them when editing).
- **Local docs folder bridge (desktop)**: point Pageport at a normal folder on disk from the
  *Docs folder* button. Notes are exported there as Markdown and external changes (Zed, VS
  Code, scripts, AI agents…) are imported as note updates (marked dirty → uploaded to Drive
  on the next sync). New `.md` files become new notes; a leading `# Heading` becomes the
  title and Pageport front matter with the note id is written back. Deleting a note removes
  its file; deleting a file does not delete the note. The folder maps to a chosen **Folder in
  Pageport**: import `/home/me/ldap_docu` (with `ldap.md` and `ldap_scripts/adduser.md`) and
  the parent folder `ldap_docu` plus `ldap_docu/ldap_scripts` are created automatically and
  the files land inside (`ldap_docu/ldap.md`, `ldap_docu/ldap_scripts/adduser.md`). New
  configurations default that field to the folder's own name (empty for a folder called
  `Pageport`); existing configurations keep the root mapping until changed. The folder field
  accepts `~`, `$HOME`, `file://` URIs, wrapping quotes and relative paths (resolved from the
  user's home folder), and symlinked folders (including symlinked subfolders inside it) are
  followed, so Linux paths such as `~/ldap_docu` or `/home/you/ldap_docu` work the same as
  Windows ones. The status bar and the **Logs** dialog report how many `.md` files were found,
  unreadable files and the resolved directory, which makes Linux path/permission problems easy
  to diagnose. Checked every few seconds while the app is open. For agents that prefer tools
  instead of a folder, see the [MCP server](#mcp-server-ai-agents--editors).
- **Profiles (Android + desktop)**: keep separate Google accounts fully apart, for example
  *Personal* (personal Gmail/Drive) and *Work* (company Google Workspace account/Drive). Each
  profile has its own Google sign-in and refresh token, OAuth client credentials, notes
  database, settings, periodic sync work (Android) and Local docs folder (desktop). The theme
  is shared by all profiles. Creating a profile can copy the current OAuth client (never the
  refresh token), so you only need to sign in with the other Google account; Google always
  shows the account chooser on sign-in. Deleting a profile removes local data only; the files
  in that Drive are untouched. Existing installs keep all their data in the default
  *Personal* profile with no migration. Note: a Google Workspace admin can block third-party
  OAuth apps; in that case the client must be allowed by IT or use a project inside the org.
- **Desktop icon**: own Pageport icon for the window, the portable exe and the MSI/deb/rpm
  packages (generated by `tools/generate-icon.ps1`), with simplified, bolder drawings for the
  small sizes (16/24/32 px) so they stay readable in the Windows taskbar/tray.
- **Themes** (Android + desktop): GitHub Light High Contrast, Paper Light, Pageport Dark,
  GitHub Dark High Contrast, plus *System* (follows the OS light/dark setting).
- **Updates**: on startup Pageport checks GitHub releases and, if a newer version exists, shows
  a dialog with **Open release page**, **Don't show again for this version** and **Later**.
  Skipping stores that release (per device); the prompt stays hidden until a newer release is
  published, then appears again. On desktop the current version is shown bottom-left in the
  status bar (click it to check manually); on Android use menu ⋮ → Check for updates.
  Update checks use the public GitHub releases API of this repository (no token or account
  needed). Automatic checks fail silently when offline; manual checks report the result.
- **Desktop logs**: top bar **Logs** button shows the app log (also written to
  `%APPDATA%\Pageport\pageport.log` on Windows and `~/.config/Pageport/pageport.log` on Linux,
  rotated to `pageport.log.1` at 512 KB), including docs-folder diagnostics.

## Features

- Create, edit and delete notes with autosave; works with no connection.
- **Folders**: organize notes in nested folders that map to real folders inside `Pageport/`
  in Drive (`Pageport/Work/2026/budget-1a2b3c4d.md`). Tap the **+** button to choose between a
  new note (file icon) or a new folder (folder icon) in the current location; use the note
  menu to move notes between folders. Empty folders are synced too (`folders` table +
  `ensureFolder`/`listFolders` in the remote store). Moving a note in Drive is pulled, moving
  it in the app is pushed.
- **Two-way sync** on app open, when returning to the foreground, when leaving the editor,
  manually, and every 15 minutes via WorkManager.
- **Profiles**: separate Google accounts/Drives (personal + work) with their own local database,
  tokens and settings, while the theme stays shared. See
  [Profiles](#profiles-separate-google-accounts).
- **Never silently overwrites**: see [Sync rules](#sync-rules).
- Conflicts keep both versions as `Title (conflict YYYY-MM-DD HH.mm)`.
- Deletions go to the Drive trash.
- Built-in diagnostics log (menu ⋮ → View diagnostics → Copy) to debug without a USB cable.

## Drive layout

```
My Drive/
  Pageport/                       <- root folder, created by the app
    shopping-list-550e8400.md
    Work/
      2026/
        budget-1a2b3c4d.md
```

Each file is Markdown with YAML front matter and a visible `id` (UUID) that is the real
identity of the note; the file name is just human friendly:

```markdown
---
id: 550e8400-e29b-41d4-a716-446655440000
title: "Shopping list"
created: 2026-12-28T10:00:00Z
updated: 2026-12-28T10:05:00Z
---

Milk, eggs, bread...
```

In Drive every file also carries `appProperties.noteId = <uuid>` (private app metadata), and
the root folder carries `appProperties.pageportRoot = true`. The note body is stored verbatim.

## Sync rules

Implemented in `core/SyncEngine.kt`, tested with in-memory fakes (`SyncEngineTest`).

- Each local note keeps `dirty`, `deleted` (tombstone), `driveFileId`, `remoteModifiedAt`,
  `syncedHash` (SHA-256 of title + folder + body at the last sync) and `remoteTextHash`
  (SHA-256 of the raw Markdown last read from or written to Drive).
- **Push only after verifying the remote**: a local change is uploaded only if Drive's
  `modifiedTime` still equals the one from the last sync **and** the raw remote Markdown
  downloaded just before pushing matches `remoteTextHash`. If Drive has different content,
  nothing is uploaded.
- **Real conflicts keep both versions**: the note adopts the Drive version and the local text
  is saved as a new note `Title (conflict ...)` in the local folder, then uploaded as its own
  file. The folder also participates: the adopted note takes the remote folder, the conflict
  copy stays in the local one.
- **Spurious dirty flags do nothing**: if a note is flagged dirty but its content and folder
  equal `syncedHash`, it is treated as clean and the remote version is pulled.
- **Deletes never destroy newer remote edits**: deleting a note that changed in Drive after
  the last sync restores the remote version instead.
- **Folder moves** are pushed like any other change (Drive `addParents`/`removeParents`) and
  pulled when the file was moved in Drive.
- **Moving a whole folder** (desktop drag & drop) re-paths its notes and subfolders locally and
  stores a pending `moved_from` on the folder row; the next sync calls Drive's folder move
  (`files.update` with `addParents`/`removeParents`/`name`) so the real Drive folder keeps its
  id and children instead of being recreated, then updates the moved notes' metadata. If the
  folder never existed in Drive yet, it is created at the new path as usual.
- Files that disappear in Drive delete the local note (if clean), and vice versa.

## Project structure

```
shared/src/main/kotlin/com/pageport/notes/
  core/            NoteFormat, SyncModels, SyncEngine, Markdown, ThemeCatalog, ProfileInfo,
                   TaskStatus, UpdateChecker, PageportLog (pure Kotlin, shared)
  data/auth/       LoopbackOAuth (Desktop-app OAuth client, PKCE + loopback), BrowserLauncher
  data/drive/      GoogleDriveRemoteStore, DriveAccount (OkHttp + REST v3, kotlinx.serialization)
shared/src/test/   66 tests (Markdown, NoteFormat, Profiles, SyncEngine, Theme, UpdateChecker)

app/src/main/kotlin/com/pageport/notes/          (Android)
  PageportApp.kt   PageportApp (profile store + per-profile AppContainer cache), AppContainer
  data/local/      NotesDatabase (SQLiteOpenHelper, schema v10: notes incl. status/tags, folders, one DB per profile)
  data/            NotesRepository, Settings (per profile), ProfileStore (registry + active + theme), DiagLog
  data/auth/       GoogleAuthManager (BYO OAuth via shared LoopbackOAuth + legacy Play fallback),
                   AndroidBrowserLauncher (Chrome Custom Tabs)
  data/sync/       SyncManager (mutex + state), SyncWorker, SyncScheduler (one periodic work per profile)
  ui/notes/        NotesViewModel + NotesListScreen (folders, move dialog, profile dialog, banner, diagnostics)
  ui/tasks/        TasksViewModel + TasksBoardScreen (status columns, long-press drag, read-only lock) + TaskStatusUi
  ui/editor/       EditorViewModel + EditorScreen (task status selector, markdown preview)
  ui/setup/        SetupViewModel + SetupScreen (Google Cloud OAuth client onboarding)
  ui/theme/        Material 3 theme
  res/values/      strings.xml (English, default) · values-es/strings.xml (Spanish)

desktopApp/src/main/kotlin/com/pageport/notes/desktop/   (Windows / Linux / macOS desktop)
  Main.kt          Window + Material 3 theme; rebuilds container/controller on profile switch
  DesktopCore.kt   DesktopSettings, DesktopAuth, DesktopSyncManager, DesktopBrowserLauncher, DesktopContainer
  DesktopProfiles.kt  ProfileRegistry, GlobalSettings, DesktopEnvironment (profiles + global theme)
  DesktopStore.kt  SQLite (sqlite-jdbc) notes + folders persistence
  DesktopLog.kt    pageport.log file sink + in-app Logs dialog source
  LocalFolderBridge.kt  two-way "Local docs folder" bridge (Markdown folder ↔ notes DB)
  DesktopController.kt / DesktopApp.kt   State holder + Compose UI
desktopApp/src/test/  29 tests (DesktopStore, FolderMove, LocalFolderBridge, DesktopProfiles)

mcp/                (standalone Pageport MCP server, Kotlin/JVM, reuses :shared)
  Main.kt          stdio JSON-RPC loop, CLI (--profile, --data-dir, --version, --help)
  McpServer.kt     MCP initialize/ping/tools/list/tools/call + tool schemas
  NoteTools.kt     list/search/read/create/update notes + list folders in Drive
  PageportDesktop.kt  reads the desktop profile settings/refresh token, token cache
mcp/src/test/       4 tests (NoteTools + MCP protocol with an in-memory remote store)

docs/               Static landing + docs website (index.html, docs.html, assets/; works offline/file://)
LICENSE, NOTICE     Apache License 2.0
```

## Build and install

Requirements: JDK 17+ (Android Studio ships one in `jbr`), Android SDK (platform 36,
build-tools 37) and optionally Android Studio 2026.2+.

```powershell
$env:JAVA_HOME="${env:ProgramFiles}\Android\Android Studio\jbr"
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :shared:test :app:testDebugUnitTest :app:assembleRelease
```

- Unit tests: `.gradlew.bat :shared:test :desktopApp:test :mcp:test` (66 shared + 29 desktop +
  4 MCP = 99).
- MCP server jar: `.gradlew.bat :mcp:fatJar` → `mcp/build/dist/pageport-mcp-<version>.jar`.
- APK output: `app/build/outputs/apk/release/app-release.apk`.
- Releases are published on the GitHub Releases page of this repository.

Desktop client (needs a full JDK 17+ **with `jpackage`**, e.g. Eclipse Temurin 21, plus
`JAVA_HOME` pointing to it):

```powershell
$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
.\gradlew.bat :desktopApp:createDistributable   # app image (exe / bin launcher + bundled runtime)
.\gradlew.bat :desktopApp:packageMsi            # Windows MSI (WiX required)
.\gradlew.bat :desktopApp:packageDeb :desktopApp:packageRpm   # Linux packages (on Linux)
```

macOS app bundle (on macOS; `tools/make-icns.sh` generates the `.icns` icon from `pageport.png`):

```bash
./tools/make-icns.sh
./gradlew :desktopApp:createDistributable
```

GitHub Actions workflow `.github/workflows/desktop-release.yml` builds and attaches all
release assets on release publication (and can be run manually with `workflow_dispatch` to
verify builds):
- tests (`:shared:test :desktopApp:test :mcp:test`)
- Linux x64: `pageport-<ver>-linux-amd64.zip` (+ LICENSE inside), `.deb`, `.rpm`
- Linux ARM64: `pageport-<ver>-linux-arm64.zip` (built on an arm64 GitHub runner; + LICENSE)
- Windows x64: `pageport-<ver>-windows-amd64.zip` (+ LICENSE), `.msi`
- macOS: `pageport-<ver>-darwin-amd64.zip` and `pageport-<ver>-darwin-arm64.zip` (unsigned
  `.app` + LICENSE; see Gatekeeper note below)
- Android APK: `pageport-<ver>.apk`, release build signed in CI with the Pageport release
  keystore stored in GitHub Actions secrets (`ANDROID_KEYSTORE_BASE64`,
  `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`); `apksigner verify`
  checks the signature before uploading. Local builds without those env vars fall back to the
  debug keystore.
- MCP jar: `pageport-mcp-<ver>.jar` (contains `META-INF/LICENSE`)

> **macOS Gatekeeper:** the macOS builds are not signed or notarized (that needs a paid Apple
> Developer account). On first open macOS may block the app: use **right-click → Open** or run
> `xattr -dr com.apple.quarantine /Applications/Pageport.app`.
>
> **Android signing:** public releases are signed with the Pageport release keystore. Keep a
> backup of that keystore: Android only installs updates signed with the same key.

## Bring your own Google Cloud project (self-hosted OAuth)

Pageport ships **no OAuth credentials**. Every user connects the app to their own Google
Cloud project, so notes live in their own Drive, quotas and consent are theirs and nothing
depends on the maintainer.

1. Create a Google Cloud project (or reuse one) at
   [console.cloud.google.com](https://console.cloud.google.com).
2. **Enable the Google Drive API** (required): open
   [console.cloud.google.com/apis/library/drive.googleapis.com](https://console.cloud.google.com/apis/library/drive.googleapis.com),
   make sure your project is selected and click **Enable**. Without this step sign-in and sync fail.
3. Configure the OAuth consent screen: user type *External*, add your Gmail as a test user
   and add the scope `https://www.googleapis.com/auth/drive.file` (non-sensitive).
4. Publish the app to **In production** when you are ready: in *Testing* Google refresh tokens
   expire after 7 days. `drive.file` is non-sensitive, so no security assessment is needed.
5. Go to **Clients → Create client → Desktop app**, give it a name and copy the **Client ID**
   and **Client secret**.
6. In Pageport: menu ⋮ → **Google Cloud OAuth setup** → paste both values → **Sign in with
   Google**. The system browser opens, you grant `drive.file`, and the app stores the refresh
   token locally.

How it works under the hood: Authorization Code + PKCE with a loopback redirect
(`http://127.0.0.1:<port>/callback`); the browser is Chrome Custom Tabs on Android (and the
system browser on desktop). The client ID/secret and refresh token are kept only on the
device (app private storage / OS keychain). Since the "Desktop app" client type carries its
own credentials, the same prebuilt release works for every user and **app updates never touch
the setup**: credentials, tokens and the local database live in app/user data, not in the APK
or install directory, and the SQLite schema is migrated automatically.

Notes:

- The legacy Google Play sign-in (AuthorizationClient with an Android OAuth client bound to
  package + SHA-1) is kept only as a fallback for installs that used it before; a fresh
  install always goes through the setup screen.
- A `drive.file` token only sees files and folders the app itself created in the user's
  Drive, per user and per project.
- The desktop app uses the same flow and the same kind of OAuth client: keep phone and desktop
  on the same Google Cloud project so both see the same `Pageport/` folder. With
  [profiles](#profiles-separate-google-accounts), each profile signs in with its own Google
  account and keeps its own credentials/tokens.

## Profiles (separate Google accounts)

Profiles let you keep completely separate notebooks for different Google accounts, typically
**Personal** (your Gmail/Drive) and **Work** (your company Google Workspace account/Drive), on
the same phone and computer, without mixing notes, files, tokens or settings.

### What belongs to a profile

| | Personal (default) | Any other profile (e.g. Work) |
| --- | --- | --- |
| Google account + Drive | its own refresh token and `Pageport/` folder | its own refresh token and `Pageport/` folder |
| OAuth client ID / secret | own | own (can be copied from the active profile when creating it) |
| Notes database | `pageport.db` (Android) / `pageport.db` (desktop data dir) | `pageport-<id>.db` / `profiles/<id>/pageport.db` |
| Settings (`lastSyncAt`, email, Docs folder…) | `pageport_settings` prefs / `settings.properties` | `pageport_settings_<id>` prefs / `profiles/<id>/settings.properties` |
| Desktop Local docs folder + bridge state | own folder + `local_bridge.properties` | own folder + `profiles/<id>/local_bridge.properties` |
| Android periodic background sync | `pageport-periodic-sync-default` | `pageport-periodic-sync-<id>` |
| Theme | shared by all profiles | shared by all profiles |

The profile registry, active profile and global theme live outside the profiles: on desktop in
`profiles.properties` / `global.properties` inside the data dir; on Android in the
`pageport_profiles` SharedPreferences file.

Upgrading from 0.8.x or earlier needs **no migration**: the existing data is the default
**Personal** profile (id `default`) and keeps using the original files. The old theme is copied
to the global settings on first start.

### Creating a Work profile

1. **Desktop**: click the `Profile: Personal ▾` chip at the top of the sidebar → **Manage
   profiles…** → type a name (e.g. `Work`) → leave **Use the same OAuth client as “Personal”**
   checked → **Create & switch**. The app switches to the new profile and opens its Google
   Cloud setup screen (signed out); click **Sign in with Google**, pick the company account in
   the browser and grant access. The window title now shows `Pageport - Work`.
2. **Android**: menu ⋮ → **Profiles** → type a name → leave the reuse-OAuth-client checkbox
   checked → **Create & switch**. The top bar shows `Pageport · Work`; tap **Connect Google
   Drive** in the banner and pick the company account in the browser.
3. Notes from each profile sync only with that profile's account. On the desktop the **Docs
   folder** is configured per profile too (e.g. `Documents\Pageport` for Personal and
   `Documents\Pageport-Work` for Work).

Notes:

- **Reusing the OAuth client** only copies the Client ID and Client secret to the new profile
  (never the refresh token or the account). The same Desktop-app client can serve several
  Google accounts; the sign-in URL now sends `prompt=consent select_account`, so Google always
  shows the account chooser and never silently reuses the previous account. If your company
  requires its own Google Cloud project, paste that project's client credentials in the Work
  profile's setup screen instead.
- **Theme is global** (a device preference): changing it in one profile changes it everywhere.
- **Deleting a profile** (non-default only) removes only its local data: database, settings,
  tokens, scheduled sync work and desktop profile folder. Files in that Google Drive are not
  touched; the opposite side simply keeps its notes if you sign in again later. Deleting the
  active profile switches back to *Personal*; the default *Personal* profile itself cannot be
  deleted.
- **Sync behaviour**: on Android every *connected* profile has its own 15-minute periodic sync
  (plus sync when that profile is opened/foreground); on desktop only the *active* profile
  syncs (and polls its Docs folder) while the app is open.
- **Limits**: there is no fixed maximum number of profiles (the name is capped at 40
  characters). Each profile adds a small SQLite database and its own sync work, so 2-5 profiles
  is the comfortable range.
- **Google Workspace caveat**: an admin of your company account can block third-party OAuth
  apps. If sign-in fails with an access-blocked error, ask IT to allow the OAuth client, or use
  a Google Cloud project inside the organization with an *Internal* consent screen. Pageport
  cannot bypass that restriction.

## Desktop client (Windows / Linux)

The desktop app reuses the shared sync engine, Drive client and OAuth flow. Since 0.6.0 it
has a Zed-like layout:

- **Profiles**: the chip at the top of the sidebar (`Profile: Personal ▾`) switches between
  profiles and opens **Manage profiles…** (create, rename, delete). Each profile lives in its
  own folder under the data dir (`profiles/<id>/`), except the default *Personal* profile which
  keeps using `%APPDATA%\Pageport` (or `~/.config/Pageport`) directly. The window title shows
  the profile name when it is not the default one.
- **Sidebar**: collapsible/resizable tree of folders and notes, `+ Note` / `+ Folder`
  buttons (created inside the selected folder), search box / quick filter (`Ctrl+P`), and a
  ⋯ menu on each row (new note/folder in that folder, move, delete). **Drag & drop**: drag a
  **note** or a **folder** from the tree and drop it on a folder row (or the root `Pageport`
  row) to move it; the target folder highlights while hovering. Folders cannot be dropped on
  themselves, inside themselves or on their current parent; a folder dropped on another folder
  keeps its name and lands inside it. The note/folder is reparented in Drive on the next sync
  (a moved folder is moved in Drive as a folder, keeping its id and children).
  **Multi-select delete**: press **Select** in the sidebar to switch the tree into selection
  mode: each note and folder row gets a checkbox (the ▾/▸ arrow still expands/collapses
  folders). Pick as many notes and folders as you want, then **Delete…** → confirm; the dialog
  shows how many notes/folders are selected. Folder deletion includes everything inside them;
  selections nested inside an already selected folder are not counted twice. **Clear** empties
  the selection, **Done** leaves selection mode. All deletions go to the Drive trash on the
  next sync, exactly like single-item deletions.
  **Undo**: after any deletion (single note/folder or multiple) the status bar shows
  `Deleted N notes/folders` with an **Undo** button. It restores the snapshots; if a sync
  already ran (the Drive files went to the trash and tombstones were removed), it recreates the
  folders and uploads the notes again (new Drive files). The docs-folder bridge then writes
  their files back too. Deleting a mirrored `.md` file from the docs folder by hand never
  deletes the note: as long as the note exists, the next pass exports the file again; only
  deleting the note in Pageport (and syncing) removes both.
  Deleting a folder in Pageport also removes its mirrored `.md` files from the docs folder. To
  bring them back in a git-backed docs folder (e.g. `Documents\git\m_notas`), restore the
  `.md` files on disk (`git restore -- gpu`, or from your backup), then click **Docs folder →
  Sync now** (or wait 2.5 s): the files are imported again as notes under the matching folder
  (`m_notas/gpu/...`); no need to point the docs folder at `.../gpu` or create the folder by
  hand. Notes that no longer exist are re-uploaded to Drive as new files.
- **Tabs + editor**: tabs with close buttons, borderless title + body editor with autosave,
  a tags field (comma separated, stored in the note's front matter), a **Task** status dropdown
  (None / Todo / In progress / On hold / Done) and a **Preview** toggle (`Ctrl+Shift+V`) that
  renders the Markdown natively with clickable links.
- **Task board**: the **Tasks** button in the top bar replaces the editor area with four
  columns (Todo / In progress / On hold / Done); cards can be clicked to open the note, their
  ⋯ menu changes status or removes them from the board, and **+ New task** creates a task in
  the selected folder. **Drag a card onto another column** to change its status (the target
  column highlights and a floating chip follows the pointer; mouse drag, no long-press needed).
  The button then reads **Notes** to go back.
- **Outline panel** on the right: headings of the active note (click to jump to the section
  in the preview) and **Backlinks** (notes linking to the active one).
- **Status bar** (bottom): current version (click to check updates), Google Drive sync status,
  **Sync now**, delete **Undo**, word count, current folder, docs-folder status and the
  **Google Cloud OAuth setup** link (or **Connect Google Drive** when disconnected). The top
  bar only keeps workspace actions (sidebar, Preview/Edit, Outline, Theme, Docs folder, Logs).
- **Shortcuts**: `Ctrl+N` new note, `Ctrl+Shift+N` new folder, `Ctrl+P` search,
  `Ctrl+B` toggle sidebar, `Ctrl+W` close tab, `Ctrl+S` sync now, `Ctrl+Shift+V` preview.
- **Search**: the sidebar box filters title/body with result snippets; `tag:docs` filters by
  tag; combine both (`tag:docs api`). Clicking a tag chip in the preview runs that filter.
- **Images** in notes are shown as `[image: alt]` placeholders (attachment sync is a future
  milestone).
- **Themes**: Theme button in the top bar (and on the setup screen): GitHub Light High
  Contrast, Paper Light, Pageport Dark, GitHub Dark High Contrast, or System (follows the
  OS light/dark setting).
- **Download** the zip for your platform (one9s-style asset names, each containing `LICENSE`):
  - Windows x64: `pageport-<version>-windows-amd64.zip` → unpack and run `Pageport.exe` (or install the `.msi`).
  - Linux x64/ARM64: `pageport-<version>-linux-amd64.zip` / `pageport-<version>-linux-arm64.zip` → unpack and run `bin/Pageport` (or install the `.deb`/`.rpm`).
  - macOS Intel/Apple Silicon: `pageport-<version>-darwin-amd64.zip` / `pageport-<version>-darwin-arm64.zip` → unzip, move `Pageport.app` to Applications. The app is **unsigned**: first open with right-click → Open, or `xattr -dr com.apple.quarantine /Applications/Pageport.app`.
  - Android: `pageport-<version>.apk`; AI agents/editors: `pageport-mcp-<version>.jar`.
- **Same setup flow**: menu "Google Cloud OAuth setup" → paste the Client ID and Client
  secret of a **Desktop app** OAuth client from your own Google Cloud project → "Sign in with
  Google" opens your default browser. Use the same Google Cloud project as on Android so both
  clients see the same `Pageport/` folder in Drive.
- **Local docs folder**: click **Docs folder** in the top bar and paste any folder path to have
  Pageport export notes as Markdown there (with the same front matter and file names as
  Drive) and import edits/new `.md` files created with other tools (Zed, VS Code, scripts, AI
  agents). The **Folder in Pageport** field chooses where that local folder maps inside
  Pageport: with `ldap_docu`, a local `ldap.md` and `ldap_scripts/adduser.md` become notes in
  `ldap_docu` and `ldap_docu/ldap_scripts` (the parent folder and intermediate folders are
  created automatically, locally and in Drive); leave it empty to map the local folder to the
  Pageport root. When configuring a new local folder the field is pre-filled with the folder's
  base name (except a folder named `Pageport`, which maps to the root); existing configurations
  keep their previous root mapping until edited. Notes outside the chosen Pageport folder are
  neither exported into nor imported from that local folder, and a note moved out of it has its
  mirrored file removed. Polled every 2.5 s while the app is open; imported changes are
  uploaded to Drive on the next sync. The configured folder belongs to the active profile.
- Data lives in the user profile, outside the app folder, so updates keep everything:
  `%APPDATA%\Pageport` on Windows, `~/.config/Pageport` on Linux and
  `~/Library/Application Support/Pageport` on macOS. The default profile uses
  `settings.properties`, `pageport.db` and `local_bridge.properties` directly there; other
  profiles live in `profiles/<id>/` with the same files. Global files: `profiles.properties`
  (registry) and `global.properties` (theme).
- Sync triggers: on start, after closing the editor, manual "Sync now" button and every
  5 minutes while the window is open.
- Features: folders with breadcrumbs, new note/folder, move/delete note, editor with autosave,
  same conflict rules as Android.

## MCP server (AI agents / editors)

`pageport-mcp` is a small standalone MCP server (stdio, JSON-RPC 2.0) that lets AI agents and
editors read and write Pageport notes **directly in Google Drive**, without a watched folder.
Download `pageport-mcp-<version>.jar` from the release (or build it with `:mcp:fatJar`); it needs
Java 17+ and reuses the OAuth client + refresh token of the **connected Pageport desktop profile**,
so sign in once in the desktop app (same Google Cloud project as Android).

Tools exposed:

| Tool | What it does |
| --- | --- |
| `list_notes` | List notes with metadata (`id`, `title`, `folder`, `tags`, `status`, `created`, `updated`, `fileName`); optional `folder`, `status`, `tag` filters |
| `search_notes` | Search title/body/tags/status; optional `folder`, `status`, `tag`, `limit`; returns metadata + snippet |
| `read_note` | Read a note by `id` (full `body` + metadata) |
| `create_note` | Create a note (`title` required; `body`, `folder`, `tags`, `status` optional) → returns the note with its new `id` |
| `update_note` | Update only the given fields of a note by `id` (`title`, `body`, `folder`, `tags`, `status`) |
| `list_folders` | List folder paths under `Pageport/` |

Notes are written as normal Pageport `.md` files (front matter + `appProperties.noteId`, including
`status:` for tasks), so they show up in Pageport desktop/Android on the next sync. There is no
delete tool on purpose.

Example generic MCP client configuration (Claude Desktop style; adapt to Zed/VS Code):

```json
{
  "mcpServers": {
    "pageport": {
      "command": "java",
      "args": ["-jar", "C:/Users/you/Downloads/pageport-mcp-1.0.0.jar"]
    }
  }
}
```

Configuration options:

- `--profile <id|name>` (or `PAGEPORT_PROFILE`): desktop profile to use (default: active profile in
  the desktop app; ids or names like `Work` work).
- `--data-dir <path>` (or `PAGEPORT_DATA_DIR`): override the Pageport data dir (`%APPDATA%\Pageport`,
  `~/.config/Pageport`, `~/Library/Application Support/Pageport`).
- `PAGEPORT_CLIENT_ID`, `PAGEPORT_CLIENT_SECRET`, `PAGEPORT_REFRESH_TOKEN` env vars override the
  profile credentials (e.g. on a headless machine without the desktop app).
- The server logs its profile dir/account to stderr; stdout is protocol-only. `--help` and
  `--version` print usage/version.

## License

Pageport is released under the [Apache License 2.0](LICENSE) (see also [NOTICE](NOTICE)).
The full license text is included in every desktop release zip and in the MCP jar
(`META-INF/LICENSE`).

## Landing page and docs site

`docs/` contains a static landing + documentation website in the style of the other
SergioZ3R0 projects (dark theme, hero, features, downloads table, quick start, FAQ, docs
sidebar) published at **https://pageport.scszero.com**. It uses only relative links and no
backend, so you can open `docs/index.html` and `docs/docs.html` directly from disk or serve
the folder with any static host / GitHub Pages. The folder includes:
- `CNAME` (`pageport.scszero.com`), `robots.txt`, `sitemap.xml` (`/` and `/docs.html`)
- `pageport.svg` favicon + `apple-touch-icon.png`
- `pageport_banner.png` 1200×630 Open Graph / Twitter share image
- full Open Graph + Twitter Card meta tags and `SoftwareApplication` JSON-LD on the landing
  (plus canonical/OG tags on `docs.html`)
- privacy-friendly GoatCounter analytics (`https://pageport.goatcounter.com/count`) on both
  pages

The header includes a **Portfolio** link to https://www.scszero.com.

## Known limitations / roadmap

- Desktop strings are English-only for now; Markdown images in the preview are placeholders
  until attachment (binary) sync exists; search is in-memory (fine for personal vaults, SQLite
  FTS can come later).
- Profiles: the desktop only syncs the active profile while the app is open (no background
  sync of inactive profiles); the theme is shared, not per profile; Google Workspace admins can
  block third-party OAuth apps (see [Profiles](#profiles-separate-google-accounts)).
- With `drive.file` the app does not see `.md` files added by hand to `Pageport/` from a PC.
  Edits to files the app created are picked up fine. (Opening the Drive folder with the Google
  Picker would grant access to arbitrary files and is a possible future enhancement.)
- MCP server: no delete tool, no interactive sign-in (reuses a connected desktop profile or env
  credentials), tools write to Drive so other devices see changes on their next sync; a direct
  local-docs bridge remains available for file-based agents.
- Task board: one board per profile (all notes with a status), fixed statuses, no due dates,
  priorities, card order or filters yet; read-only is a local device preference; Android drag
  & drop uses long-press (no auto-scroll while dragging across columns).
- Deleting a folder with its contents works; renaming a folder in place is not available yet
  (drag a folder onto another folder or the root to move it; folder moves made in Drive are
  pulled).
- Search, tags, attachments, checklists, reminders and home-screen widget are not implemented.
- Editing notes with Drive's web Markdown editor may delay the save; the app pulls as soon as
  Drive actually commits the change.

See [CHANGELOG.md](CHANGELOG.md) for the version history.
