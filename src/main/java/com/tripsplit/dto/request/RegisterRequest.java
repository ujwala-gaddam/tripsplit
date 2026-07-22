package com.tripsplit.dto.request;

import com.tripsplit.constants.AppConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "{auth.fullName.required}")
    @Size(min = AppConstants.MIN_NAME_LENGTH, max = AppConstants.MAX_NAME_LENGTH)
    private String fullName;

    @NotBlank(message = "{auth.email.required}")
    @Email(message = "{auth.email.invalid}")
    @Size(max = AppConstants.MAX_EMAIL_LENGTH)
    private String email;

    @NotBlank(message = "{auth.password.required}")
    @Size(min = AppConstants.MIN_PASSWORD_LENGTH, max = AppConstants.MAX_PASSWORD_LENGTH)
    private String password;
}
