package com.college.canteen.repository;

import com.college.canteen.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Generates: SELECT COUNT(*) > 0 FROM customers WHERE email = ?
    boolean existsByEmail(String email);
}
