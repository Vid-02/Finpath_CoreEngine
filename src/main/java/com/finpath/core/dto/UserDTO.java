package com.finpath.core.dto;

import com.finpath.core.entity.User;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for User responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private UUID id;
    private String email;
    private Boolean emailVerified;
    private Instant createdAt;
    private Instant lastLoginAt;
    private Boolean hasProfile;

    public static UserDTO fromEntity(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .email(user.getEmail())
                .emailVerified(user.getEmailVerified())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .hasProfile(user.getProfile() != null)
                .build();
    }
}
