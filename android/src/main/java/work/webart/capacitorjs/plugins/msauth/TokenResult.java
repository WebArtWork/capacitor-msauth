package work.webart.capacitorjs.plugins.msauth;

import androidx.annotation.Nullable;
import com.getcapacitor.JSObject;
import com.microsoft.identity.client.IAccount;
import com.microsoft.identity.client.IAuthenticationResult;
import java.util.Arrays;
import java.util.Date;
import org.json.JSONArray;

public class TokenResult {

    private final String accessToken;
    private final String idToken;
    private final String[] scopes;

    @Nullable
    private final Long expiresOn;

    @Nullable
    private final String username;

    @Nullable
    private final String tenantId;

    public TokenResult(IAuthenticationResult result) {
        IAccount account = result.getAccount();
        Date expiresOn = result.getExpiresOn();

        this.accessToken = result.getAccessToken();
        this.idToken = account != null ? account.getIdToken() : null;
        this.scopes = result.getScope();
        this.expiresOn = expiresOn != null ? expiresOn.getTime() : null;
        this.username = account != null ? account.getUsername() : null;
        this.tenantId = account != null ? account.getTenantId() : null;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getIdToken() {
        return idToken;
    }

    public String[] getScopes() {
        return scopes;
    }

    public JSObject toJSObject() {
        JSObject result = new JSObject();
        result.put("accessToken", accessToken);
        result.put("idToken", idToken);
        result.put("scopes", new JSONArray(scopes != null ? Arrays.asList(scopes) : java.util.Collections.emptyList()));
        if (expiresOn != null) {
            result.put("expiresOn", expiresOn);
        }

        JSObject account = new JSObject();
        if (username != null) {
            account.put("username", username);
        }
        if (tenantId != null) {
            account.put("tenantId", tenantId);
        }
        result.put("account", account);
        return result;
    }
}
