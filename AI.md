# AI usage guide for @wawjs/capacitor-msauth

Context for Codex, Claude Code, Cursor and other coding agents in a Capacitor 9 app that depends on
`@wawjs/capacitor-msauth`. The plugin is a fork of `@recognizebv/capacitor-plugin-msauth` (LGPL-3.0).

## Agent instructions

Copy these notes into the project's `AGENTS.md` or `CLAUDE.md`:

```md
- This Capacitor 9 app uses `@wawjs/capacitor-msauth` to sign users in with Microsoft Entra ID, Azure AD B2C or
  Microsoft Entra External ID through MSAL (Android, iOS, web, Electron). Import `MsAuthPlugin` and `ErrorCode`
  from `@wawjs/capacitor-msauth`.
- Call it only through one auth feature service (for example `MicrosoftAuthService`), never from pages or
  components directly. The service holds the options (`clientId`, `tenant`) and exposes login and logout.
- `login({ ...options, scopes })` returns a cached token when it is valid, renews it silently when it can, and
  shows the sign-in screen only when the user has to act. `logout(options)` signs out one account, `logoutAll`
  every account.
- Treat `ErrorCode.UserCanceled` as a normal outcome (return nothing), not an error. Other codes:
  `NoAccount`, `InvalidOptions`.
- B2C and External ID need `authorityType` and the full `authorityUrl`; on the web also `knownAuthorities`.
- Never commit a client secret: there is none. The client id and tenant are public configuration.
- The package major is the Capacitor major (`9.x.y`).
```

## What it wraps

- Android: MSAL for Android 8.x. iOS: MSAL for iOS 1.x. Web and Electron: `@azure/msal-browser` 4.x with a
  popup (Electron through `@capawesome/capacitor-electron`).
- Tokens stay in the iOS Keychain or Android Keystore. Conditional Access, Intune and single sign-on through
  Authenticator or Company Portal work only through the native SDKs.

## JS API

`MsAuthPlugin.login(options)` (returns the access token and account data), `logout(options)`, `logoutAll(options)`.

## Traps

- Register a redirect URI for every platform and every key that signs the app. Android uses
  `msauth://<package name>/<signature hash>` (debug, upload and Play signing keys each have their own hash).
- Android needs the Duo SDK Maven feed in `android/build.gradle`. iOS needs the Keychain Sharing group
  `com.microsoft.adalcache`, the `msauth.$(PRODUCT_BUNDLE_IDENTIFIER)` URL scheme and the `msauthv2` and
  `msauthv3` query schemes in `Info.plist`.
- Web and Electron use a popup and a redirect URI registered in the Single-page application platform; point
  `redirectUri` at a blank page so the popup does not load the whole app.
- Coming from the original package: see `BREAKING.md` for the renames.

## Boundaries

- This repository keeps its own license (LGPL-3.0-only); do not relicense it.
- Android and iOS builds are checked in CI on native runners; the web build is checked by `verify:web`.
