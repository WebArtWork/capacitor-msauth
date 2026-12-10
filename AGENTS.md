# @wawjs/capacitor-msauth: agent guide

Capacitor plugin for Microsoft sign-in through MSAL on Android, iOS and the web. Fork of
`recognizegroup/capacitor-plugin-msauth`, published as `@wawjs/capacitor-msauth`. Workspace rules:
`../../AGENTS.md` (App ITKP) and `../../../AGENTS.md`. Our other Capacitor plugins live in the
`capacitor-plugins` monorepo; this one stays a separate repository because it is a fork.

## Branches

- `master` is the default branch and where all work happens.
- `main` is the branch of the upstream pull request (recognizegroup/capacitor-plugin-msauth#66). Never push
  to it, rebase it or delete it: that closes the pull request.

## Layout

- `src/definitions.ts`: the public API. Every member has JSDoc with `@since`; docgen writes the README API
  section from it during `npm run build`.
- `src/web.ts`: web implementation on `@azure/msal-browser` 4.x.
- `android/src/main/java/work/webart/capacitorjs/plugins/msauth/`: Android implementation (MSAL Android,
  single-account mode). Unit tests in `android/src/test`.
- `ios/Plugin/MsAuthPlugin.swift`: iOS implementation (MSAL iOS 1.x). Unit tests in `ios/PluginTests`.
  `WawjsCapacitorMsauth.podspec` and `Package.swift` both ship it.

## Rules

- Versions follow Capacitor: plugin 9.x needs Capacitor 9. The next major comes with Capacitor 10.
- Keep the API the same on every platform. Error codes are listed in `ErrorCode` in `src/definitions.ts`,
  `ErrorCode.java` and the `ErrorCode` enum in the Swift file; change all three together.
- MSAL iOS stays on 1.x while the plugin supports iOS 16: MSAL iOS 2.13 and later need iOS 17.
- Every user-facing change gets a changeset (`npm run changeset`). Releases go through the Changesets
  release pull request and npm trusted publishing; do not publish by hand unless the owner asks.
- Breaking changes are described in `BREAKING.md`.
- Conventional, plain commit messages, no AI attribution. Never use the em dash.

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
