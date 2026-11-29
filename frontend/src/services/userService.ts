/**
 * 기능: 내 정보
 * 하는 일: 내 이름·정보 읽기, 고치기, 비밀번호 변경, 탈퇴, 로그아웃 API
 * 연결: /api/v1/user/*, /api/v1/auth/logout
 * 주의: changePassword(PUT /user/password)와 withdrawUser(DELETE /user/me)는 백엔드에 없는 주소를 부른다
 */
import axios from '@/lib/axios';

export interface Disease {
    id: number;
    sickName: string;
}

export interface UserProduct {
    userProductId: number;
    productId: number;
    productName: string;
    nickname: string;
    dailyDose: number;
    doseAmount: number;
    doseUnit: string;
    active: boolean;
}

export interface UserName {
    name: string;
}

export interface UserInfo {
    userDataResponse: {
        email: string;
        name: string;
        ageGroup: string;
        gender: string;
    };
    userDiseases: Disease[];
    allDiseases: Disease[];
    userProducts: UserProduct[];
}

export interface UserUpdateData {
    name: string;
    ageGroup: string;
    gender: string;
    diseaseIds: number[];
}

/** 내 이름 */
export const fetchUserName = async (): Promise<UserName | null> => {
    try {
        const response = await axios.get('/api/v1/user/me');
        if (response.status === 200 && response.data.success) {
            return response.data.data;
        }
    } catch (error) {
        console.error("사용자 이름을 가져오는 데 실패했습니다:", error);
    }
    return null;
};

/** 내 정보 */
export const fetchUserInfo = async (): Promise<UserInfo | null> => {
    try {
        const response = await axios.get('/api/v1/user/info');
        if (response.status === 200 && response.data.success) {
            return response.data.data;
        }
    } catch (error) {
        console.error("사용자 정보를 가져오는 데 실패했습니다:", error);
    }
    return null;
};

/** 내 정보 고치기 */
export const updateUserInfo = async (data: UserUpdateData): Promise<boolean> => {
    try {
        const response = await axios.put('/api/v1/user/edit', data);
        if (response.status === 200 && response.data.success) {
            return true;
        }
    } catch (error) {
        console.error("사용자 정보 수정 실패:", error);
    }
    return false;
};

/** 비밀번호 변경 (백엔드에 없는 API) */
export const changePassword = async (currentPassword: string, newPassword: string): Promise<boolean> => {
    try {
        const response = await axios.put('/api/v1/user/password', { currentPassword, newPassword });
        if (response.status === 200 && response.data.success) {
            return true;
        }
    } catch (error) {
        console.error("비밀번호 변경 실패:", error);
    }
    return false;
};

/** 탈퇴 (백엔드에 없는 API) */
export const withdrawUser = async (): Promise<boolean> => {
    try {
        const response = await axios.delete('/api/v1/user/me');
        if (response.status === 200 && response.data.success) {
            return true;
        }
    } catch (error) {
        console.error("회원 탈퇴 실패:", error);
    }
    return false;
};

/** 로그아웃 */
export const logout = async (): Promise<boolean> => {
    try {
        const response = await axios.get('/api/v1/auth/logout');
        if (response.status === 200 && response.data.success) {
            return true;
        }
    } catch (error) {
        console.error("로그아웃 실패:", error);
    }
    return false;
};
