package com.esd.roomswap.dto;

import jakarta.validation.constraints.NotBlank;

/** What the login page sends after "Sign in with Google": the ID token Google handed the browser. */
public record GoogleLoginRequest(@NotBlank String credential) {
}
