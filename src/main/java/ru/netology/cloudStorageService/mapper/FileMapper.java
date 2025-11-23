package ru.netology.cloudStorageService.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.netology.cloudStorageService.model.File;
import ru.netology.cloudStorageService.dto.FileDTO;

@Mapper(componentModel = "spring", uses = {UserMapper.class})
public interface FileMapper {

    @Mapping(source = "filename", target = "filename")
    @Mapping(source = "fileSize", target = "size")
    FileDTO toDTO(File file);

    @Mapping(source = "filename", target = "filename")
    @Mapping(source = "size", target = "fileSize")
    File toEntity(FileDTO fileDTO);
}
