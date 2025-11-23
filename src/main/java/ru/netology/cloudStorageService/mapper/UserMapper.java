package ru.netology.cloudStorageService.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;
import org.springframework.stereotype.Component;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.dto.UserDTO;

@Component
@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(source = "login", target = "login")
    UserDTO toDTO(User user);

    @Mapping(source = "login", target = "login")
    User toEntity(UserDTO userDTO);
}
