# @wawjs/capacitor-msauth

## 9.0.2

### Patch Changes

- [#4](https://github.com/WebArtWork/capacitor-msauth/pull/4) [`e489132`](https://github.com/WebArtWork/capacitor-msauth/commit/e4891325e6478b92c6e80f0129d5b5720334fc77) Thanks [@CrackerakiUA](https://github.com/CrackerakiUA)! - The package homepage on npm now opens the Microsoft sign-in page of the demo app, capacitor-app.webart.work.

## 9.0.1

### Patch Changes

- [#1](https://github.com/WebArtWork/capacitor-msauth/pull/1) [`318e672`](https://github.com/WebArtWork/capacitor-msauth/commit/318e672d24c577dd84ae6615272ffec4828cdf29) Thanks [@CrackerakiUA](https://github.com/CrackerakiUA)! - The `@capacitor/core` peer is now `^9.0.0` instead of `>=9.0.0`, so npm warns when an app uses a Capacitor major the plugin does not support.

- [#3](https://github.com/WebArtWork/capacitor-msauth/pull/3) [`37ad78a`](https://github.com/WebArtWork/capacitor-msauth/commit/37ad78a18c331145567354d0c7563d22fe9389a3) Thanks [@CrackerakiUA](https://github.com/CrackerakiUA)! - Adds `AI.md` to the package: notes for coding agents that work in an app using this plugin (what it wraps, the JS API, usage rules and traps).

## 9.0.0

### Major Changes

- Release the plugin as `@wawjs/capacitor-msauth`, the fork of `@recognizebv/capacitor-plugin-msauth` 3.6.2 maintained by Web Art Work. See [BREAKING.md](BREAKING.md).
- Support Capacitor 9: Android API 26+ with `compileSdk` 37, AGP 9 and Gradle 9; iOS 16.0+ with CocoaPods and Swift Package Manager.
- Android: MSAL 8.7.1. Web: `@azure/msal-browser` 4.x.
- iOS: handle the MSAL redirect without changes to the `AppDelegate`.
- Return `expiresOn` and `account` from `login(...)`, and reject with the error codes `USER_CANCELED`, `NO_ACCOUNT` and `INVALID_OPTIONS`.
- Android: `keyHash` is optional, the plugin reads the signature hash of the installed app and registers the redirect activity itself.
- Add the `redirectUri` option on every platform. On Android the plugin checks it against the package name and the signing key.
- Android: write the MSAL configuration inside the app's files directory and delete it after use.
