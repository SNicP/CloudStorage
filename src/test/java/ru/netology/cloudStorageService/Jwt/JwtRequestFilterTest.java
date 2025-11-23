package ru.netology.cloudStorageService.Jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import ru.netology.cloudStorageService.model.CustomUserDetails;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.service.UserService;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtRequestFilterTest {

    @Mock
    private JwtTokenUtil jwtTokenUtil;

    @Mock
    private UserService userService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtRequestFilter jwtRequestFilter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doFilterInternal_setsAuthentication_whenTokenValid() throws ServletException, IOException {
        String token = "valid.token";
        String login = "testuser";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenUtil.extractUsername(token)).thenReturn(login);
        when(jwtTokenUtil.validateToken(token, login)).thenReturn(true);

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash("password");

        CustomUserDetails userDetails = new CustomUserDetails(user);
        when(userService.loadUserByUsername(login)).thenReturn(userDetails);

        jwtRequestFilter.doFilterInternal(request, response, filterChain);

        verify(jwtTokenUtil).extractUsername(token);
        verify(jwtTokenUtil).validateToken(token, login);

        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNotNull()
                .isInstanceOf(UsernamePasswordAuthenticationToken.class)
                .extracting("principal")
                .isEqualTo(userDetails);

        verify(filterChain).doFilter(request, response);
    }



    @Test
    void doFilterInternal_doesNotSetAuthentication_whenTokenAbsent() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        jwtRequestFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    void doFilterInternal_doesNotSetAuthentication_whenTokenInvalid() throws ServletException, IOException {
        String token = "invalid.token";
        String login = "testuser";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("auth-token", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenUtil.extractUsername(token)).thenReturn(login);
        when(jwtTokenUtil.validateToken(token, login)).thenReturn(false);

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash("password");
        CustomUserDetails userDetails = new CustomUserDetails(user);

        when(userService.loadUserByUsername(login)).thenReturn(userDetails);

        jwtRequestFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain, times(1)).doFilter(request, response);
    }
}
