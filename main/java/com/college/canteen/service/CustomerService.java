package com.college.canteen.service;

import com.college.canteen.dto.CustomerRequest;
import com.college.canteen.dto.CustomerResponse;
import com.college.canteen.entity.Customer;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // Register a new customer
    public CustomerResponse registerCustomer(CustomerRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (customerRepository.existsByEmail(email)) {
            throw new BadRequestException("A customer with email " + email + " is already registered");
        }

        Customer customer = new Customer();
        customer.setName(request.getName().trim());
        customer.setEmail(email);
        customer.setPhone(request.getPhone());

        Customer savedCustomer = customerRepository.save(customer);
        return toResponse(savedCustomer);
    }

    // Display all customers
    public List<CustomerResponse> getAllCustomers() {
        List<CustomerResponse> responses = new ArrayList<>();
        for (Customer customer : customerRepository.findAll()) {
            responses.add(toResponse(customer));
        }
        return responses;
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(),
                customer.getEmail(), customer.getPhone());
    }
}
