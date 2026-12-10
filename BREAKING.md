# Breaking changes

This document lists the changes you need to make when you upgrade to a new major version of the plugin.

## Version 9.0.0

Version 9.0.0 is the first release as `@wawjs/capacitor-msauth`. It replaces
`@recognizebv/capacitor-plugin-msauth` 3.x. The JavaScript methods and their options did not change.

### Capacitor 9

The plugin needs Capacitor 9: Android API 26 or later with `compileSdk` 37, and iOS 16.0 or later. Follow the
[Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) first.

### Package name

Replace the package and the imports:

```bash
npm uninstall @recognizebv/capacitor-plugin-msauth
npm install @wawjs/capacitor-msauth
npx cap sync
```

```diff
- import { MsAuthPlugin } from '@recognizebv/capacitor-plugin-msauth';
+ import { MsAuthPlugin } from '@wawjs/capacitor-msauth';
```

### iOS

- The CocoaPod and the Swift package product are now `WawjsCapacitorMsauth` (before:
  `RecognizebvCapacitorPluginMsauth`). `npx cap sync` updates the `Podfile` or `CapApp-SPM`. If you added
  `import RecognizebvCapacitorPluginMsauth` to your `AppDelegate`, remove it.
- The plugin now handles the MSAL redirect itself. Remove the `MsAuthPlugin.checkAppOpen(...)` call from
  `AppDelegate.application(_:open:options:)`. Keep Capacitor's own `ApplicationDelegateProxy` call there.
  `checkAppOpen` still exists for apps that need it.

### Android

- The Gradle variable that sets the MSAL version is now `msalVersion` (before: `recognizebvMSALVersion`),
  and the default is now MSAL 8.7.1 (before: 5.x).
- `keyHash` is optional: the plugin reads the hash of the key that signed the app. The plugin also registers
  `BrowserTabActivity` itself, so you can remove it from your `AndroidManifest.xml` (keeping it does no
  harm).
- The Java package is now `work.webart.capacitorjs.plugins.msauth` (before: `nl.recognize.msauthplugin`). This
  only matters if you register the plugin by hand or reference its classes in ProGuard rules.

### Web and Electron

- `@azure/msal-browser` is now 4.x (before: 2.x).
- The redirect URI of the popup defaults to the current page URL without query and hash (before: the full
  URL). Register that URI, or set the new `redirectUri` option to a page you registered.

### Results and errors

- `login(...)` resolves with `expiresOn` and `account` as well (see `LoginResult`).
- Rejected calls carry a `code` where the plugin knows the reason: `USER_CANCELED`, `NO_ACCOUNT` or
  `INVALID_OPTIONS` (see `ErrorCode`). Error messages changed; check the `code` instead of the message.
- `logoutAll(...)` resolves when no account is signed in, on Android as well.
