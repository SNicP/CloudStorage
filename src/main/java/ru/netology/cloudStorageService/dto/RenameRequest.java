package ru.netology.cloudStorageService.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RenameRequest {
    @NotBlank(message = "Имя файла не может быть пустым")
    private String name;
}
