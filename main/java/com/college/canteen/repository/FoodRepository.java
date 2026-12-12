package com.college.canteen.repository;

import com.college.canteen.entity.Food;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodRepository extends JpaRepository<Food, Long> {

    // Spring reads the method name and generates: SELECT * FROM foods WHERE available = true
    List<Food> findByAvailableTrue();
}
