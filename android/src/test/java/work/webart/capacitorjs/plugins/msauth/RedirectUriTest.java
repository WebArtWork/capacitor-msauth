package work.webart.capacitorjs.plugins.msauth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RedirectUriTest {

    private static final String PACKAGE = "com.example.app";
    // Contains the characters Base64 can produce that need URL encoding: '+', '/' and '='.
    private static final String HASH = "ab+cd/ef12345678901234567890=";
    private static final String ENCODED = "msauth://com.example.app/ab%2Bcd%2Fef12345678901234567890%3D";
    private static final String OTHER_HASH = "zzzzzzzzzzzzzzzzzzzzzzzzzzz=";

    @Test
    void buildsFromTheSignatureHash() {
        assertEquals(ENCODED, RedirectUri.resolve(PACKAGE, null, null, HASH));
    }

    @Test
    void keyHashOverridesTheSignatureHash() {
        assertEquals(RedirectUri.build(PACKAGE, OTHER_HASH), RedirectUri.resolve(PACKAGE, null, OTHER_HASH, HASH));
    }

    @Test
    void failsWithoutAnyHash() {
        assertThrows(IllegalArgumentException.class, () -> RedirectUri.resolve(PACKAGE, null, null, null));
    }

    @Test
    void acceptsTheEncodedRedirectUri() {
        assertEquals(ENCODED, RedirectUri.resolve(PACKAGE, ENCODED, null, HASH));
    }

    @Test
    void normalizesAnUnencodedHash() {
        assertEquals(ENCODED, RedirectUri.resolve(PACKAGE, "msauth://com.example.app/ab+cd/ef12345678901234567890=", null, HASH));
    }

    @Test
    void rejectsAnotherKey() {
        String other = RedirectUri.build(PACKAGE, OTHER_HASH);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> RedirectUri.resolve(PACKAGE, other, null, HASH));
        assertTrue(ex.getMessage().contains(ENCODED));
    }

    @Test
    void checksAgainstKeyHashWhenTheSignatureCannotBeRead() {
        assertEquals(ENCODED, RedirectUri.resolve(PACKAGE, ENCODED, HASH, null));
        assertThrows(IllegalArgumentException.class, () -> RedirectUri.resolve(PACKAGE, ENCODED, OTHER_HASH, null));
    }

    @Test
    void rejectsAnotherPackage() {
        assertThrows(IllegalArgumentException.class, () ->
            RedirectUri.resolve(PACKAGE, "msauth://com.attacker.app/ab%2Bcd%2Fef12345678901234567890%3D", null, HASH)
        );
    }

    @Test
    void rejectsAnotherScheme() {
        assertThrows(IllegalArgumentException.class, () ->
            RedirectUri.resolve(PACKAGE, "https://com.example.app/ab%2Bcd%2Fef12345678901234567890%3D", null, HASH)
        );
        assertThrows(IllegalArgumentException.class, () -> RedirectUri.resolve(PACKAGE, "msauth://com.example.app", null, HASH));
        assertThrows(IllegalArgumentException.class, () -> RedirectUri.resolve(PACKAGE, "not a uri", null, HASH));
    }

    @Test
    void acceptsPackageNamesWithUnderscores() {
        assertEquals(
            RedirectUri.build("com.example.my_app", HASH),
            RedirectUri.resolve("com.example.my_app", RedirectUri.build("com.example.my_app", HASH), null, HASH)
        );
    }
}
