# @wawjs/capacitor-msauth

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
