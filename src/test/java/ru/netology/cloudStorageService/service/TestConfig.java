package ru.netology.cloudStorageService.service;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import ru.netology.cloudStorageService.exception.GlobalExceptionHandler;

@Configuration
@MapperScan(basePackages = "ru.netology.cloudStorageService.mapper")
@Import(GlobalExceptionHandler.class)
public class TestConfig {
}