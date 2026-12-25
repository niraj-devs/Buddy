package com.buddy.config;

import com.buddy.auth.entity.Role;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.RoleRepository;
import com.buddy.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
        name = "buddy.bootstrap-admin.enabled",
        havingValue = "true"
)
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminBootstrap(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${buddy.bootstrap-admin.email:}") String email,
            @Value("${buddy.bootstrap-admin.password:}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (email == null || email.isBlank()) {
            throw new IllegalStateException("Bootstrap admin email is required");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName("ADMIN");
                    return roleRepository.save(role);
                });

        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElse(null);

        if (user == null) {
            if (password == null || password.isBlank()) {
                throw new IllegalStateException(
                        "Bootstrap admin password is required for a new account");
            }

            user = new User();
            user.setEmail(email.trim().toLowerCase());
            user.setFirstName("Buddy");
            user.setLastName("Administrator");
            user.setPasswordHash(passwordEncoder.encode(password));
            user.setEnabled(true);
        }

        boolean added = user.getRoles().add(adminRole);
        userRepository.save(user);

        System.out.println(
                added
                        ? "Buddy admin bootstrap completed."
                        : "Buddy admin already has ADMIN role."
        );
    }
}
