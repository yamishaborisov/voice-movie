package boris.company.voicemovie.model.dto;

public record TokenPair(
        String accessToken,
        String refreshToken
) {
}
