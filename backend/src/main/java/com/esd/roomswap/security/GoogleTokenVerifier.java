package com.esd.roomswap.security;

/**
 * Checks a Google ID token and gives back the email it belongs to.
 * It's an interface so the tests can swap in a fake instead of calling Google.
 */
public interface GoogleTokenVerifier {

    /** @return the verified, lower-cased email address, or throws if the token isn't genuine. */
    String verifyAndGetEmail(String idToken);
}
