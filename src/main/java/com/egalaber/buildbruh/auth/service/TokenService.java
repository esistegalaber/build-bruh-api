package com.egalaber.buildbruh.auth.service;

import com.egalaber.buildbruh.auth.domain.Team;
import com.egalaber.buildbruh.auth.domain.Token;
import com.egalaber.buildbruh.auth.domain.User;
import com.egalaber.buildbruh.auth.repository.TokenRepository;
import com.egalaber.buildbruh.auth.repository.TokenSpecs;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** Creates, lists, revokes and finds a Team's tokens. A secret exists only in the {@link CreatedToken} of its creation. */
@Service
@Transactional
public class TokenService {
    private static final String SECRET_PREFIX = "bruh_";
    private static final int SECRET_BYTES = 32;
    private static final int PREFIX_LENGTH = 8;

    private final TokenRepository tokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public TokenService(TokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    /** Creates a token with a new secret: 256 random bits. Only its hash is stored. */
    public CreatedToken create(Team team, User creator, String name) {
        String secret = newSecret();
        Token token = new Token();
        token.setTeam(team);
        token.setCreatedBy(creator);
        token.setName(name);
        token.setPrefix(secret.substring(SECRET_PREFIX.length(), SECRET_PREFIX.length() + PREFIX_LENGTH));
        token.setSecretHash(hash(secret));
        // The column is timestamp(6): truncate to its precision so the value kept equals the value read back
        token.setCreatedAt(now());
        return new CreatedToken(tokenRepository.save(token), secret);
    }

    public Optional<Token> byId(long id) {
        return tokenRepository.findById(id);
    }

    /** The Team's tokens, newest first, revoked ones included. */
    public List<Token> byTeam(Team team) {
        // The id breaks ties between tokens created within the same microsecond
        return tokenRepository.findAll(TokenSpecs.byTeam(team), Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }

    /** Sets the time of revocation; a token that is already revoked keeps its first time. */
    public void revoke(Token token) {
        if (token.getRevokedAt() == null) {
            token.setRevokedAt(now());
            tokenRepository.save(token);
        }
    }

    /** The token of a presented secret, unless it is revoked, unknown, null or blank. */
    public Optional<Token> active(String secret) {
        if (secret == null || secret.isBlank()) {
            return Optional.empty();
        }
        return tokenRepository.findOne(TokenSpecs.bySecretHash(hash(secret)).and(TokenSpecs.notRevoked()));
    }

    /** The Team of the token of a presented secret, with what a caller outside a transaction reads of it loaded. */
    public Optional<Team> activeTeam(String secret) {
        return active(secret).map(token -> Hibernate.unproxy(token.getTeam(), Team.class));
    }

    private String newSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);
        return SECRET_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform has SHA-256
            throw new IllegalStateException(e);
        }
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
