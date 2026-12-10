package work.webart.capacitorjs.plugins.msauth;

import androidx.annotation.Nullable;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;

/** Builds and checks the Android redirect URI {@code msauth://<package name>/<url encoded signature hash>}. */
final class RedirectUri {

    static final String SCHEME = "msauth";

    private RedirectUri() {}

    /**
     * Returns the redirect URI to give MSAL.
     *
     * @param packageName the package name of the app
     * @param redirectUri the redirect URI from the options, or {@code null} to build it
     * @param keyHash the signature hash from the options, or {@code null}
     * @param signatureHash the signature hash of the installed app, or {@code null} when it cannot be read
     * @throws IllegalArgumentException when the options do not give a redirect URI this app can receive
     */
    static String resolve(String packageName, @Nullable String redirectUri, @Nullable String keyHash, @Nullable String signatureHash) {
        if (redirectUri == null || redirectUri.isEmpty()) {
            String hash = keyHash != null && !keyHash.isEmpty() ? keyHash : signatureHash;
            if (hash == null) {
                throw new IllegalArgumentException("Unable to read the app's signature hash. Set keyHash or redirectUri.");
            }
            return build(packageName, hash);
        }

        URI uri;
        try {
            uri = new URI(redirectUri);
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("Invalid redirectUri specified: " + ex.getMessage());
        }

        String path = uri.getPath();
        if (!SCHEME.equals(uri.getScheme()) || !packageName.equals(uri.getAuthority()) || path == null || path.length() < 2) {
            String example = signatureHash != null ? build(packageName, signatureHash) : SCHEME + "://" + packageName + "/<signature hash>";
            throw new IllegalArgumentException("Invalid redirectUri specified. On Android it must be " + example + ".");
        }

        String hash = path.substring(1);
        String expectedHash = signatureHash != null ? signatureHash : keyHash;
        if (expectedHash != null && !expectedHash.equals(hash)) {
            throw new IllegalArgumentException(
                "redirectUri does not match the key that signed the app. Use " +
                    build(packageName, expectedHash) +
                    " and register it in the app registration."
            );
        }

        // Use the encoding the app registration shows, whether or not the hash was encoded in the options.
        return build(packageName, hash);
    }

    static String build(String packageName, String hash) {
        try {
            return SCHEME + "://" + packageName + "/" + URLEncoder.encode(hash, "UTF-8");
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
