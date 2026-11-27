package cp.campus.todolist.dto;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
