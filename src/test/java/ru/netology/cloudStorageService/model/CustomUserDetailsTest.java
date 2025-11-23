package ru.netology.cloudStorageService.model;

import org.junit.jupiter.api.Test;
import java.util.Collection;
import static org.assertj.core.api.Assertions.assertThat;

public class CustomUserDetailsTest {

    @Test
    void testCustomUserDetailsMethods() {
        User user = new User();
        user.setLogin("testuser");
        user.setPasswordHash("password123");

        CustomUserDetails customUserDetails = new CustomUserDetails(user);

        assertThat(customUserDetails.getUsername()).isEqualTo("testuser");
        assertThat(customUserDetails.getPassword()).isEqualTo("password123");

        Collection<?> authorities = customUserDetails.getAuthorities();
        assertThat(authorities).isEmpty(); // Ожидаем пустой набор авторитетов

        assertThat(customUserDetails.isAccountNonExpired()).isTrue();
        assertThat(customUserDetails.isAccountNonLocked()).isTrue();
        assertThat(customUserDetails.isCredentialsNonExpired()).isTrue();
        assertThat(customUserDetails.isEnabled()).isTrue();
    }
}
