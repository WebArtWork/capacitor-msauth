package work.webart.capacitorjs.plugins.msauth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface TokenResultCallback {
    void onSuccess(@NonNull TokenResult tokenResult);

    void onError(@NonNull String message, @Nullable String code);
}
