package com.nexusapi.config;

import com.nexusapi.common.enums.AccountStatus;
import com.nexusapi.common.enums.Role;
import com.nexusapi.persistence.entity.Organization;
import com.nexusapi.persistence.entity.UserAccount;
import com.nexusapi.persistence.repository.OrganizationRepository;
import com.nexusapi.persistence.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@ConditionalOnProperty(prefix = "nexus.bootstrap", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {
    private final OrganizationRepository organizations;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Value("${nexus.bootstrap.admin-email:admin@nexusapi.local}")
    private String adminEmail;
    @Value("${nexus.bootstrap.admin-password:ChangeMe123!}")
    private String adminPassword;
    @Value("${nexus.bootstrap.organization-name:Nexus Platform}")
    private String organizationName;

    public DataInitializer(OrganizationRepository organizations, UserRepository users, PasswordEncoder passwordEncoder) {
        this.organizations = organizations;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.existsByEmailIgnoreCase(adminEmail)) return;
        Organization org = organizations.findBySlug("nexus-platform").orElseGet(() -> {
            Organization created = new Organization();
            created.setName(organizationName);
            created.setSlug("nexus-platform");
            created.setDomain("nexusapi.local");
            created.setPlan("ENTERPRISE");
            created.setStatus(AccountStatus.ACTIVE);
            return organizations.save(created);
        });
        UserAccount admin = new UserAccount();
        admin.setOrganization(org);
        admin.setEmail(adminEmail.toLowerCase(Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setFullName("Platform Administrator");
        admin.setRole(Role.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        users.save(admin);
    }
}
