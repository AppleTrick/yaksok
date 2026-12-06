package com.ssafy.yaksok.product.service;

import com.ssafy.yaksok.global.exception.BusinessException;
import com.ssafy.yaksok.product.entity.SupplementIcon;
import com.ssafy.yaksok.product.entity.UserProduct;
import com.ssafy.yaksok.product.repository.UserProductRepository;
import com.ssafy.yaksok.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 기능: 내 영양제 — 시험
 * 하는 일: 아이콘 바꾸기. 본인 것만, 정해진 모양만 받는지 본다.
 */
@ExtendWith(MockitoExtension.class)
class UserProductIconTest {

    @Mock
    UserProductRepository userProductRepository;

    @InjectMocks
    UserProductService service;

    private UserProduct mine(long ownerId) {
        User owner = mock(User.class);
        lenient().when(owner.getId()).thenReturn(ownerId);
        UserProduct up = UserProduct.create(owner, "루테인");
        when(userProductRepository.findById(10L)).thenReturn(Optional.of(up));
        return up;
    }

    @Test
    void 내_영양제의_아이콘을_바꾼다() {
        UserProduct up = mine(1L);
        service.changeIcon(1L, 10L, "eye");
        assertThat(up.getIcon()).isEqualTo(SupplementIcon.EYE);
    }

    @Test
    void 남의_영양제는_바꾸지_못한다() {
        UserProduct up = mine(2L);
        assertThatThrownBy(() -> service.changeIcon(1L, 10L, "EYE")).isInstanceOf(BusinessException.class);
        assertThat(up.getIcon()).isNull();
    }

    @Test
    void 없는_모양은_받지_않는다() {
        assertThatThrownBy(() -> service.changeIcon(1L, 10L, "ROCKET")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.changeIcon(1L, 10L, null)).isInstanceOf(BusinessException.class);
    }
}
