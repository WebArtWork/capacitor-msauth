# @wawjs/capacitor-msauth: agent guide

Capacitor plugin for Microsoft sign-in through MSAL on Android, iOS, the web and Electron. Fork of
`recognizegroup/capacitor-plugin-msauth`, published as `@wawjs/capacitor-msauth`. Workspace rules:
`../../AGENTS.md` (App ITKP) and `../../../AGENTS.md`. Our other Capacitor plugins live in the
`capacitor-plugins` monorepo; this one stays a separate repository because it is a fork.

Purpose: Microsoft sign-in through native MSAL, for apps that keep calling Microsoft Graph or Entra-protected
APIs, serve company tenants (Conditional Access, Intune, broker single sign-on), or use B2C or External ID.
The README section "What it is for" is the public version of this; keep both in step.

## Branches

- `master` is the default branch and where all work happens.
- `main` is the branch of the upstream pull request (recognizegroup/capacitor-plugin-msauth#66). Never push
  to it, rebase it or delete it: that closes the pull request.

## Layout

- `src/definitions.ts`: the public API. Every member has JSDoc with `@since`; docgen writes the README API
  section from it during `npm run build`.
- `src/web.ts`: web implementation on `@azure/msal-browser` 4.x. It also serves Electron: Capawesome's
  Electron platform (`@capawesome/capacitor-electron`) runs the web implementation, so a change here must
  keep working in an Electron window.
- `android/src/main/java/work/webart/capacitorjs/plugins/msauth/`: Android implementation (MSAL Android,
  single-account mode). Unit tests in `android/src/test`.
- `ios/Plugin/MsAuthPlugin.swift`: iOS implementation (MSAL iOS 1.x). Unit tests in `ios/PluginTests`.
  `WawjsCapacitorMsauth.podspec` and `Package.swift` both ship it.

## Rules

- Versions follow Capacitor: plugin 9.x needs Capacitor 9. The next major comes with Capacitor 10.
- Keep the API the same on every platform. Error codes are listed in `ErrorCode` in `src/definitions.ts`,
  `ErrorCode.java` and the `ErrorCode` enum in the Swift file; change all three together.
- MSAL iOS stays on 1.x while the plugin supports iOS 16: MSAL iOS 2.13 and later need iOS 17.
- Breaking changes are described in `BREAKING.md`.
- Conventional, plain commit messages, no AI attribution. Never use the em dash.

## Pull requests and releases (agents open them)

Follow `CONTRIBUTING.md`; this is the checklist for agents. Codex reviews every pull request, a developer approves
and merges; agents never merge a pull request, never merge the release pull request and never publish by hand
unless the owner asks.

1. `git switch master && git pull`, then `git switch -c <type>/<short-name>` (`fix/`, `feat/`, `docs/`, `chore/`).
2. Make the change with its tests. Run `npm run build`, `npm run lint` (Prettier and ESLint; SwiftLint runs on
   macOS only) and `npm run verify:android`.
3. Write the changeset by hand as `.changeset/<short-name>.md` (the interactive `npm run changeset` needs a
   terminal):

   ```md
   ---
   '@wawjs/capacitor-msauth': patch
   ---

   iOS: `logout(...)` resolves when the account was already removed.
   ```

   `patch` for fixes, `minor` for new options, methods or platform support, never `major` (majors follow
   Capacitor). The text is the changelog entry for app developers: what changes for them and what they must do,
   in one or two sentences, platform first when only one is affected. Changes that ship nothing (CI, docs)
   need no changeset when they do not touch published files; otherwise add an empty one
   (`npx changeset --empty`).
4. Commit in conventional style (`fix(ios): ...`), plain message, no AI attribution, then push the branch.
5. Open the pull request with `gh pr create --base master` and a body that follows
   `.github/PULL_REQUEST_TEMPLATE.md`: what changes for apps, platforms, migration (or "None."), how it was
   tested, the checklist. Repeat the changeset text in "What changes for apps".
6. Watch CI. Fix failures on the branch. The Changeset job fails when published files changed without a
   changeset; the Preview release job also runs `scripts/release-dry-run.mjs`, npm's publish checks on what the
   release would publish.
7. Codex reviews the pull request when it is opened for review (comment `@codex review` if no review starts;
   drafts get none). Decide each finding: fix it on the branch, or reply on the comment with a one-line reason
   to skip it. Then tell the owner what was fixed and what was skipped.
8. After a developer merges, the Release workflow opens or updates `chore(release): publish @wawjs/capacitor-msauth`.
   Check that its version bump and `CHANGELOG.md` entry are right and tell the owner; merging it releases.
9. A breaking change happens only with a Capacitor major and also updates `BREAKING.md`.

## Commands

```bash
npm ci
npm run build          # docgen, tsc, rollup
npm run lint           # eslint, prettier, swiftlint (macOS)
npm run fmt
npm run verify:android # Gradle build and unit tests
npm run verify:ios     # macOS only: CocoaPods build
npm run verify:ios:spm # macOS only: Swift Package Manager build
```

On Windows, Gradle needs JDK 21 or later (Android Studio's `jbr` works). With JDK 25, Mockito needs
`JAVA_TOOL_OPTIONS=-Dnet.bytebuddy.experimental=true`. iOS is built and linted by CI on the self-hosted Mac.
