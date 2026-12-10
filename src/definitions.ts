export interface MsAuthPlugin {
  /**
   * Sign the user in and return an access token for the requested scopes.
   *
   * The plugin first tries to get a token silently for the signed-in account and falls back to the
   * interactive sign-in when that is not possible.
   *
   * Rejects with `USER_CANCELED` when the user closes the sign-in screen and with `INVALID_OPTIONS`
   * when the options are not valid.
   *
   * @since 9.0.0
   */
  login(options: LoginOptions): Promise<LoginResult>;
  /**
   * Sign the current account out.
   *
   * Rejects with `NO_ACCOUNT` when no account is signed in.
   *
   * @since 9.0.0
   */
  logout(options: LogoutOptions): Promise<void>;
  /**
   * Sign every cached account out.
   *
   * Resolves when no account is signed in. On Android the plugin works in single-account mode, so this
   * is the same as `logout(...)`, except that it also resolves when no account is signed in.
   *
   * @since 9.0.0
   */
  logoutAll(options: LogoutOptions): Promise<void>;
}

/**
 * @since 9.0.0
 */
export interface BaseOptions {
  /**
   * The application (client) ID of the app registration.
   *
   * @since 9.0.0
   * @example '00000000-0000-0000-0000-000000000000'
   */
  clientId: string;
  /**
   * The tenant to sign in to: a tenant ID, a domain, `common`, `organizations` or `consumers`.
   *
   * Used to build the authority URL when `authorityUrl` is not set.
   *
   * @since 9.0.0
   * @default 'common'
   */
  tenant?: string;
  /**
   * A domain hint that skips the account picker for federated tenants.
   *
   * @since 9.0.0
   * @example 'contoso.com'
   */
  domainHint?: string;
  /**
   * The type of the authority.
   *
   * - `AAD`: Microsoft Entra ID (work, school and personal Microsoft accounts).
   * - `B2C`: Azure AD B2C.
   * - `CIAM`: Microsoft Entra External ID.
   *
   * @since 9.0.0
   * @default 'AAD'
   */
  authorityType?: AuthorityType;
  /**
   * The full authority URL. Overrides `tenant`.
   *
   * Required for `B2C` (for example `https://contoso.b2clogin.com/contoso.onmicrosoft.com/B2C_1_signin`)
   * and `CIAM` (for example `https://contoso.ciamlogin.com/contoso.onmicrosoft.com`).
   *
   * @since 9.0.0
   */
  authorityUrl?: string;
  /**
   * Hosts of the authorities the app trusts. Needed for `B2C` and `CIAM` authorities.
   *
   * Only available on Web, Electron and iOS. On iOS the plugin trusts the configured `B2C` or `CIAM`
   * authority automatically.
   *
   * @since 9.0.0
   * @example ['contoso.b2clogin.com']
   */
  knownAuthorities?: string[];
  /**
   * The signature hash of the app's signing key, as registered in the Android platform of the app
   * registration. The redirect URI is `msauth://<package name>/<url encoded key hash>`.
   *
   * Only available on Android. Optional: by default the plugin reads the hash of the key that signed the
   * installed app (debug key, upload key or Play app signing key), so it always matches the build.
   *
   * @since 9.0.0
   */
  keyHash?: string;
  /**
   * Set to `true` when the broker redirect URI is registered, so the plugin can sign in through the
   * Microsoft Authenticator or Company Portal app.
   *
   * Only available on Android.
   *
   * @since 9.0.0
   * @default false
   */
  brokerRedirectUriRegistered?: boolean;
  /**
   * The redirect URI. It must be registered in the app registration.
   *
   * - Android: `msauth://<package name>/<url encoded signature hash>`. The plugin checks that it uses the
   *   app's package name and the hash of the key that signed the installed app, and rejects with
   *   `INVALID_OPTIONS` (naming the expected URI) when it does not. Defaults to that URI.
   * - iOS: defaults to `msauth.<bundle id>://auth`. MSAL checks the value.
   * - Web and Electron: a page of the app's origin, registered in the Single-page application platform.
   *   Defaults to the current page URL without query and hash.
   *
   * @since 9.0.0
   */
  redirectUri?: string;
}

/**
 * @since 9.0.0
 */
export interface LoginOptions extends BaseOptions {
  /**
   * The scopes to request.
   *
   * MSAL always adds `openid`, `profile` and `offline_access`. Do not include them here.
   *
   * @since 9.0.0
   * @example ['User.Read']
   */
  scopes?: string[];
  /**
   * What the sign-in screen asks the user for when the interactive sign-in is needed.
   *
   * @since 9.0.0
   * @default 'select_account'
   */
  prompt?: Prompt;
}

/**
 * @since 9.0.0
 */
export type LogoutOptions = BaseOptions;

/**
 * @since 9.0.0
 */
export interface LoginResult {
  /**
   * The access token for the requested scopes.
   *
   * @since 9.0.0
   */
  accessToken: string;
  /**
   * The ID token of the signed-in account.
   *
   * @since 9.0.0
   */
  idToken: string;
  /**
   * The scopes the access token was granted for.
   *
   * @since 9.0.0
   */
  scopes: string[];
  /**
   * When the access token expires, in milliseconds since the Unix epoch.
   *
   * @since 9.0.0
   */
  expiresOn?: number;
  /**
   * The signed-in account.
   *
   * @since 9.0.0
   */
  account?: Account;
}

/**
 * @since 9.0.0
 */
export interface Account {
  /**
   * The username of the account, usually an email address.
   *
   * @since 9.0.0
   */
  username?: string;
  /**
   * The ID of the tenant the account signed in to.
   *
   * @since 9.0.0
   */
  tenantId?: string;
}

/**
 * @since 9.0.0
 */
export type AuthorityType = 'AAD' | 'B2C' | 'CIAM';

/**
 * @since 9.0.0
 */
export type Prompt = 'login' | 'none' | 'consent' | 'create' | 'select_account';

/**
 * The `code` of a rejected call, where the plugin knows the reason.
 *
 * @since 9.0.0
 */
export enum ErrorCode {
  /**
   * The user closed the sign-in or sign-out screen.
   *
   * @since 9.0.0
   */
  UserCanceled = 'USER_CANCELED',
  /**
   * No account is signed in.
   *
   * @since 9.0.0
   */
  NoAccount = 'NO_ACCOUNT',
  /**
   * The options are missing a required value or contain an invalid one.
   *
   * @since 9.0.0
   */
  InvalidOptions = 'INVALID_OPTIONS',
}
