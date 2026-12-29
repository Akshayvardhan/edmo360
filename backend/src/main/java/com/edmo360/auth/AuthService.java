package com.edmo360.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final SecurityProperties properties;
    private final String unknownUserHash;

    public AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder tokens, SecurityProperties properties) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.properties = properties;
        this.unknownUserHash = passwords.encode("no such user");
    }

    public LoginResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().strip()).orElse(null);
        // Hash even for unknown emails, so response time does not reveal which accounts exist.
        boolean matches = passwords.matches(request.password(), user == null ? unknownUserHash : user.getPasswordHash());
        if (user == null || !matches || !user.isActive()) {
            throw new BadCredentialsException("Bad credentials");
        }
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.tokenLifetime());
        // The token carries identity only. The role is read from the database on every request.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("edmo360").subject(user.getId().toString()).issuedAt(now).expiresAt(expiresAt).build();
        String token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, expiresAt, UserView.of(user));
    }
}
