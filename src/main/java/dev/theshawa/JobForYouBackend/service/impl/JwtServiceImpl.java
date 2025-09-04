package dev.theshawa.JobForYouBackend.service.impl;

import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;
import dev.theshawa.JobForYouBackend.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtServiceImpl implements JwtService {
    @Value("${security.jwt.access-token-expiration}")
    private int jwtAccessTokenExpiringDuration; // in hours

    @Value("${security.jwt.refresh-token-expiration}")
    private int jwtRefreshTokenExpiringDuration; // in days

    @Value("${security.jwt.secret-key}")
    private String jwtSecretKey;

    @Override
    public String generateAccessToken(String email, UserRoleEnum role) {
        return buildToken(email, role, (long) jwtAccessTokenExpiringDuration * 60 * 60 * 1000);
    }

    @Override
    public String generateRefreshToken(String email, UserRoleEnum role) {
        return buildToken(email, role, (long) jwtRefreshTokenExpiringDuration * 24 * 60 * 60 * 1000);
    }

    @Override
    public Boolean isTokenValid(String token, String email) {
        final String tokenEmail = extractEmailFromToken(token);
        final Date expiration = extractClaimFromToken(token, Claims::getExpiration);
        return (tokenEmail.equals(email) && !expiration.before(new Date()));
    }

    @Override
    public UserRoleEnum extractRoleFromToken(String token) {
        final String tokenRole = extractClaimFromToken(token, claims -> claims.get("role", String.class));
        return UserRoleEnum.valueOf(tokenRole);
    }

    @Override
    public String extractEmailFromToken(String token) {
        return extractClaimFromToken(token, Claims::getSubject);
    }

    private String buildToken(String email, UserRoleEnum role, long expiration) {
        return Jwts
                .builder()
                .claims()
                .add("role", role.name())
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .and()
                .signWith(getSignKey())
                .compact();
    }

    private Key getSignKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private <T> T extractClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = Jwts.
                parser()
                .verifyWith((SecretKey) getSignKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }
}
