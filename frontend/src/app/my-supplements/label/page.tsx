import { Suspense } from 'react';
import LabelRegisterScreen from '@/features/label/LabelRegisterScreen';

export default function LabelRegisterPage() {
    // 검색어(useSearchParams)를 읽는 화면은 Suspense 안에 둔다 (Next.js 빌드 규칙)
    return (
        <Suspense>
            <LabelRegisterScreen />
        </Suspense>
    );
}
