package ru.netology.cloudStorageService.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.netology.cloudStorageService.Jwt.JwtTokenUtil;
import ru.netology.cloudStorageService.config.JwtConfig;
import ru.netology.cloudStorageService.model.File;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.service.CustomUserDetailsService;
import ru.netology.cloudStorageService.service.FileService;
import ru.netology.cloudStorageService.service.UserService;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FileController.class)
@Import({JwtConfig.class})
public class FileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtTokenUtil jwtTokenUtil;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private FileService fileService;

    @MockitoBean
    private UserService userService;

    @Test
    @WithMockUser(username = "testuser")
    void listFiles_returnsDtoList() throws Exception {
        User user = new User();
        user.setLogin("testuser");

        when(fileService.listFiles(user, 10)).thenReturn(Collections.emptyList());
        when(userService.findByLogin("testuser")).thenReturn(user);
        when(jwtTokenUtil.extractUsername("test-token-string")).thenReturn("testuser");

        mockMvc.perform(get("/list")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("auth-token", "test-token-string"))
                .andExpect(status().isNoContent())
                .andExpect(jsonPath("$.length()").doesNotExist());
    }
}
