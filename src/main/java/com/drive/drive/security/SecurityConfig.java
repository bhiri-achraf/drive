package com.drive.drive.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // we send the token in a header, not a cookie, so CSRF protection isn't needed
                .csrf(csrf -> csrf.disable())
                // nothing kept in memory: every request brings its own token
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // everyone
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        // share links: the link's own token is the key
                        .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                        // health check for Docker / a load balancer: only UP or DOWN, no details
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        // admin pages, for later
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // everything else: any logged-in user. A forgotten URL is closed, not open.
                        // The VIEWER (public demo account) only reads: no upload, rename, share or delete
                        // all visitors share the demo account: its sessions are the IPs of other people
                        .requestMatchers("/api/me/sessions/**").access(loggedInButNotViewer())
                        .requestMatchers(HttpMethod.GET, "/**").authenticated()
                        .anyRequest().access(loggedInButNotViewer()))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }

    private static AuthorizationManager<RequestAuthorizationContext> loggedInButNotViewer() {
        return (authentication, context) -> {
            var auth = authentication.get();
            boolean loggedIn = auth != null && auth.isAuthenticated()
                    && !(auth instanceof AnonymousAuthenticationToken);
            boolean viewer = loggedIn && auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_VIEWER".equals(a.getAuthority()));
            return new AuthorizationDecision(loggedIn && !viewer);
        };
    }

    // "role": "ADMIN" in the token becomes ROLE_ADMIN, the name that hasRole("ADMIN") looks for
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
