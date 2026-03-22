package com.peraxis.product.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class AddReviewRequest {

    @NotNull @Min(1) @Max(5)
    private Integer rating;

    @NotBlank(message = "Title is required")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Comment is required")
    @Size(min = 10, max = 2000)
    private String comment;
}
