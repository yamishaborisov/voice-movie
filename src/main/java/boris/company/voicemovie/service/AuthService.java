package boris.company.voicemovie.service;

import boris.company.voicemovie.model.dto.TokenPair;
import boris.company.voicemovie.model.dto.request.CredentialsRequest;
import boris.company.voicemovie.repository.UserRepository;
import boris.company.voicemovie.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public boolean signUp(CredentialsRequest request) {
        String passwordHash = passwordEncoder.encode(request.password());
        return userRepository.insertIfUsernameAvailable(request.username(), passwordHash) == 1;
    }

    public String refresh(String refreshToken) {
        Jwt jwt = jwtService.validateRefreshToken(refreshToken);

        Long userId = Long.valueOf(jwt.getSubject());

        if (!userRepository.existsById(userId)) {
            throw new BadJwtException("User not found");
        }

        return jwtService.generateAccessToken(userId);
    }

    public TokenPair signIn(CredentialsRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(),
                        request.password()
                )
        );

        UserDetailsImpl userDetails =
                (UserDetailsImpl) authentication.getPrincipal();

        Long userId = userDetails.getUserId();

        String accessToken = jwtService.generateAccessToken(userId);

        String refreshToken = jwtService.generateRefreshToken(userId);

        return new TokenPair(accessToken, refreshToken);

    }
}
