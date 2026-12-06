package com.ssafy.yaksok.product.service;

import com.ssafy.yaksok.ingredient.entity.Ingredient;
import com.ssafy.yaksok.ingredient.repository.IngredientRepository;
import com.ssafy.yaksok.product.dto.RegisterCustomProductRequest;
import com.ssafy.yaksok.product.entity.UnknownProductReport;
import com.ssafy.yaksok.product.entity.UserProductIngredient;
import com.ssafy.yaksok.product.repository.UnknownProductReportRepository;
import com.ssafy.yaksok.product.repository.UserProductIngredientRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.global.exception.ErrorCode;
import com.ssafy.yaksok.notification.repository.NotificationLogRepository;
import com.ssafy.yaksok.notification.repository.NotificationRepository;
import com.ssafy.yaksok.product.dto.ProductIngredientResponse;
import com.ssafy.yaksok.product.dto.RegisterUserProductRequest;
import com.ssafy.yaksok.product.dto.UserProductResponse;
import com.ssafy.yaksok.product.entity.Product;
import com.ssafy.yaksok.product.entity.SupplementIcon;
import com.ssafy.yaksok.product.entity.UserProduct;
import com.ssafy.yaksok.product.repository.UserProductRepository;
import com.ssafy.yaksok.user.entity.User;
import com.ssafy.yaksok.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 기능: 내 영양제, 개인 등록(성분표)
 * 하는 일: 내 영양제 목록(성분 포함)·등록·삭제. DB에 없는 제품은 성분과 함께 등록한다.
 * 연결: ProductController, UserProductNotificationService, UserService, IntakeService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProductService {
    private final UserProductRepository userProductRepository;
    private final UserRepository userRepository;
    private final ProductService productService;
    private final ProductIngredientService productIngredientService;
    private final NotificationRepository notificationRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final UserProductIngredientRepository userProductIngredientRepository;
    private final IngredientRepository ingredientRepository;
    private final UnknownProductReportRepository unknownProductReportRepository;

    /**
     * 사용자 영양제 목록 조회
     */
    @Transactional(readOnly = true)
    public List<UserProductResponse> getUserProducts(Long userId) {
        log.debug("사용자 영양제 목록 조회: userId={}", userId);

        // 1. 사용자 영양제 기본 정보 조회
        List<UserProductResponse> userProducts = userProductRepository.findUserProducts(userId);

        if (userProducts.isEmpty()) {
            return List.of();
        }

        // 2. productId 목록 추출 (null 포함)
        List<Long> productIds = userProducts.stream()
                .map(UserProductResponse::getProductId)
                .toList();

        // 3. productId가 null이 아닌 것만 성분 조회 대상으로 사용
        List<Long> validProductIds = productIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        // 4. productId → 성분 맵 구성
        Map<Long, List<ProductIngredientResponse>> ingredientMap;

        if (!validProductIds.isEmpty()) {
            List<ProductIngredientResponse> ingredients = productIngredientService
                    .findIngredientsByProductIds(validProductIds);

            ingredientMap = ingredients.stream()
                    .collect(Collectors.groupingBy(
                            ProductIngredientResponse::getProductId));
        } else {
            ingredientMap = Map.of();
        }

        // 5. DB에 없는 제품(직접 등록)은 사용자가 확인한 성분표 값을 쓴다
        List<Long> customIds = userProducts.stream().filter(up -> up.getProductId() == null)
                .map(UserProductResponse::getUserProductId).toList();
        Map<Long, List<ProductIngredientResponse>> customMap = customIds.isEmpty() ? Map.of()
                : userProductIngredientRepository.findByUserProductIds(customIds).stream()
                .collect(Collectors.groupingBy(x -> x.getUserProduct().getId(), Collectors.mapping(x ->
                        ProductIngredientResponse.builder()
                                .ingredientId(x.getIngredient().getId())
                                .name(x.getIngredient().getIngredientName())
                                .amount(x.getAmount()).unit(x.getUnit()).build(), Collectors.toList())));

        // 6. userProducts에 성분 주입
        userProducts.forEach(up -> {
            if (up.getProductId() == null) {
                List<ProductIngredientResponse> custom = customMap.get(up.getUserProductId());
                up.setIngredients(custom);                       // 성분을 넣지 않은 직접 등록은 null
                up.setIngredientSource(custom == null ? null : "LABEL");
            } else {
                up.setIngredientSource("DB");
                // product는 있으나 성분이 없을 수도 있음
                up.setIngredients(
                        ingredientMap.getOrDefault(up.getProductId(), List.of()));
            }
        });

        log.info("사용자 영양제 조회 완료: userId={}, count={}", userId, userProducts.size());
        return userProducts;
    }

    /**
     * 영양제 등록 (본인 것만 등록 - 가족 기능 제외)
     */
    @Transactional
    public UserProduct registerUserProduct(Long userId, RegisterUserProductRequest request) {
        log.info("영양제 등록 시작: userId={}, productId={}", userId, request.getProductId());

        // 1. 사용자 검증
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        log.debug("사용자 검증 완료: {}", user.getName());

        // 2. 제품 검증
        Product product = productService.findById(request.getProductId());
        log.debug("제품 검증 완료: {}", product.getPrdlstNm());

        // 3. UserProduct 생성 (user와 targetMember를 동일하게 설정)
        UserProduct userProduct = UserProduct.create(
                user,
                product,
                request.getNickname(),
                request.getDailyDose(),
                request.getDoseAmount(),
                request.getDoseUnit());

        // 4. 저장
        UserProduct saved = userProductRepository.save(userProduct);

        log.info("영양제 등록 완료: userProductId={}", saved.getId());
        return saved;
    }

    /** 내 영양제의 아이콘 모양을 바꾼다. 본인 것만, 정해진 9가지만 */
    @Transactional
    public void changeIcon(Long userId, Long userProductId, String icon) {
        SupplementIcon value = SupplementIcon.from(icon);
        if (value == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        UserProduct userProduct = userProductRepository.findById(userProductId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_PRODUCT_NOT_FOUND));
        if (!userProduct.getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.USER_PRODUCT_UNAUTHORIZED);
        }
        userProduct.changeIcon(value);
    }

    /**
     * 영양제 삭제 (권한 체크)
     */
    @Transactional
    public void deleteUserProduct(Long userId, Long userProductId) {
        log.info("영양제 삭제 시도: userId={}, userProductId={}", userId, userProductId);

        // 1. UserProduct 조회
        UserProduct userProduct = userProductRepository.findById(userProductId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_PRODUCT_NOT_FOUND));

        // 2. 권한 검증 (본인 것만 삭제 가능)
        if (!userProduct.getUser().getId().equals(userId)) {
            log.warn("권한 없는 삭제 시도: userId={}, ownerId={}",
                    userId, userProduct.getUser().getId());
            throw new BusinessException(ErrorCode.USER_PRODUCT_UNAUTHORIZED);
        }

        // 3. 연관된 알림 및 로그 삭제 (FK 제약 조건 해결)
        notificationRepository.deleteAllByUserProductId(userProductId);
        notificationLogRepository.deleteAllByUserProductId(userProductId);
        userProductIngredientRepository.deleteAllByUserProductId(userProductId);

        // 4. 삭제
        userProductRepository.delete(userProduct);

        log.info("영양제 삭제 완료: userProductId={}", userProductId);
    }

    /** 이름으로 내 영양제 찾기 (없으면 오류) */
    public UserProduct findByUserIdAndNickname(long userId, String nickname) {
        return userProductRepository.findByUserIdAndNickname(userId, nickname).orElseThrow(
                () -> new BusinessException(ErrorCode.USER_PRODUCT_NOT_FOUND));
    }

    /**
     * DB에 없는 제품을 성분과 함께 등록한다. 성분은 사용자 제품에만 붙고 공용 제품 DB에는 넣지 않는다.
     */
    @Transactional
    public UserProduct registerCustomProduct(Long userId, RegisterCustomProductRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        String nickname = request.getNickname().trim();
        if (userProductRepository.existsByUserIdAndNickname(userId, nickname)) {
            throw new BusinessException(ErrorCode.USER_PRODUCT_DUPLICATE_NICKNAME);
        }
        int dailyDose = request.getDailyDose() == null ? 1 : request.getDailyDose();
        UserProduct saved = userProductRepository.save(
                UserProduct.create(user, null, nickname, dailyDose, BigDecimal.ONE, null));

        Map<Long, Ingredient> dict = ingredientRepository.findAllById(
                request.getIngredients().stream().map(RegisterCustomProductRequest.Item::getIngredientId).distinct().toList())
                .stream().collect(Collectors.toMap(Ingredient::getId, i -> i));
        Set<Long> seen = new HashSet<>();
        List<UserProductIngredient> rows = new ArrayList<>();
        for (RegisterCustomProductRequest.Item item : request.getIngredients()) {
            Ingredient ing = dict.get(item.getIngredientId());
            if (ing == null) throw new BusinessException(ErrorCode.INVALID_REQUEST);
            if (!seen.add(ing.getId())) continue;          // 같은 성분이 두 번 오면 처음 값만
            rows.add(UserProductIngredient.of(saved, ing, item.getAmount(), item.getSource()));
        }
        userProductIngredientRepository.saveAll(rows);
        unknownProductReportRepository.save(
                UnknownProductReport.of(nickname, request.getScannedName(), rows.size(),
                        rows.stream().anyMatch(r -> r.getSource() == UserProductIngredient.Source.LABEL)));
        log.info("DB에 없는 제품 등록: userId={}, userProductId={}, 성분 {}", userId, saved.getId(), rows.size());
        return saved;
    }

    /** 이름만으로 등록 (같은 이름이 있으면 오류) */
    public void registerUserProductSelf(UserProduct userProduct) {
        if (userProductRepository.existsByUserIdAndNickname(userProduct.getUser().getId(), userProduct.getNickname())) {
            throw new BusinessException(ErrorCode.USER_PRODUCT_DUPLICATE_NICKNAME);
        }
        userProductRepository.save(userProduct);
    }
}
