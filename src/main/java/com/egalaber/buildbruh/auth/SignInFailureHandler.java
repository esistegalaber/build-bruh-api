package com.egalaber.buildbruh.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

/** Logs why a GitHub sign-in failed or was cancelled and sends the browser to the failure address. */
class SignInFailureHandler implements AuthenticationFailureHandler {

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");

    private final RedirectStrategy redirects = new DefaultRedirectStrategy();
    private final String failureUrl;

    SignInFailureHandler(String failureUrl) {
        this.failureUrl = failureUrl;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        LOG.warn("GitHub sign-in failed: {}", describe(exception));
        redirects.sendRedirect(request, response, failureUrl);
    }

    /** The OAuth2 error code and description; for anything else only the kind of failure, never its message. */
    static String describe(AuthenticationException exception) {
        if (exception instanceof OAuth2AuthenticationException oauth2) {
            OAuth2Error error = oauth2.getError();
            return error.getDescription() == null
                    ? error.getErrorCode()
                    : error.getErrorCode() + ": " + error.getDescription();
        }
        return exception.getClass().getSimpleName();
    }
}
