package edu.campus.library.security;

import jakarta.annotation.security.DeclareRoles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.security.enterprise.authentication.mechanism.http.BasicAuthenticationMechanismDefinition;

/**
 * Jakarta Security, part 1 of 2: the authentication mechanism ("how does the caller prove who
 * they are?"): HTTP Basic. Part 2, the identity store ("is that user/password valid and which
 * groups does the user have?"), is {@link InMemoryUserStore}. Which URL needs which role is in
 * WEB-INF/web.xml.
 */
@BasicAuthenticationMechanismDefinition(realmName = "library")
@DeclareRoles({"STAFF", "MEMBER"})
@ApplicationScoped
public class SecurityConfig {
}
