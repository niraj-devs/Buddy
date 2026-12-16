package com.buddy.auth.service;

import com.buddy.auth.entity.Role;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BuddyUserDetailsServiceTest {

    private UserRepository userRepository;
    private BuddyUserDetailsService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        service = new BuddyUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsernameShouldReturnUserDetails() {
        User user = createUser(true);

        when(userRepository.findByEmail("test@buddy.com"))
                .thenReturn(Optional.of(user));

        UserDetails details =
                service.loadUserByUsername("test@buddy.com");

        assertEquals("test@buddy.com", details.getUsername());
        assertEquals("encoded-password", details.getPassword());
        assertTrue(details.isEnabled());

        verify(userRepository).findByEmail("test@buddy.com");
    }

    @Test
    void loadUserByUsernameShouldMapRolesToAuthorities() {
        User user = createUser(true);

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        UserDetails details =
                service.loadUserByUsername(user.getEmail());

        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_STUDENT")));

        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void loadUserByUsernameShouldMarkDisabledUserAsDisabled() {
        User user = createUser(false);

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        UserDetails details =
                service.loadUserByUsername(user.getEmail());

        assertFalse(details.isEnabled());
    }

    @Test
    void loadUserByUsernameShouldRejectUnknownEmail() {
        when(userRepository.findByEmail("missing@buddy.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing@buddy.com")
        );

        verify(userRepository).findByEmail("missing@buddy.com");
    }

    private User createUser(boolean enabled) {
        Role student = new Role();
        student.setName("STUDENT");

        Role admin = new Role();
        admin.setName("ADMIN");

        User user = new User();
        user.setFirstName("Niraj");
        user.setLastName("Rana");
        user.setEmail("test@buddy.com");
        user.setPasswordHash("encoded-password");
        user.setEnabled(enabled);
        user.setRoles(Set.of(student, admin));

        return user;
    }
}