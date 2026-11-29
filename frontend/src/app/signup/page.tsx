/**
 * 기능: 회원가입
 * 하는 일: /signup 화면. 입력을 받아 POST /api/v1/auth/signup 으로 가입시킨다
 * 연결: features/signup/components/SignupForm, 백엔드 AuthController
 * 주의: 나이대는 '60대+'까지만 바꾼다 (백엔드에는 70대 이상 값이 있다)
 */
'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import axios from 'axios';
import SignupForm from '@/features/signup/components/SignupForm';

/** 회원가입 화면 */
export default function SignupPage() {
    const [isLoading, setIsLoading] = useState(false);

    const router = useRouter();

    /** 나이대를 서버 값으로 바꿔 가입을 요청한다 */
    const handleSignup = async (data: any) => {
        setIsLoading(true);
        try {
            const ageGroupMap: { [key: string]: string } = {
                '10대': 'TEN',
                '20대': 'TWENTY',
                '30대': 'THIRTY',
                '40대': 'FORTY',
                '50대': 'FIFTY',
                '60대+': 'SIXTY'
            };

            const requestData = {
                ...data,
                ageGroup: ageGroupMap[data.ageGroup] || data.ageGroup
            };

            const response = await axios.post('/api/v1/auth/signup', requestData);
            const result = response.data;

            if (result.success) {
                console.log('회원가입 성공:', result.data);
                alert('회원가입이 완료되었습니다. 로그인 페이지로 이동합니다.');
                router.push('/login');
            } else {
                throw new Error(result.error?.message || '회원가입 실패');
            }
        } catch (error: any) {
            console.error('회원가입 에러:', error);
            const message = error.response?.data?.error?.message || '회원가입 중 오류가 발생했습니다.';
            alert(message);
        } finally {
            setIsLoading(false);
        }
    };

    return <SignupForm onSubmit={handleSignup} isLoading={isLoading} />;
}
