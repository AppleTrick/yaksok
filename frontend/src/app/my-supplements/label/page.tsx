/**
 * 기능: 성분표 등록
 * 하는 일: /my-supplements/label 화면
 * 연결: features/label/LabelRegisterScreen
 */
import { Suspense } from 'react';
import LabelRegisterScreen from '@/features/label/LabelRegisterScreen';

/** 성분표 등록 화면 */
export default function LabelRegisterPage() {
    // 검색어(useSearchParams)를 읽는 화면은 Suspense 안에 둔다 (Next.js 빌드 규칙)
    return (
        <Suspense>
            <LabelRegisterScreen />
        </Suspense>
    );
}
