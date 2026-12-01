package boris.company.voicemovie.controller;

import boris.company.voicemovie.model.dto.TokenPair;
import boris.company.voicemovie.model.dto.request.CredentialsRequest;
import boris.company.voicemovie.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Value("${jwt.access-token-expiration-minutes}")
    private long accessTokenExpirationMinutes;

    @Value("${jwt.refresh-token-expiration-days}")
    private long refreshTokenExpirationDays;

    @PostMapping("/signUp")
    public ResponseEntity<Void> register(@RequestBody CredentialsRequest request) {
        boolean created = authService.signUp(request);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.CONFLICT).build();
    }

    @PostMapping("/signIn")
    @ResponseStatus(HttpStatus.OK)
    public void login(
            @RequestBody CredentialsRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.signIn(request);

        addCookie(
                response,
                "access_token",
                tokens.accessToken(),
                "/",
                Duration.ofMinutes(accessTokenExpirationMinutes)
        );

        addCookie(
                response,
                "refresh_token",
                tokens.refreshToken(),
                "/api/v1/auth",
                Duration.ofDays(refreshTokenExpirationDays)
        );
    }

    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.OK)
    public void refresh(
            @CookieValue(
                    name = "refresh_token",
                    required = false
            ) String refreshToken,
            HttpServletResponse response
    ) {
        if (refreshToken == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED
            );
        }

        String accessToken;

        try {
            accessToken = authService.refresh(refreshToken);
        } catch (JwtException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid refresh token"
            );
        }

        addCookie(
                response,
                "access_token",
                accessToken,
                "/",
                Duration.ofMinutes(accessTokenExpirationMinutes)
        );
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse response) {
        addCookie(
                response,
                "access_token",
                "",
                "/",
                Duration.ZERO
        );

        addCookie(
                response,
                "refresh_token",
                "",
                "/api/v1/auth",
                Duration.ZERO
        );
    }

    @GetMapping("/me")
    public Long me(@AuthenticationPrincipal Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    private void addCookie(
            HttpServletResponse response,
            String name,
            String value,
            String path,
            Duration maxAge
    ) {
        ResponseCookie cookie = ResponseCookie
                .from(name, value)
                .httpOnly(true)
                .secure(false)
                .sameSite("Strict")
                .path(path)
                .maxAge(maxAge)
                .build();

        response.addHeader(
                HttpHeaders.SET_COOKIE,
                cookie.toString()
        );
    }
}
