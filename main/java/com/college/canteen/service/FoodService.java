package com.college.canteen.service;

import com.college.canteen.dto.FoodRequest;
import com.college.canteen.dto.FoodResponse;
import com.college.canteen.entity.Food;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.FoodImageRepository;
import com.college.canteen.repository.FoodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class FoodService {

    private final FoodRepository foodRepository;
    private final FoodImageRepository foodImageRepository;

    public FoodService(FoodRepository foodRepository, FoodImageRepository foodImageRepository) {
        this.foodRepository = foodRepository;
        this.foodImageRepository = foodImageRepository;
    }

    // Add a new food item
    public FoodResponse addFood(FoodRequest request) {
        Food food = new Food();
        copyRequestToEntity(request, food);
        Food savedFood = foodRepository.save(food);
        return toResponse(savedFood);
    }

    // Display all food items
    public List<FoodResponse> getAllFoods() {
        return toResponseList(foodRepository.findAll());
    }

    // Display only available food items
    public List<FoodResponse> getAvailableFoods() {
        return toResponseList(foodRepository.findByAvailableTrue());
    }

    // Search food by id
    public FoodResponse getFoodById(Long id) {
        return toResponse(findFoodOrThrow(id));
    }

    // Update food details
    public FoodResponse updateFood(Long id, FoodRequest request) {
        Food food = findFoodOrThrow(id);
        copyRequestToEntity(request, food);
        Food updatedFood = foodRepository.save(food);
        return toResponse(updatedFood);
    }

    // Delete food item
    @Transactional
    public void deleteFood(Long id) {
        Food food = findFoodOrThrow(id);
        foodImageRepository.deleteById(id);   // does nothing when the food has no uploaded photo
        foodRepository.delete(food);
    }

    // ---------- private helper methods ----------

    private Food findFoodOrThrow(Long id) {
        return foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found with id: " + id));
    }

    private void copyRequestToEntity(FoodRequest request, Food food) {
        food.setName(request.getName().trim());
        food.setDescription(request.getDescription());
        food.setPrice(request.getPrice());
        if (request.getAvailable() == null) {
            food.setAvailable(true);
        } else {
            food.setAvailable(request.getAvailable());
        }
    }

    private FoodResponse toResponse(Food food) {
        return new FoodResponse(food.getId(), food.getName(), food.getDescription(),
                food.getPrice(), food.getAvailable(), foodImageRepository.existsById(food.getId()));
    }

    private List<FoodResponse> toResponseList(List<Food> foods) {
        List<FoodResponse> responses = new ArrayList<>();
        for (Food food : foods) {
            responses.add(toResponse(food));
        }
        return responses;
    }
}
