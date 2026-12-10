import type { AuthenticationResult, Configuration, IPublicClientApplication } from '@azure/msal-browser';
import { BrowserAuthError, BrowserAuthErrorCodes, createStandardPublicClientApplication } from '@azure/msal-browser';
import { WebPlugin } from '@capacitor/core';

import type { BaseOptions, LoginOptions, LoginResult, LogoutOptions, MsAuthPlugin } from './definitions';
import { ErrorCode } from './definitions';

export class MsAuthWeb extends WebPlugin implements MsAuthPlugin {
  async login(options: LoginOptions): Promise<LoginResult> {
    const context = await this.createContext(options);
    const scopes = options.scopes ?? [];
    const account = context.getAllAccounts()[0];

    if (account) {
      try {
        return this.toLoginResult(await context.acquireTokenSilent({ scopes, account }));
      } catch {
        // Fall back to the interactive sign-in, like the native platforms do.
      }
    }

    try {
      const result = await context.acquireTokenPopup({
        scopes,
        prompt: options.prompt ?? 'select_account',
        domainHint: options.domainHint,
        loginHint: account?.username,
      });
      return this.toLoginResult(result);
    } catch (error) {
      throw this.toPluginError(error);
    }
  }

  async logout(options: LogoutOptions): Promise<void> {
    const context = await this.createContext(options);
    const account = context.getAllAccounts()[0];

    if (!account) {
      throw this.createError('Nothing to sign out from.', ErrorCode.NoAccount);
    }

    try {
      await context.logoutPopup({ account });
    } catch (error) {
      throw this.toPluginError(error);
    }
  }

  async logoutAll(options: LogoutOptions): Promise<void> {
    const context = await this.createContext(options);

    if (context.getAllAccounts().length === 0) {
      return;
    }

    try {
      await context.logoutPopup();
    } catch (error) {
      throw this.toPluginError(error);
    }
  }

  private async createContext(options: BaseOptions): Promise<IPublicClientApplication> {
    if (!options.clientId) {
      throw this.createError('Invalid client ID specified.', ErrorCode.InvalidOptions);
    }

    const config: Configuration = {
      auth: {
        clientId: options.clientId,
        authority: options.authorityUrl ?? `https://login.microsoftonline.com/${options.tenant ?? 'common'}`,
        knownAuthorities: options.knownAuthorities,
        redirectUri: options.redirectUri ?? this.getCurrentUrl(),
      },
      cache: {
        cacheLocation: 'localStorage',
      },
    };

    return createStandardPublicClientApplication(config);
  }

  private getCurrentUrl(): string {
    return window.location.href.split(/[?#]/)[0];
  }

  private toLoginResult(result: AuthenticationResult): LoginResult {
    return {
      accessToken: result.accessToken,
      idToken: result.idToken,
      scopes: result.scopes,
      expiresOn: result.expiresOn?.getTime(),
      account: {
        username: result.account?.username,
        tenantId: result.tenantId || result.account?.tenantId,
      },
    };
  }

  private toPluginError(error: unknown): Error {
    if (error instanceof BrowserAuthError && error.errorCode === BrowserAuthErrorCodes.userCancelled) {
      return this.createError('The user canceled the sign-in.', ErrorCode.UserCanceled);
    }
    return error instanceof Error ? error : new Error(String(error));
  }

  private createError(message: string, code: ErrorCode): Error {
    return Object.assign(new Error(message), { code });
  }
}
