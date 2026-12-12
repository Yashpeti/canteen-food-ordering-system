package com.college.canteen.config;

import com.college.canteen.entity.AppUser;
import com.college.canteen.entity.Role;
import com.college.canteen.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Runs once when the application starts and creates the admin account if it does not exist
@Component
public class DataInitializer implements CommandLineRunner {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(AppUserRepository appUserRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.name:Canteen Admin}") String adminName,
                           @Value("${app.admin.email:admin@canteen.com}") String adminEmail,
                           @Value("${app.admin.password:admin123}") String adminPassword) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        String email = adminEmail.trim().toLowerCase();

        if (!appUserRepository.existsByEmail(email)) {
            AppUser admin = new AppUser();
            admin.setName(adminName);
            admin.setEmail(email);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            appUserRepository.save(admin);
            System.out.println("Admin account created. Login email: " + email);
        }
    }
}
