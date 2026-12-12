package com.college.canteen.service;

import com.college.canteen.dto.FoodImageResponse;
import com.college.canteen.entity.Food;
import com.college.canteen.entity.FoodImage;
import com.college.canteen.exception.BadRequestException;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.FoodImageRepository;
import com.college.canteen.repository.FoodRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FoodImageServiceTest {

    @Mock
    private FoodImageRepository foodImageRepository;

    @Mock
    private FoodRepository foodRepository;

    @InjectMocks
    private FoodImageService foodImageService;

    private Food createFood() {
        Food food = new Food();
        food.setId(1L);
        food.setName("Veg Sandwich");
        return food;
    }

    @Test
    void saveImage_rejectsEmptyFile() {
        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);

        assertThrows(BadRequestException.class, () -> foodImageService.saveImage(1L, file));
    }

    @Test
    void saveImage_rejectsNonImageFile() {
        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "hello".getBytes());

        assertThrows(BadRequestException.class, () -> foodImageService.saveImage(1L, file));
    }

    @Test
    void saveImage_rejectsFileLargerThanOneMegabyte() {
        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", new byte[1024 * 1024 + 1]);

        assertThrows(BadRequestException.class, () -> foodImageService.saveImage(1L, file));
    }

    @Test
    void saveImage_savesValidImage() {
        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        when(foodImageRepository.findById(1L)).thenReturn(Optional.empty());
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1, 2, 3});

        foodImageService.saveImage(1L, file);

        verify(foodImageRepository).save(any(FoodImage.class));
    }

    @Test
    void getImage_returnsUploadedPhoto() {
        FoodImage image = new FoodImage();
        image.setId(1L);
        image.setContentType("image/png");
        image.setData(new byte[]{9, 9});

        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        when(foodImageRepository.findById(1L)).thenReturn(Optional.of(image));

        FoodImageResponse response = foodImageService.getImage(1L);

        assertEquals("image/png", response.getContentType());
        assertEquals(2, response.getData().length);
    }

    @Test
    void getImage_returnsDefaultPictureWhenNothingWasUploaded() {
        when(foodRepository.findById(1L)).thenReturn(Optional.of(createFood()));
        when(foodImageRepository.findById(1L)).thenReturn(Optional.empty());

        FoodImageResponse response = foodImageService.getImage(1L);

        assertEquals("image/svg+xml", response.getContentType());
        String svg = new String(response.getData(), StandardCharsets.UTF_8);
        assertTrue(svg.contains("<svg"));
        assertTrue(svg.contains(">V<"));        // first letter of "Veg Sandwich"
    }

    @Test
    void getImage_failsForUnknownFood() {
        when(foodRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> foodImageService.getImage(99L));
    }
}
