/**
 * 기능: 로그인
 * 하는 일: /login 화면. 카카오 코드를 읽으려고 Suspense 안에 로그인 화면을 둔다
 * 연결: features/login
 */
import { Suspense } from 'react';
import LoginFeature from '@/features/login';

/** 로그인 화면 */
export default function LoginPage() {
    return (
        <Suspense fallback={null}>
            <LoginFeature />
        </Suspense>
    );
}
