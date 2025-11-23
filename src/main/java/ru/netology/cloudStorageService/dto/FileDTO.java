package ru.netology.cloudStorageService.dto;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileDTO {
    private String filename;
    private long size;
    private String uploadDate;
}