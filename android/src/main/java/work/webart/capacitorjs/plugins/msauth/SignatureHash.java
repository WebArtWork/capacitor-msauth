package work.webart.capacitorjs.plugins.msauth;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import androidx.annotation.Nullable;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * The signature hash of the app's signing certificate, as Microsoft Entra expects it in the Android redirect
 * URI {@code msauth://<package name>/<signature hash>}. Computed the way MSAL does: SHA-1 of the first signing
 * certificate, Base64 without line breaks.
 */
final class SignatureHash {

    private SignatureHash() {}

    @Nullable
    static String of(Context context) throws PackageManager.NameNotFoundException, NoSuchAlgorithmException {
        Signature[] signatures = getSignatures(context.getPackageManager(), context.getPackageName());
        if (signatures == null || signatures.length == 0) {
            return null;
        }

        MessageDigest digest = MessageDigest.getInstance("SHA");
        digest.update(signatures[0].toByteArray());
        return Base64.getEncoder().encodeToString(digest.digest());
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private static Signature[] getSignatures(
        PackageManager packageManager,
        String packageName
    ) throws PackageManager.NameNotFoundException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageInfo info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES);
            SigningInfo signingInfo = info.signingInfo;
            if (signingInfo == null) {
                return null;
            }
            return signingInfo.hasMultipleSigners() ? signingInfo.getApkContentsSigners() : signingInfo.getSigningCertificateHistory();
        }

        PackageInfo info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES);
        return info.signatures;
    }
}
