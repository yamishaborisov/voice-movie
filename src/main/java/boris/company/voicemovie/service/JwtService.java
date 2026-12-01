package boris.company.voicemovie.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;

    @Value("${jwt.access-token-expiration-minutes}")
    private long accessTokenExpirationMinutes;

    @Value("${jwt.refresh-token-expiration-days}")
    private long refreshTokenExpirationDays;

    public Jwt validateAccessToken(String token) {
        return validateToken(token, "access");
    }

    public Jwt validateRefreshToken(String token) {
        return validateToken(token, "refresh");
    }

    private Jwt validateToken(String token, String type) {
        Jwt jwt = jwtDecoder.decode(token);

        if (!type.equals(jwt.getClaimAsString("type"))) {
            throw new BadJwtException("Invalid token type");
        }

        return jwt;
    }

    public String generateAccessToken(Long userId) {
        return generateToken(
                userId,
                Duration.ofMinutes(accessTokenExpirationMinutes),
                "access"
        );
    }

    public String generateRefreshToken(Long userId) {
        return generateToken(
                userId,
                Duration.ofDays(refreshTokenExpirationDays),
                "refresh"
        );
    }

    private String generateToken(
            Long userId,
            Duration expiration,
            String type
    ) {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(expiration))
                .issuer("voicemovie")
                .claim("type", type)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}
