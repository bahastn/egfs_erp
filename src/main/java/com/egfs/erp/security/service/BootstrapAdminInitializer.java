package com.egfs.erp.security.service;

import com.egfs.erp.security.config.BootstrapAdminProperties;
import com.egfs.erp.security.domain.AppUser;
import com.egfs.erp.security.domain.Role;
import com.egfs.erp.security.repository.AppUserRepository;
import com.egfs.erp.security.repository.RoleRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "egfs.security.bootstrap-admin", name = "enabled", havingValue = "true")
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final BootstrapAdminProperties properties;
    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAdminInitializer(BootstrapAdminProperties properties, AppUserRepository userRepository,
                                     RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (properties.username() == null || properties.username().isBlank()
                || properties.password() == null || properties.password().length() < 12) {
            throw new IllegalStateException("Bootstrap administrator requires a username and a password of at least 12 characters");
        }
        if (userRepository.findByUsernameIgnoreCase(properties.username()).isPresent()) {
            return;
        }
        Role adminRole = roleRepository.findByCode("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing"));
        String displayName = properties.displayName() == null || properties.displayName().isBlank()
                ? properties.username() : properties.displayName();
        AppUser user = new AppUser(properties.username().trim(), displayName, passwordEncoder.encode(properties.password()));
        user.getRoles().add(adminRole);
        userRepository.save(user);
    }
}
