# @wawjs/capacitor-msauth

Capacitor plugin to sign in with Microsoft Entra ID, Azure AD B2C and Microsoft Entra External ID
(CIAM) through the Microsoft Authentication Library (MSAL) on Android, iOS, the web and Electron.

This is a fork of [`@recognizebv/capacitor-plugin-msauth`](https://github.com/recognizegroup/capacitor-plugin-msauth),
maintained by [Web Art Work](https://webart.work). Moving from the original package takes a few renames:
see [BREAKING.md](BREAKING.md).

## What it is for

The plugin signs users in with their Microsoft account (work, school or personal, or the customers of an
Azure AD B2C or Microsoft Entra External ID tenant) and gives the app access tokens for Microsoft Graph and
for APIs protected by Microsoft Entra ID. On Android and iOS it uses the native Microsoft Authentication
Library (MSAL), which a sign-in page inside the app's WebView cannot replace:

- **Tokens that stay valid.** MSAL keeps the tokens in the iOS Keychain or the Android Keystore and renews
  them silently, so the app can keep calling Microsoft Graph (mail, calendar, OneDrive, SharePoint, Teams)
  or its own Entra-protected API without asking the user to sign in again.
- **Company policies.** Tenants that use Conditional Access (for example "only from a compliant device") or
  Intune app protection check the device through the Microsoft Authenticator or Company Portal app. Only a
  native SDK can talk to them.
- **Single sign-on.** A user already signed in through Authenticator or Company Portal signs in without
  typing a password. Passwordless and certificate-based sign-in work as well.
- **One API on every platform.** The same `login`, `logout` and `logoutAll` calls work on Android, iOS, the
  web and Electron (through Capawesome's Electron platform). On the web and in Electron the plugin uses
  MSAL.js.

## Compatibility

The major version of the plugin follows the major version of Capacitor.

| Plugin | Capacitor | Android | iOS | MSAL |
| --- | --- | --- | --- | --- |
| 9.x | 9.x | API 26+ | 16.0+ | Android 8.x, iOS 1.x, `@azure/msal-browser` 4.x |

Electron is supported through [Capawesome's Electron platform](https://github.com/capawesome-team/capacitor-electron)
(`@capawesome/capacitor-electron`), which runs the web implementation of the plugin.

## Installation

```bash
npm install @wawjs/capacitor-msauth
npx cap sync
```

## Setup

### App registration

1. Create an app registration in the [Microsoft Entra admin center](https://entra.microsoft.com).
2. Under **Authentication**, add a platform for every platform your app runs on:
   - **iOS / macOS**: the bundle identifier of the app (Xcode, General tab).
   - **Android**: the package name and the signature hash of every key that signs the app (see
     [Android](#android)).
   - **Single-page application**: the redirect URI of the web app (see [Web](#web)).

### Android

The plugin registers the MSAL redirect activity in its own manifest and reads the signature hash of the key
that signed the installed app, so the redirect URI is always `msauth://<package name>/<signature hash>`
for the build that runs. Register that URI for every key you sign with (debug, upload and Play app signing):
the plugin logs the redirect URI it uses, and a wrong `redirectUri` is rejected with the URI it expected.

To print a hash from a keystore:

```bash
keytool -exportcert -alias androiddebugkey -keystore ~/.android/debug.keystore | openssl sha1 -binary | openssl base64
```

MSAL needs the Duo SDK feed. Add it to the repositories in `android/build.gradle`:

```groovy
allprojects {
    repositories {
        google()
        mavenCentral()
        maven {
            url = 'https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1'
        }
    }
}
```

#### Variables

Set these in the `ext` block of `android/variables.gradle` to override the defaults:

- `msalVersion`: version of `com.microsoft.identity.client:msal` (default: `8.7.1`)

### iOS

1. Under **Signing & Capabilities**, add the **Keychain Sharing** capability with the keychain group
   `com.microsoft.adalcache`.
2. Add the URL scheme and the schemes of the Microsoft Authenticator app to `ios/App/App/Info.plist`:

   ```xml
   <key>CFBundleURLTypes</key>
   <array>
       <dict>
           <key>CFBundleURLSchemes</key>
           <array>
               <string>msauth.$(PRODUCT_BUNDLE_IDENTIFIER)</string>
           </array>
       </dict>
   </array>
   <key>LSApplicationQueriesSchemes</key>
   <array>
       <string>msauthv2</string>
       <string>msauthv3</string>
   </array>
   ```

The plugin handles the redirect back from the browser or the Authenticator app itself, through the URL
handling Capacitor already does in its `AppDelegate` and `SceneDelegate`. No AppDelegate code is needed.

### Web

The web implementation uses a popup. The redirect URI must be registered in the **Single-page
application** platform and be served from the same origin as the app. It defaults to the current page
URL; set `redirectUri` to a blank page (for example `/redirect.html`) so the popup does not load the
whole app.

### Electron

Set it up like the [web](#web): the Electron window signs in with the same popup, so register the redirect
URI it uses in the **Single-page application** platform, or set `redirectUri` to a page you registered.

## Usage

```typescript
import { ErrorCode, MsAuthPlugin } from '@wawjs/capacitor-msauth';

const options = {
  clientId: '00000000-0000-0000-0000-000000000000',
  tenant: 'contoso.onmicrosoft.com',
};

const login = async () => {
  try {
    const result = await MsAuthPlugin.login({ ...options, scopes: ['User.Read'] });
    return result.accessToken;
  } catch (error) {
    if ((error as { code?: string }).code === ErrorCode.UserCanceled) {
      return undefined;
    }
    throw error;
  }
};

const logout = async () => {
  await MsAuthPlugin.logout(options);
};
```

`login(...)` returns a cached token when it is still valid, refreshes it silently when it can, and only
shows the sign-in screen when the user has to act.

### Azure AD B2C and Microsoft Entra External ID

Set `authorityType` and the full `authorityUrl`. On the web, also pass the host in `knownAuthorities`:

```typescript
await MsAuthPlugin.login({
  clientId: '00000000-0000-0000-0000-000000000000',
  authorityType: 'B2C',
  authorityUrl: 'https://contoso.b2clogin.com/contoso.onmicrosoft.com/B2C_1_signin',
  knownAuthorities: ['contoso.b2clogin.com'],
  scopes: ['https://contoso.onmicrosoft.com/api/read'],
});
```

## Changelog

Every version lists its changes, each with a link to the pull request that made it, in
[CHANGELOG.md](CHANGELOG.md) (also inside the npm package) and in the
[GitHub Releases](https://github.com/WebArtWork/capacitor-msauth/releases).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for the pull request and release flow.

## License

LGPL-3.0, see [LICENSE](LICENSE). The plugin was created by [Recognize](https://www.recognize.nl).

## API

<docgen-index>

* [`login(...)`](#login)
* [`logout(...)`](#logout)
* [`logoutAll(...)`](#logoutall)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### login(...)

```typescript
login(options: LoginOptions) => Promise<LoginResult>
```

Sign the user in and return an access token for the requested scopes.

The plugin first tries to get a token silently for the signed-in account and falls back to the
interactive sign-in when that is not possible.

Rejects with `USER_CANCELED` when the user closes the sign-in screen and with `INVALID_OPTIONS`
when the options are not valid.

| Param         | Type                                                  |
| ------------- | ----------------------------------------------------- |
| **`options`** | <code><a href="#loginoptions">LoginOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#loginresult">LoginResult</a>&gt;</code>

**Since:** 9.0.0

--------------------


### logout(...)

```typescript
logout(options: LogoutOptions) => Promise<void>
```

Sign the current account out.

Rejects with `NO_ACCOUNT` when no account is signed in.

| Param         | Type                                                |
| ------------- | --------------------------------------------------- |
| **`options`** | <code><a href="#baseoptions">BaseOptions</a></code> |

**Since:** 9.0.0

--------------------


### logoutAll(...)

```typescript
logoutAll(options: LogoutOptions) => Promise<void>
```

Sign every cached account out.

Resolves when no account is signed in. On Android the plugin works in single-account mode, so this
is the same as `logout(...)`, except that it also resolves when no account is signed in.

| Param         | Type                                                |
| ------------- | --------------------------------------------------- |
| **`options`** | <code><a href="#baseoptions">BaseOptions</a></code> |

**Since:** 9.0.0

--------------------


### Interfaces


#### LoginResult

| Prop              | Type                                        | Description                                                          | Since |
| ----------------- | ------------------------------------------- | -------------------------------------------------------------------- | ----- |
| **`accessToken`** | <code>string</code>                         | The access token for the requested scopes.                           | 9.0.0 |
| **`idToken`**     | <code>string</code>                         | The ID token of the signed-in account.                               | 9.0.0 |
| **`scopes`**      | <code>string[]</code>                       | The scopes the access token was granted for.                         | 9.0.0 |
| **`expiresOn`**   | <code>number</code>                         | When the access token expires, in milliseconds since the Unix epoch. | 9.0.0 |
| **`account`**     | <code><a href="#account">Account</a></code> | The signed-in account.                                               | 9.0.0 |


#### Account

| Prop           | Type                | Description                                            | Since |
| -------------- | ------------------- | ------------------------------------------------------ | ----- |
| **`username`** | <code>string</code> | The username of the account, usually an email address. | 9.0.0 |
| **`tenantId`** | <code>string</code> | The ID of the tenant the account signed in to.         | 9.0.0 |


#### LoginOptions

| Prop         | Type                                      | Description                                                                                                 | Default                       | Since |
| ------------ | ----------------------------------------- | ----------------------------------------------------------------------------------------------------------- | ----------------------------- | ----- |
| **`scopes`** | <code>string[]</code>                     | The scopes to request. MSAL always adds `openid`, `profile` and `offline_access`. Do not include them here. |                               | 9.0.0 |
| **`prompt`** | <code><a href="#prompt">Prompt</a></code> | What the sign-in screen asks the user for when the interactive sign-in is needed.                           | <code>'select_account'</code> | 9.0.0 |


#### BaseOptions

| Prop                              | Type                                                    | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 | Default               | Since |
| --------------------------------- | ------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------- | ----- |
| **`clientId`**                    | <code>string</code>                                     | The application (client) ID of the app registration.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |                       | 9.0.0 |
| **`tenant`**                      | <code>string</code>                                     | The tenant to sign in to: a tenant ID, a domain, `common`, `organizations` or `consumers`. Used to build the authority URL when `authorityUrl` is not set.                                                                                                                                                                                                                                                                                                                                                                                                                                                  | <code>'common'</code> | 9.0.0 |
| **`domainHint`**                  | <code>string</code>                                     | A domain hint that skips the account picker for federated tenants.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |                       | 9.0.0 |
| **`authorityType`**               | <code><a href="#authoritytype">AuthorityType</a></code> | The type of the authority. - `AAD`: Microsoft Entra ID (work, school and personal Microsoft accounts). - `B2C`: Azure AD B2C. - `CIAM`: Microsoft Entra External ID.                                                                                                                                                                                                                                                                                                                                                                                                                                        | <code>'AAD'</code>    | 9.0.0 |
| **`authorityUrl`**                | <code>string</code>                                     | The full authority URL. Overrides `tenant`. Required for `B2C` (for example `https://contoso.b2clogin.com/contoso.onmicrosoft.com/B2C_1_signin`) and `CIAM` (for example `https://contoso.ciamlogin.com/contoso.onmicrosoft.com`).                                                                                                                                                                                                                                                                                                                                                                          |                       | 9.0.0 |
| **`knownAuthorities`**            | <code>string[]</code>                                   | Hosts of the authorities the app trusts. Needed for `B2C` and `CIAM` authorities. Only available on Web, Electron and iOS. On iOS the plugin trusts the configured `B2C` or `CIAM` authority automatically.                                                                                                                                                                                                                                                                                                                                                                                                 |                       | 9.0.0 |
| **`keyHash`**                     | <code>string</code>                                     | The signature hash of the app's signing key, as registered in the Android platform of the app registration. The redirect URI is `msauth://&lt;package name&gt;/&lt;url encoded key hash&gt;`. Only available on Android. Optional: by default the plugin reads the hash of the key that signed the installed app (debug key, upload key or Play app signing key), so it always matches the build.                                                                                                                                                                                                           |                       | 9.0.0 |
| **`brokerRedirectUriRegistered`** | <code>boolean</code>                                    | Set to `true` when the broker redirect URI is registered, so the plugin can sign in through the Microsoft Authenticator or Company Portal app. Only available on Android.                                                                                                                                                                                                                                                                                                                                                                                                                                   | <code>false</code>    | 9.0.0 |
| **`redirectUri`**                 | <code>string</code>                                     | The redirect URI. It must be registered in the app registration. - Android: `msauth://&lt;package name&gt;/&lt;url encoded signature hash&gt;`. The plugin checks that it uses the app's package name and the hash of the key that signed the installed app, and rejects with `INVALID_OPTIONS` (naming the expected URI) when it does not. Defaults to that URI. - iOS: defaults to `msauth.&lt;bundle id&gt;://auth`. MSAL checks the value. - Web and Electron: a page of the app's origin, registered in the Single-page application platform. Defaults to the current page URL without query and hash. |                       | 9.0.0 |


### Type Aliases


#### Prompt

<code>'login' | 'none' | 'consent' | 'create' | 'select_account'</code>


#### LogoutOptions

<code><a href="#baseoptions">BaseOptions</a></code>


#### AuthorityType

<code>'AAD' | 'B2C' | 'CIAM'</code>

</docgen-api>
