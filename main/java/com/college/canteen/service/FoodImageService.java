package com.college.canteen.service;

import com.college.canteen.dto.FoodImageResponse;
import com.college.canteen.entity.Food;
import com.college.canteen.entity.FoodImage;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.FoodImageRepository;
import com.college.canteen.repository.FoodRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class FoodImageService {

    private static final long MAX_SIZE_BYTES = 1024 * 1024;   // 1 MB
    private static final List<String> ALLOWED_TYPES =
            List.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final String[] COLORS =
            {"#1f5c47", "#c77d00", "#b83a26", "#2f7fbf", "#6b4e9b", "#2a8a8a"};

    private final FoodImageRepository foodImageRepository;
    private final FoodRepository foodRepository;

    public FoodImageService(FoodImageRepository foodImageRepository, FoodRepository foodRepository) {
        this.foodImageRepository = foodImageRepository;
        this.foodRepository = foodRepository;
    }

    // Save (or replace) the photo of a food item
    @Transactional
    public void saveImage(Long foodId, MultipartFile file) {
        findFoodOrThrow(foodId);

        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose an image file");
        }
        if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
            throw new BadRequestException("Only JPEG, PNG, WEBP or GIF images are allowed");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BadRequestException("Image must be smaller than 1 MB");
        }

        FoodImage image = foodImageRepository.findById(foodId).orElse(new FoodImage());
        image.setId(foodId);
        image.setContentType(file.getContentType());
        try {
            image.setData(file.getBytes());
        } catch (IOException e) {
            throw new BadRequestException("Could not read the image file");
        }
        foodImageRepository.save(image);
    }

    // Every food has a picture: the uploaded photo, or a default coloured picture with the first letter
    @Transactional(readOnly = true)
    public FoodImageResponse getImage(Long foodId) {
        Food food = findFoodOrThrow(foodId);

        FoodImage image = foodImageRepository.findById(foodId).orElse(null);
        if (image != null) {
            return new FoodImageResponse(image.getContentType(), image.getData());
        }
        return createDefaultImage(food);
    }

    // Remove the uploaded photo (the default picture is shown again)
    @Transactional
    public void deleteImage(Long foodId) {
        findFoodOrThrow(foodId);
        if (foodImageRepository.existsById(foodId)) {
            foodImageRepository.deleteById(foodId);
        }
    }

    // ---------- private helper methods ----------

    private Food findFoodOrThrow(Long foodId) {
        return foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found with id: " + foodId));
    }

    private FoodImageResponse createDefaultImage(Food food) {
        String color = COLORS[(int) (food.getId() % COLORS.length)];

        String letter = "?";
        if (food.getName() != null && !food.getName().isBlank()) {
            letter = food.getName().trim().substring(0, 1).toUpperCase();
        }
        letter = letter.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");

        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='600' height='400' viewBox='0 0 600 400'>"
                + "<rect width='600' height='400' fill='" + color + "'/>"
                + "<circle cx='300' cy='200' r='135' fill='white' fill-opacity='0.18'/>"
                + "<circle cx='300' cy='200' r='95' fill='none' stroke='white' stroke-opacity='0.5' stroke-width='6'/>"
                + "<text x='300' y='248' font-size='140' font-family='Arial, sans-serif' font-weight='bold' "
                + "text-anchor='middle' fill='white'>" + letter + "</text>"
                + "</svg>";

        return new FoodImageResponse("image/svg+xml", svg.getBytes(StandardCharsets.UTF_8));
    }
}
