package com.college.canteen.controller;

import com.college.canteen.dto.FoodImageResponse;
import com.college.canteen.dto.FoodRequest;
import com.college.canteen.dto.FoodResponse;
import com.college.canteen.service.FoodImageService;
import com.college.canteen.service.FoodService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/foods")
public class FoodController {

    private final FoodService foodService;
    private final FoodImageService foodImageService;

    public FoodController(FoodService foodService, FoodImageService foodImageService) {
        this.foodService = foodService;
        this.foodImageService = foodImageService;
    }

    // POST /foods  -> add a new food item (201 Created)
    @PostMapping
    public ResponseEntity<FoodResponse> addFood(@Valid @RequestBody FoodRequest request) {
        FoodResponse response = foodService.addFood(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // GET /foods  -> all food items (200 OK)
    @GetMapping
    public ResponseEntity<List<FoodResponse>> getAllFoods() {
        return ResponseEntity.ok(foodService.getAllFoods());
    }

    // GET /foods/available  -> only available food items (200 OK)
    @GetMapping("/available")
    public ResponseEntity<List<FoodResponse>> getAvailableFoods() {
        return ResponseEntity.ok(foodService.getAvailableFoods());
    }

    // GET /foods/{id}  -> one food item (200 OK or 404)
    @GetMapping("/{id}")
    public ResponseEntity<FoodResponse> getFoodById(@PathVariable Long id) {
        return ResponseEntity.ok(foodService.getFoodById(id));
    }

    // PUT /foods/{id}  -> update food (200 OK or 404)
    @PutMapping("/{id}")
    public ResponseEntity<FoodResponse> updateFood(@PathVariable Long id,
                                                   @Valid @RequestBody FoodRequest request) {
        return ResponseEntity.ok(foodService.updateFood(id, request));
    }

    // GET /foods/{id}/image  -> the photo of the food (a default picture when no photo was uploaded)
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getFoodImage(@PathVariable Long id) {
        FoodImageResponse image = foodImageService.getImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePrivate())
                .body(image.getData());
    }

    // POST /foods/{id}/image  -> ADMIN uploads a photo (form field name: file)
    @PostMapping("/{id}/image")
    public ResponseEntity<FoodResponse> uploadFoodImage(@PathVariable Long id,
                                                        @RequestParam("file") MultipartFile file) {
        foodImageService.saveImage(id, file);
        return ResponseEntity.ok(foodService.getFoodById(id));
    }

    // DELETE /foods/{id}/image  -> ADMIN removes the photo (204 No Content)
    @DeleteMapping("/{id}/image")
    public ResponseEntity<Void> deleteFoodImage(@PathVariable Long id) {
        foodImageService.deleteImage(id);
        return ResponseEntity.noContent().build();
    }

    // DELETE /foods/{id}  -> delete food (204 No Content or 404)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFood(@PathVariable Long id) {
        foodService.deleteFood(id);
        return ResponseEntity.noContent().build();
    }
}
