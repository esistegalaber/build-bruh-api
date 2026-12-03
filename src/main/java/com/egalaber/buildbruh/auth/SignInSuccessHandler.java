package com.egalaber.buildbruh.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

/** Logs who signed in with GitHub and sends the browser to the success address. */
class SignInSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger LOG = LoggerFactory.getLogger("com.egalaber.buildbruh.auth");
    private static final String[] NAMED = {"id", "login", "name"};

    private final RedirectStrategy redirects = new DefaultRedirectStrategy();
    private final String successUrl;

    SignInSuccessHandler(String successUrl) {
        this.successUrl = successUrl;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        if (authentication.getPrincipal() instanceof OAuth2User user) {
            LOG.info(describe(user.getAttributes()));
        }
        redirects.sendRedirect(request, response, successUrl);
    }

    /** The id, login and name, and the names of the other attributes (never their values, such as the email). */
    static String describe(Map<String, Object> attributes) {
        TreeSet<String> others = new TreeSet<>(attributes.keySet());
        for (String named : NAMED) {
            others.remove(named);
        }
        return "GitHub sign-in: id=%s login=%s name=%s attributes=%s"
                .formatted(attributes.get("id"), attributes.get("login"), attributes.get("name"), others);
    }
}
