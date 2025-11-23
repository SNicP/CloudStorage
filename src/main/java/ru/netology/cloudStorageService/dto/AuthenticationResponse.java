package ru.netology.cloudStorageService.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticationResponse {
    @JsonProperty("auth-token")
    private String accessToken;

    private String refreshToken;
}
