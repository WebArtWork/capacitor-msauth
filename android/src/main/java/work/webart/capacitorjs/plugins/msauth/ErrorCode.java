package work.webart.capacitorjs.plugins.msauth;

/** The `code` of a rejected call. Keep in sync with `ErrorCode` in `src/definitions.ts`. */
public final class ErrorCode {

    public static final String USER_CANCELED = "USER_CANCELED";
    public static final String NO_ACCOUNT = "NO_ACCOUNT";
    public static final String INVALID_OPTIONS = "INVALID_OPTIONS";

    private ErrorCode() {}
}
