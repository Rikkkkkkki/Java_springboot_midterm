package com.tatia.ecommerce.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

/**
 * Audit trail of login attempts. Only the username and client IP are logged, never the password
 * or the Authorization header.
 */
@Slf4j
@Component
public class AuthenticationEventLogger {

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        Authentication authentication = event.getAuthentication();
        // HTTP Basic authenticates every request, so successes are DEBUG to keep the log readable.
        log.debug("Authentication succeeded: user={}, authorities={}, ip={}", authentication.getName(),
                authentication.getAuthorities(), remoteAddress(authentication));
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        Authentication authentication = event.getAuthentication();
        log.warn("Authentication failed: user={}, reason={}, ip={}", authentication.getName(),
                event.getException().getClass().getSimpleName(), remoteAddress(authentication));
    }

    private static String remoteAddress(Authentication authentication) {
        return authentication.getDetails() instanceof WebAuthenticationDetails details
                ? details.getRemoteAddress()
                : "unknown";
    }
}
