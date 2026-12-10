package com.egfs.erp.security.service;

import com.egfs.erp.security.config.BootstrapAdminProperties;
import com.egfs.erp.security.domain.AppUser;
import com.egfs.erp.security.domain.Role;
import com.egfs.erp.security.repository.AppUserRepository;
import com.egfs.erp.security.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminInitializerTest {

    @Mock
    private AppUserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private Role adminRole;

    @Test
    void createsAdministratorWithEncodedPasswordAndAdminRole() {
        BootstrapAdminInitializer initializer = initializer("a-secure-test-password");
        when(userRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.empty());
        when(roleRepository.findByCode("ADMIN")).thenReturn(Optional.of(adminRole));
        when(passwordEncoder.encode("a-secure-test-password")).thenReturn("encoded");

        initializer.run(null);

        verify(userRepository).save(any(AppUser.class));
    }

    @Test
    void doesNotResetExistingAdministrator() {
        BootstrapAdminInitializer initializer = initializer("a-secure-test-password");
        when(userRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(new AppUser("admin", "Admin", "old")));

        initializer.run(null);

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void rejectsShortBootstrapPassword() {
        BootstrapAdminInitializer initializer = initializer("short");

        assertThatThrownBy(() -> initializer.run(null)).isInstanceOf(IllegalStateException.class);
        verify(userRepository, never()).save(any());
    }

    private BootstrapAdminInitializer initializer(String password) {
        return new BootstrapAdminInitializer(new BootstrapAdminProperties(true, "admin", password, "Administrator"),
                userRepository, roleRepository, passwordEncoder);
    }
}
