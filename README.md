# Capacitor Plugin MS auth
This plugin contains an implementation of MSAL for Capacitor. 

## Installation
* `yarn add @recognizebv/capacitor-plugin-msauth`
* `npx cap sync`
* Create an app registration
* In the app registration, go to Authentication, and then Add platform, and then iOS/macOS
* You will be asked for a bundle identifier, which you can find in Xcode (under the General tab of your project)
* Do the same for Android. When asked for the package name, use the name defined in `AndroidManifest.xml`.
* In the Signature section, generate a hash for your key. You will need this key hash later.
* (iOS) Add a new keychain group to your project's Signing & Capabilities. The keychain group should be `com.microsoft.adalcache`
* (iOS) Configure URL-schemes by adding the following to your `Info.plist` file:
```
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
* (iOS) Add `import RecognizebvCapacitorPluginMsauth` to the top of the AppDelegate file to ensure that the library is linked
* (iOS) if your app's AppDelegate already implements a `application(_ app: UIApplication, open url: URL, options: [UIApplication.OpenURLOptionsKey : Any] = [:]) -> Bool` function, you should add the following code inside this method:
```swift
if MsAuthPlugin.checkAppOpen(url: url, options: options) == true {
    return true
}
```

* (Android) In the `AndroidManifest.xml` file, append the following code within the `<application>` section:
```xml
<activity
        android:name="com.microsoft.identity.client.BrowserTabActivity"
        android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="msauth"
              android:host="<package name>"
              android:path="/<key hash, with prepending slash>" />
    </intent-filter>
</activity>
```

Note that there are two placeholders, one for you package name and one for the key hash.

* (Android) Add the following snippet to the `build.gradle` file in the `android/` folder
```gradle
allprojects {
    repositories {
        maven {
            url 'https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1'
        }
    }
}
```

* (Android) Register the plugin in the main activity

## Usage
Usage of the plugin is fairly simple, as it has just two methods: `login` and `logout`.

### Login
```typescript
import {Plugins} from '@capacitor/core';

const {MsAuthPlugin} = Plugins;

const result = await MsAuthPlugin.login({
    clientId: '<client id>',
    tenant: '<tenant, defaults to common>',
    domainHint: '<domainHint>',
    scopes: ['<scopes, defaults to no scopes>'],
    keyHash: '<Android only, the key hash as obtained above>',
    authorityType: '<AAD/B2C/CIAM>',
    authorityUrl: '<To sign the user into a specific CIAM tenant, configure with a specific authority. For example: https://xxx.ciamlogin.com/dddd5555-eeee-6666-ffff-00001111aaaa>',
});

const accessToken = result.accessToken;
```

### Logout
```typescript
import {Plugins} from '@capacitor/core';

const {MsAuthPlugin} = Plugins;

await MsAuthPlugin.logout({
    clientId: '<client id>',
    tenant: '<tenant, defaults to common>',
    domainHint: '<domainHint>',
    keyHash: '<Android only, the key hash as obtained above>',
});
```
## MSAL Versions
There are some scenarios where the default project may be generated in such a way which prevents a build from succeeding. To get around this, a variable has been exposed to allow users to configure the Microsoft Authentication library version. By setting the `recognizebvMSALVersion` variable in your root `build.gradle` you can override the default version used during dependency resolution. See this [issue](https://github.com/recognizegroup/capacitor-plugin-msauth/issues/42) for more details. Here's an example you can place in your root `build.gradle` file to override the MSAL version.

```groovy
ext {
  recognizebvMSALVersion = '5.3.0' // This version fixed the open telemetry issue described in issue #42.
}
```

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

| Prop                              | Type                                                    | Description                                                                                                                                                                                                                                    | Default                                                   | Since |
| --------------------------------- | ------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------- | ----- |
| **`clientId`**                    | <code>string</code>                                     | The application (client) ID of the app registration.                                                                                                                                                                                           |                                                           | 9.0.0 |
| **`tenant`**                      | <code>string</code>                                     | The tenant to sign in to: a tenant ID, a domain, `common`, `organizations` or `consumers`. Used to build the authority URL when `authorityUrl` is not set.                                                                                     | <code>'common'</code>                                     | 9.0.0 |
| **`domainHint`**                  | <code>string</code>                                     | A domain hint that skips the account picker for federated tenants.                                                                                                                                                                             |                                                           | 9.0.0 |
| **`authorityType`**               | <code><a href="#authoritytype">AuthorityType</a></code> | The type of the authority. - `AAD`: Microsoft Entra ID (work, school and personal Microsoft accounts). - `B2C`: Azure AD B2C. - `CIAM`: Microsoft Entra External ID.                                                                           | <code>'AAD'</code>                                        | 9.0.0 |
| **`authorityUrl`**                | <code>string</code>                                     | The full authority URL. Overrides `tenant`. Required for `B2C` (for example `https://contoso.b2clogin.com/contoso.onmicrosoft.com/B2C_1_signin`) and `CIAM` (for example `https://contoso.ciamlogin.com/contoso.onmicrosoft.com`).             |                                                           | 9.0.0 |
| **`knownAuthorities`**            | <code>string[]</code>                                   | Hosts of the authorities the app trusts. Needed for `B2C` and `CIAM` authorities. Only available on Web and iOS. On iOS the plugin trusts the configured `B2C` or `CIAM` authority automatically.                                              |                                                           | 9.0.0 |
| **`keyHash`**                     | <code>string</code>                                     | The signature hash of the app's signing key, as registered in the Android platform of the app registration. The redirect URI is `msauth://&lt;package name&gt;/&lt;url encoded key hash&gt;`. Only available on Android, where it is required. |                                                           | 9.0.0 |
| **`brokerRedirectUriRegistered`** | <code>boolean</code>                                    | Set to `true` when the broker redirect URI is registered, so the plugin can sign in through the Microsoft Authenticator or Company Portal app. Only available on Android.                                                                      | <code>false</code>                                        | 9.0.0 |
| **`redirectUri`**                 | <code>string</code>                                     | The redirect URI of the web app. It must be registered in the Single-page application platform of the app registration. Only available on Web.                                                                                                 | <code>The current page URL without query and hash.</code> | 9.0.0 |


### Type Aliases


#### Prompt

<code>'login' | 'none' | 'consent' | 'create' | 'select_account'</code>


#### LogoutOptions

<code><a href="#baseoptions">BaseOptions</a></code>


#### AuthorityType

<code>'AAD' | 'B2C' | 'CIAM'</code>

</docgen-api>
