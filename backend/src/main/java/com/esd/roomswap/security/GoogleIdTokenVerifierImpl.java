package com.esd.roomswap.security;

import com.esd.roomswap.exception.ApiException;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * The real check, using Google's own library. It downloads Google's public keys (and caches them),
 * then makes sure the token was signed by Google, hasn't expired, and was issued for OUR client id,
 * so a token meant for some other website can't be used to log in here.
 */
@Component
public class GoogleIdTokenVerifierImpl implements GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;
    private final boolean configured;

    public GoogleIdTokenVerifierImpl(@Value("${app.google.client-id}") String clientId) {
        this.configured = clientId != null && !clientId.isBlank();
        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(List.of(clientId == null ? "" : clientId))
                .build();
    }

    @Override
    public String verifyAndGetEmail(String idToken) {
        if (!configured)
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google login isn't set up yet: GOOGLE_CLIENT_ID is missing");

        GoogleIdToken token;
        try {
            token = verifier.verify(idToken);
        } catch (Exception e) {
            // malformed token, or we couldn't reach Google to fetch its keys
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Couldn't verify your Google sign-in, please try again");
        }
        if (token == null)
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in was not valid for this app");

        GoogleIdToken.Payload payload = token.getPayload();
        if (!Boolean.TRUE.equals(payload.getEmailVerified()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Your Google email address isn't verified");
        return payload.getEmail().toLowerCase(Locale.ROOT);
    }
}
