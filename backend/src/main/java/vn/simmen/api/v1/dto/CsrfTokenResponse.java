package vn.simmen.api.v1.dto;

public record CsrfTokenResponse(
        String token,
        String headerName,
        String parameterName) {
}
