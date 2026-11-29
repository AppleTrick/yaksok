package com.ssafy.yaksok.user.enums;

import com.nimbusds.openid.connect.sdk.claims.Gender;

/**
 * 기능: 계정
 * 하는 일: 역할, 상태, 로그인 방식, 나이대(10대~90대), 성별 값 목록.
 */
public final class UserEnums {

    private UserEnums() {}

    public enum UserRole {
        USER, ADMIN
    }

    public enum UserStatus {
        ACTIVE, DELETED
    }

    public enum OAuthProvider {
        KAKAO
    }

    public enum AgeGroup{
        TEN, TWENTY, THIRTY, FORTY, FIFTY, SIXTY, SEVENTY, EIGHTY, NINETY;

        public static AgeGroup from(String value) {
            return AgeGroup.valueOf(value.toUpperCase());
        }
    }

    public enum Gender{
        MALE, FEMALE;
        public static Gender from(String value) {
            return Gender.valueOf(value.toUpperCase());
        }
    }

}
