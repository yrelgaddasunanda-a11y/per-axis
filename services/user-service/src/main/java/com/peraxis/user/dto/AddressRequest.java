package com.peraxis.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddressRequest {

    @Size(max = 30, message = "Label too long")
    private String label;

    @NotBlank private String fullName;

    @NotBlank
    @Pattern(regexp = "^[+]?[0-9]{10,15}$")
    private String phone;

    @NotBlank private String addressLine1;
    private String addressLine2;

    @NotBlank private String city;
    @NotBlank private String state;

    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$", message = "Postal code must be 6 digits")
    private String postalCode;

    private String country = "IN";
    private boolean isDefault = false;
}
