package com.example.demo.task;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record TaskRequest(
        @NotBlank(message = "title is required")
        @Size(max = 120, message = "title must have at most 120 characters")
        String title,
        @Size(max = 400, message = "description must have at most 400 characters")
        String description,
        @NotNull(message = "status is required")
        TaskStatus status,
        @FutureOrPresent(message = "dueDate must be today or a future date")
        LocalDate dueDate
) {
}
