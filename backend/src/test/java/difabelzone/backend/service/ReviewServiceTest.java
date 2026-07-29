package difabelzone.backend.service;

import difabelzone.backend.dto.response.ReviewDTO;
import difabelzone.backend.entity.Product;
import difabelzone.backend.entity.Review;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.repository.ReviewRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.ReviewServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private ModelMapper modelMapper;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    @Test
    void createReview_success() {
        Long productId = 1L, userId = 1L;
        Product product = new Product(); product.setProductId(productId);
        User user = new User(); user.setUserId(userId); user.setUserName("user1");
        ReviewDTO dto = new ReviewDTO(null, 5, "Great!", 4, null, null);
        Review review = new Review(); review.setReviewId(1L); review.setRating(5);
        review.setComment("Great!"); review.setAccessibilityRating(4);
        review.setProduct(product); review.setUser(user);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(reviewRepository.findByProductProductIdAndUserUserId(productId, userId)).thenReturn(null);
        when(modelMapper.map(dto, Review.class)).thenReturn(review);
        when(reviewRepository.save(any(Review.class))).thenReturn(review);

        ReviewDTO result = reviewService.createReview(productId, userId, dto);

        assertThat(result.rating()).isEqualTo(5);
        assertThat(result.comment()).isEqualTo("Great!");
        assertThat(result.accessibilityRating()).isEqualTo(4);
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void createReview_duplicate_throwsException() {
        Long productId = 1L, userId = 1L;
        Product product = new Product(); product.setProductId(productId);
        User user = new User(); user.setUserId(userId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(reviewRepository.findByProductProductIdAndUserUserId(productId, userId))
                .thenReturn(new Review());

        ReviewDTO dto = new ReviewDTO(null, 4, "Nice", 3, null, null);
        assertThatThrownBy(() -> reviewService.createReview(productId, userId, dto))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("already reviewed");
    }

    @Test
    void getReviewsByProduct_returnsList() {
        Long productId = 1L;
        Product product = new Product(); product.setProductId(productId);
        User user = new User(); user.setUserId(1L); user.setUserName("user1");
        Review review = new Review(); review.setReviewId(1L); review.setRating(4);
        review.setComment("Good"); review.setAccessibilityRating(3);
        review.setProduct(product); review.setUser(user);

        when(reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId))
                .thenReturn(List.of(review));

        List<ReviewDTO> result = reviewService.getReviewsByProduct(productId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).rating()).isEqualTo(4);
    }

    @Test
    void deleteReview_success() {
        Long reviewId = 1L, userId = 1L;
        User user = new User(); user.setUserId(userId);
        Review review = new Review(); review.setReviewId(reviewId); review.setUser(user);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        reviewService.deleteReview(reviewId, userId);

        verify(reviewRepository).delete(review);
    }

    @Test
    void deleteReview_notOwner_throwsException() {
        Long reviewId = 1L;
        User user = new User(); user.setUserId(2L);
        Review review = new Review(); review.setReviewId(reviewId); review.setUser(user);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.deleteReview(reviewId, 1L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("own review");
    }

    @Test
    void getAverageRating_returnsAverage() {
        Long productId = 1L;
        Product product = new Product(); product.setProductId(productId);
        User user = new User(); user.setUserId(1L);
        Review r1 = new Review(); r1.setRating(5); r1.setProduct(product); r1.setUser(user);
        Review r2 = new Review(); r2.setRating(3); r2.setProduct(product); r2.setUser(user);

        when(reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId))
                .thenReturn(List.of(r1, r2));

        Double avg = reviewService.getAverageRating(productId);

        assertThat(avg).isEqualTo(4.0);
    }

    @Test
    void getAverageAccessibilityScore_filtersNulls() {
        Long productId = 1L;
        Product product = new Product(); product.setProductId(productId);
        User user = new User(); user.setUserId(1L);
        Review r1 = new Review(); r1.setAccessibilityRating(5); r1.setProduct(product); r1.setUser(user);
        Review r2 = new Review(); r2.setAccessibilityRating(null); r2.setProduct(product); r2.setUser(user);
        Review r3 = new Review(); r3.setAccessibilityRating(3); r3.setProduct(product); r3.setUser(user);

        when(reviewRepository.findByProductProductIdOrderByReviewIdDesc(productId))
                .thenReturn(List.of(r1, r2, r3));

        Double score = reviewService.getAverageAccessibilityScore(productId);

        assertThat(score).isEqualTo(4.0);
    }

    @Test
    void updateReview_success() {
        Long reviewId = 1L, userId = 1L;
        User user = new User(); user.setUserId(userId);
        Product product = new Product(); product.setProductId(1L);
        Review existing = new Review(); existing.setReviewId(reviewId);
        existing.setUser(user); existing.setProduct(product);
        existing.setRating(3); existing.setComment("Meh"); existing.setAccessibilityRating(2);

        ReviewDTO update = new ReviewDTO(null, 5, "Updated!", 5, null, null);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(existing));
        when(reviewRepository.save(any(Review.class))).thenReturn(existing);

        ReviewDTO result = reviewService.updateReview(reviewId, userId, update);

        assertThat(result.rating()).isEqualTo(5);
        assertThat(result.comment()).isEqualTo("Updated!");
        verify(reviewRepository).save(existing);
    }
}
