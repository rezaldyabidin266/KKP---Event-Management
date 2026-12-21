package com.skyline.skatecross.modules.registration.dto;

import java.time.LocalDate;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;

public class RegistrationRequest {

    @NotNull
    @Positive
    public Long eventId;

    @NotBlank
    @Size(max = 160)
    public String picName;

    @NotBlank
    @Size(max = 32)
    public String phone;

    @Email
    @Size(max = 254)
    public String email;

    @Size(max = 160)
    public String clubName;

    @Size(max = 40)
    public String discountCode;

    @NotEmpty
    @Size(max = 100)
    @Valid
    public List<AthleteInput> athletes;

    public static class AthleteInput {

        public Long id;

        @NotBlank
        @Size(max = 160)
        public String fullName;

        @NotNull
        @PastOrPresent
        public LocalDate birthDate;

        @NotBlank
        @Pattern(regexp = "MALE|FEMALE")
        public String gender;

        @NotEmpty
        public List<@NotNull @Positive Long> categoryIds;
    }
}
