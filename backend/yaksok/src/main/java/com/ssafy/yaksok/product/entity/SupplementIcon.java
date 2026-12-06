package com.ssafy.yaksok.product.entity;

/**
 * 기능: 내 영양제
 * 하는 일: 내 영양제 아이콘으로 고를 수 있는 모양 9가지. 색은 하나로 두고 모양으로 구분한다.
 * 연결: UserProduct.icon, PATCH /api/v1/products/user/{id}/icon, 화면 features/my-supplements/icons.ts
 * 주의: 화면의 아이콘 목록(icons.ts)과 이름을 맞춘다. 고르지 않았으면 비워 두고 화면이 이름으로 짐작한다
 */
public enum SupplementIcon {
    CAPSULE, TABLET, BOTTLE, DROP, GUMMY, EYE, BONE, LEAF, HEART;

    /** 글자를 아이콘으로 바꾼다. 없는 이름이면 null */
    public static SupplementIcon from(String value) {
        if (value == null) return null;
        for (SupplementIcon icon : values()) {
            if (icon.name().equalsIgnoreCase(value.trim())) return icon;
        }
        return null;
    }
}
