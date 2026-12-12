package com.college.canteen.service;

import com.college.canteen.dto.RegisterRequest;
import com.college.canteen.dto.UserInfoResponse;
import com.college.canteen.entity.AppUser;
import com.college.canteen.entity.Customer;
import com.college.canteen.entity.Role;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.AppUserRepository;
import com.college.canteen.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository appUserRepository,
                       CustomerRepository customerRepository,
                       PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create a customer record + a login account (role USER)
    @Transactional
    public UserInfoResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (appUserRepository.existsByEmail(email) || customerRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with email " + email + " already exists");
        }

        Customer customer = new Customer();
        customer.setName(request.getName().trim());
        customer.setEmail(email);
        customer.setPhone(request.getPhone());
        Customer savedCustomer = customerRepository.save(customer);

        AppUser user = new AppUser();
        user.setName(savedCustomer.getName());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);
        user.setCustomer(savedCustomer);
        appUserRepository.save(user);

        return new UserInfoResponse(user.getName(), user.getEmail(), user.getRole().name());
    }

    // Who is logged in?
    public UserInfoResponse getCurrentUser(String email) {
        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new UserInfoResponse(user.getName(), user.getEmail(), user.getRole().name());
    }
}
