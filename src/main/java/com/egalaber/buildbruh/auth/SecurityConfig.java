package com.egalaber.buildbruh.auth;

import com.egalaber.buildbruh.auth.api.UserApi;
import com.egalaber.buildbruh.auth.service.MembershipService;
import com.egalaber.buildbruh.auth.service.TokenService;
import com.egalaber.buildbruh.auth.service.UserService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Sign in with GitHub (#68), GitLab.com and Bitbucket Cloud, and the Team credential of the public API. {@code /api/v1/**} needs a Team: a token, or a
 * session with {@code X-Build-Bruh-Team} ({@link TeamCredentialFilter}). {@code /api/auth/user} and
 * {@code /api/auth/token} (with what is below it) require sign-in; every other request is permitted. {@code POST
 * /api/auth/logout} ends the session with an empty {@code 204}, signed in or not; it replaces Spring Security's default
 * {@code /logout}. The rest of what Spring Security does here is run the OAuth2 login flow, and only for the providers whose
 * client registration is configured (GitHub, GitLab, Bitbucket).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final String AUTHORIZATION_BASE_URI = "/api/auth/oauth2/authorization";
    static final String SIGNED_IN_USER_PATH = UserApi.PATH_GET_SIGNED_IN_USER;
    static final String TOKEN_PATHS = "/api/auth/token/**";
    static final String API_PATHS = "/api/v1/**";
    static final String CALLBACK_URI = "/api/auth/login/oauth2/code/*";
    static final String LOGOUT_PATH = "/api/auth/logout";

    /** Spring's default callback address, which doesn't fit our paths under /api/auth. */
    private static final String SPRING_DEFAULT_REDIRECT_URI = "{baseUrl}/{action}/oauth2/code/{registrationId}";

    static final String DEFAULT_REDIRECT_URI = "{baseUrl}/api/auth/login/oauth2/code/{registrationId}";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UserService users,
            MembershipService memberships,
            TokenService tokens,
            ObjectProvider<ClientRegistrationRepository> clientRegistrations,
            @Value("${buildbruh.auth.success-url}") String successUrl,
            @Value("${buildbruh.auth.failure-url}") String failureUrl,
            @Value("${buildbruh.auth.github.organisations-uri}") String organisationsUri,
            @Value("${buildbruh.auth.gitlab.groups-uri}") String groupsUri,
            @Value("${buildbruh.auth.bitbucket.workspaces-uri}") String workspacesUri,
            @Value("${server.servlet.session.cookie.name:JSESSIONID}") String sessionCookieName) {
        // The paths that need a session are the signed-in user and the tokens (user contract); they answer 401, never
        // a redirect to sign in, with or without GitHub configured. /api/v1 needs a Team: the filter resolves the
        // credential into the Team's authentication, and answers 401 with an IExceptionInfo itself when there is none,
        // so a request that gets past it unresolved is refused here too. Everything else is permitted.
        RequestMatcher signedIn = new OrRequestMatcher(
                PathPatternRequestMatcher.withDefaults().matcher(SIGNED_IN_USER_PATH),
                PathPatternRequestMatcher.withDefaults().matcher(TOKEN_PATHS));
        RequestMatcher api = PathPatternRequestMatcher.withDefaults().matcher(API_PATHS);
        http.authorizeHttpRequests(requests -> requests.requestMatchers(signedIn)
                .authenticated()
                .requestMatchers(api)
                .access((authentication, context) ->
                        new AuthorizationDecision(authentication.get() instanceof TeamAuthentication))
                .anyRequest()
                .permitAll());
        http.exceptionHandling(handling -> handling.defaultAuthenticationEntryPointFor(
                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), new OrRequestMatcher(signedIn, api)));
        // Built here, not a bean: a Filter bean would also be registered with the servlet container, before Spring
        // Security's chain
        http.addFilterBefore(new TeamCredentialFilter(tokens, users, memberships), AuthorizationFilter.class);
        // CSRF protection is off on purpose: Spring Security's default would reject every POST/PUT/DELETE of the UI
        // and the CLI with 403, and the UI would need to carry a token for little gain. A session grants something
        // (creating and revoking a Team's tokens, and /api/v1 with X-Build-Bruh-Team), so a cross-site request is
        // stopped otherwise: the session cookie is SameSite=Lax (application.properties), so browsers leave it off
        // cross-site POSTs and DELETEs; creating a token accepts only application/json; and a session request to
        // /api/v1 needs the custom X-Build-Bruh-Team header. A cross-site form can't send either, and a cross-site
        // script can send them only after a CORS preflight, which the API doesn't allow. The OAuth2 flow itself is
        // protected by its state parameter.
        http.csrf(AbstractHttpConfigurer::disable);
        // Signing out is POST only: with CSRF off, a GET would let a cross-site <img> sign people out, and the
        // SameSite=Lax cookie stays off cross-site POSTs. It answers 204 with no redirect (the UI decides where to go),
        // also without a session. Setting a logout matcher replaces Spring Security's default /logout.
        http.logout(logout -> logout.logoutRequestMatcher(
                        PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, LOGOUT_PATH))
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                .invalidateHttpSession(true)
                .deleteCookies(sessionCookieName));

        // Every provider with a configured registration signs in; without any there is no OAuth2 login at all
        ClientRegistrationRepository repository = clientRegistrations.getIfAvailable();
        List<ClientRegistration> registrations = new ArrayList<>();
        List<SignInProvider> providers = new ArrayList<>();
        ClientRegistration github = gitHubRegistration(repository);
        if (github != null) {
            registrations.add(github);
            providers.add(new GitHubSignInProvider(organisationsUri));
        }
        ClientRegistration gitlab = gitLabRegistration(repository);
        if (gitlab != null) {
            registrations.add(gitlab);
            providers.add(new GitLabSignInProvider(groupsUri));
        }
        ClientRegistration bitbucket = bitbucketRegistration(repository);
        if (bitbucket != null) {
            registrations.add(bitbucket);
            providers.add(new BitbucketSignInProvider(workspacesUri));
        }
        if (!registrations.isEmpty()) {
            http.oauth2Login(
                    login -> login.clientRegistrationRepository(new InMemoryClientRegistrationRepository(registrations))
                            .authorizationEndpoint(endpoint -> endpoint.baseUri(AUTHORIZATION_BASE_URI))
                            .loginProcessingUrl(CALLBACK_URI)
                            .userInfoEndpoint(endpoint ->
                                    endpoint.userService(new StoringOAuth2UserService(users, memberships, providers)))
                            .successHandler(new SignInSuccessHandler(successUrl))
                            .failureHandler(new SignInFailureHandler(failureUrl)));
        }
        return http.build();
    }

    /**
     * Spring Security's default firewall answers 400 to paths with an encoded %, ; or ., a backslash or a double slash.
     * Branch, project, build set, server names are free text and sit in paths, so such names would become
     * unreadable. The firewall accepts what reached the controllers before Spring Security came in.
     */
    @Bean
    WebSecurityCustomizer relaxedUrlFirewall() {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowUrlEncodedPercent(true);
        firewall.setAllowSemicolon(true);
        firewall.setAllowUrlEncodedPeriod(true);
        firewall.setAllowBackSlash(true);
        firewall.setAllowUrlEncodedDoubleSlash(true);
        return web -> web.httpFirewall(firewall);
    }

    /**
     * Without a user details service Spring Boot makes one with a generated password, which it logs. Nobody logs in
     * with a password here, so there are no users.
     */
    @Bean
    UserDetailsService noUsers() {
        return new InMemoryUserDetailsManager();
    }

    /** The GitHub registration, with the callback address on our paths unless the operator set one; null if none. */
    static ClientRegistration gitHubRegistration(ClientRegistrationRepository repository) {
        return registration(repository, GitHubSignInProvider.REGISTRATION_ID);
    }

    /** The GitLab registration, likewise. */
    static ClientRegistration gitLabRegistration(ClientRegistrationRepository repository) {
        return registration(repository, GitLabSignInProvider.REGISTRATION_ID);
    }

    /** The Bitbucket registration, likewise. */
    static ClientRegistration bitbucketRegistration(ClientRegistrationRepository repository) {
        return registration(repository, BitbucketSignInProvider.REGISTRATION_ID);
    }

    private static ClientRegistration registration(ClientRegistrationRepository repository, String registrationId) {
        ClientRegistration registration = repository == null ? null : repository.findByRegistrationId(registrationId);
        if (registration == null || !SPRING_DEFAULT_REDIRECT_URI.equals(registration.getRedirectUri())) {
            return registration;
        }
        return ClientRegistration.withClientRegistration(registration)
                .redirectUri(DEFAULT_REDIRECT_URI)
                .build();
    }
}
