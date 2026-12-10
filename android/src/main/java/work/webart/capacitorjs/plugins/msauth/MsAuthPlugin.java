package work.webart.capacitorjs.plugins.msauth;

import android.Manifest;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getcapacitor.JSArray;
import com.getcapacitor.Logger;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.microsoft.identity.client.AcquireTokenParameters;
import com.microsoft.identity.client.AcquireTokenSilentParameters;
import com.microsoft.identity.client.AuthenticationCallback;
import com.microsoft.identity.client.IAccount;
import com.microsoft.identity.client.IAuthenticationResult;
import com.microsoft.identity.client.ICurrentAccountResult;
import com.microsoft.identity.client.ISingleAccountPublicClientApplication;
import com.microsoft.identity.client.Prompt;
import com.microsoft.identity.client.exception.MsalException;
import com.microsoft.identity.client.exception.MsalUiRequiredException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

@CapacitorPlugin(
    name = "MsAuthPlugin",
    permissions = { @Permission(alias = "network", strings = { Manifest.permission.ACCESS_NETWORK_STATE, Manifest.permission.INTERNET }) }
)
public class MsAuthPlugin extends Plugin {

    private static final String TAG = "MsAuthPlugin";

    private final PublicClientApplicationFactory publicClientApplicationFactory;

    public MsAuthPlugin() {
        this(new DefaultPublicClientApplicationFactory());
    }

    public MsAuthPlugin(PublicClientApplicationFactory publicClientApplicationFactory) {
        this.publicClientApplicationFactory = publicClientApplicationFactory;
    }

    @PluginMethod
    public void login(final PluginCall call) {
        try {
            ISingleAccountPublicClientApplication context = this.createContextFromPluginCall(call);
            if (context == null) {
                return;
            }

            this.acquireToken(
                context,
                getScopes(call),
                getPrompt(call.getString("prompt")),
                call.getString("domainHint"),
                new TokenResultCallback() {
                    @Override
                    public void onSuccess(@NonNull TokenResult tokenResult) {
                        call.resolve(tokenResult.toJSObject());
                    }

                    @Override
                    public void onError(@NonNull String message, @Nullable String code) {
                        call.reject(message, code);
                    }
                }
            );
        } catch (MsalException ex) {
            Logger.error(TAG, "Unable to sign in", ex);
            call.reject(getMessage(ex, "Unable to sign in."), null, ex);
        } catch (Exception ex) {
            Logger.error(TAG, "Unable to sign in", ex);
            call.reject("Unable to sign in.", null, ex);
        }
    }

    @PluginMethod
    public void logout(final PluginCall call) {
        signOut(call, false);
    }

    @PluginMethod
    public void logoutAll(final PluginCall call) {
        // The plugin uses single-account mode, so there is at most one account to sign out.
        signOut(call, true);
    }

    protected String getAuthorityUrl(ISingleAccountPublicClientApplication context) {
        return context.getConfiguration().getDefaultAuthority().getAuthorityURL().toString();
    }

    private void signOut(final PluginCall call, boolean resolveWithoutAccount) {
        try {
            ISingleAccountPublicClientApplication context = this.createContextFromPluginCall(call);
            if (context == null) {
                return;
            }

            if (context.getCurrentAccount().getCurrentAccount() == null) {
                if (resolveWithoutAccount) {
                    call.resolve();
                } else {
                    call.reject("Nothing to sign out from.", ErrorCode.NO_ACCOUNT);
                }
                return;
            }

            context.signOut(
                new ISingleAccountPublicClientApplication.SignOutCallback() {
                    @Override
                    public void onSignOut() {
                        call.resolve();
                    }

                    @Override
                    public void onError(@NonNull MsalException ex) {
                        Logger.error(TAG, "Unable to sign out", ex);
                        call.reject(getMessage(ex, "Unable to sign out."), null, ex);
                    }
                }
            );
        } catch (MsalException ex) {
            Logger.error(TAG, "Unable to sign out", ex);
            call.reject(getMessage(ex, "Unable to sign out."), null, ex);
        } catch (Exception ex) {
            Logger.error(TAG, "Unable to sign out", ex);
            call.reject("Unable to sign out.", null, ex);
        }
    }

    private void acquireToken(
        ISingleAccountPublicClientApplication context,
        List<String> scopes,
        Prompt prompt,
        @Nullable String domainHint,
        final TokenResultCallback callback
    ) throws MsalException, InterruptedException {
        String authority = getAuthorityUrl(context);

        ICurrentAccountResult result = context.getCurrentAccount();
        IAccount currentAccount = result.getCurrentAccount();
        if (currentAccount != null) {
            try {
                Logger.info(TAG, "Starting silent sign-in");
                AcquireTokenSilentParameters parameters = new AcquireTokenSilentParameters.Builder()
                    .withScopes(scopes)
                    .fromAuthority(authority)
                    .forAccount(currentAccount)
                    .build();
                callback.onSuccess(new TokenResult(context.acquireTokenSilent(parameters)));
                return;
            } catch (MsalUiRequiredException ex) {
                Logger.info(TAG, "Silent sign-in needs user interaction: " + ex.getErrorCode());
            }
        }

        Logger.info(TAG, "Starting interactive sign-in");
        AcquireTokenParameters.Builder params = new AcquireTokenParameters.Builder()
            .startAuthorizationFromActivity(this.getActivity())
            .withScopes(scopes)
            .withPrompt(prompt)
            .withCallback(
                new AuthenticationCallback() {
                    @Override
                    public void onCancel() {
                        callback.onError("The user canceled the sign-in.", ErrorCode.USER_CANCELED);
                    }

                    @Override
                    public void onSuccess(IAuthenticationResult authenticationResult) {
                        callback.onSuccess(new TokenResult(authenticationResult));
                    }

                    @Override
                    public void onError(MsalException ex) {
                        Logger.error(TAG, "Unable to acquire a token interactively", ex);
                        callback.onError(getMessage(ex, "Unable to sign in."), null);
                    }
                }
            );

        if (currentAccount != null) {
            // MSAL rejects an interactive sign-in for another account while one is signed in.
            params.withLoginHint(currentAccount.getUsername());
        }

        context.acquireToken(params.build());
    }

    private List<String> getScopes(PluginCall call) throws JSONException {
        JSArray scopes = call.getArray("scopes");
        return scopes != null ? scopes.toList() : new ArrayList<>();
    }

    private Prompt getPrompt(@Nullable String prompt) {
        if (prompt == null) {
            return Prompt.SELECT_ACCOUNT;
        }
        switch (prompt.toLowerCase()) {
            case "login":
                return Prompt.LOGIN;
            case "consent":
                return Prompt.CONSENT;
            case "none":
                return Prompt.WHEN_REQUIRED;
            case "create":
                return Prompt.CREATE;
            case "select_account":
                return Prompt.SELECT_ACCOUNT;
            default:
                Logger.warn(TAG, "Unknown prompt option: " + prompt);
                return Prompt.SELECT_ACCOUNT;
        }
    }

    @Nullable
    private ISingleAccountPublicClientApplication createContextFromPluginCall(PluginCall call)
        throws MsalException, InterruptedException, IOException, JSONException
    {
        String clientId = call.getString("clientId");
        String domainHint = call.getString("domainHint");
        String tenant = call.getString("tenant");
        String keyHash = call.getString("keyHash");
        String authorityTypeString = call.getString("authorityType", AuthorityType.AAD.name());
        String authorityUrl = call.getString("authorityUrl");
        Boolean brokerRedirectUriRegistered = call.getBoolean("brokerRedirectUriRegistered", false);

        if (clientId == null || clientId.isEmpty()) {
            call.reject("Invalid client ID specified.", ErrorCode.INVALID_OPTIONS);
            return null;
        }

        String redirectUri;
        try {
            boolean needsSignatureHash = keyHash == null || keyHash.isEmpty() || call.getString("redirectUri") != null;
            redirectUri = RedirectUri.resolve(
                getActivity().getApplicationContext().getPackageName(),
                call.getString("redirectUri"),
                keyHash,
                needsSignatureHash ? getSignatureHash() : null
            );
        } catch (IllegalArgumentException ex) {
            call.reject(ex.getMessage(), ErrorCode.INVALID_OPTIONS);
            return null;
        }
        Logger.info(TAG, "Redirect URI: " + redirectUri);

        AuthorityType authorityType;
        try {
            authorityType = AuthorityType.valueOf(authorityTypeString);
        } catch (IllegalArgumentException | NullPointerException ex) {
            call.reject("Invalid authorityType specified. Only AAD, B2C and CIAM are supported.", ErrorCode.INVALID_OPTIONS);
            return null;
        }

        return this.createContext(clientId, domainHint, tenant, authorityType, authorityUrl, redirectUri, brokerRedirectUriRegistered);
    }

    private ISingleAccountPublicClientApplication createContext(
        String clientId,
        @Nullable String domainHint,
        @Nullable String tenant,
        AuthorityType authorityType,
        @Nullable String customAuthorityUrl,
        String redirectUri,
        Boolean brokerRedirectUriRegistered
    ) throws MsalException, InterruptedException, IOException, JSONException {
        String tenantId = tenant != null ? tenant : "common";
        String authorityUrl = customAuthorityUrl != null ? customAuthorityUrl : "https://login.microsoftonline.com/" + tenantId;

        JSONObject configFile = new JSONObject();
        JSONObject authorityConfig = new JSONObject();

        switch (authorityType) {
            case AAD:
                authorityConfig.put("type", AuthorityType.AAD.name());
                authorityConfig.put("authority_url", authorityUrl);
                authorityConfig.put("audience", new JSONObject().put("type", "AzureADMultipleOrgs").put("tenant_id", tenantId));
                configFile.put("broker_redirect_uri_registered", brokerRedirectUriRegistered);
                break;
            case B2C:
                authorityConfig.put("type", AuthorityType.B2C.name());
                authorityConfig.put("authority_url", authorityUrl);
                authorityConfig.put("default", "true");
                break;
            case CIAM:
                authorityConfig.put("type", AuthorityType.CIAM.name()).put("authority_url", authorityUrl);
                break;
        }

        configFile.put("client_id", clientId);
        configFile.put("domain_hint", domainHint);
        configFile.put("authorization_user_agent", "DEFAULT");
        configFile.put("redirect_uri", redirectUri);
        configFile.put("account_mode", "SINGLE");
        configFile.put("authorities", new JSONArray().put(authorityConfig));

        File config = writeJSONObjectConfig(configFile);
        try {
            return publicClientApplicationFactory.createSingleAccountPublicClientApplication(getContext().getApplicationContext(), config);
        } finally {
            if (!config.delete()) {
                Logger.warn(TAG, "Unable to delete the MSAL config file.");
            }
        }
    }

    private File writeJSONObjectConfig(JSONObject data) throws IOException {
        File config = new File(getActivity().getFilesDir(), "msauth_config_" + UUID.randomUUID() + ".json");

        try (FileWriter writer = new FileWriter(config, false)) {
            writer.write(data.toString());
            writer.flush();
        }

        return config;
    }

    /** Reads the signature hash of the installed app, so the redirect URI matches the key that signed it. */
    @Nullable
    protected String getSignatureHash() {
        try {
            return SignatureHash.of(getContext());
        } catch (Exception ex) {
            Logger.error(TAG, "Unable to read the app's signature hash", ex);
            return null;
        }
    }

    private String getMessage(MsalException ex, String fallback) {
        String message = ex.getMessage();
        return message != null && !message.isEmpty() ? message : fallback;
    }
}
