/**
 * 기능: 비밀번호 찾기
 * 하는 일: /find-password 화면. 이메일을 받으면 "보냈어요" 화면을 띄운다
 * 연결: features/find-password/components/FindPasswordForm, EmailSentMessage
 * 주의: 서버를 부르지 않는다. 1.5초 기다린 뒤 보낸 것처럼 보여 줄 뿐이다 (백엔드에 비밀번호 찾기 API가 없다)
 */
'use client';

import { useState } from 'react';
import FindPasswordForm from '@/features/find-password/components/FindPasswordForm';
import EmailSentMessage from '@/features/find-password/components/EmailSentMessage';
import '@/features/find-password/styles.css';

/** 비밀번호 찾기 화면 */
export default function FindPasswordPage() {
    const [email, setEmail] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const [isSent, setIsSent] = useState(false);

    /** 이메일을 받아 보낸 것처럼 화면만 바꾼다 (서버 호출 없음) */
    const handleFindPassword = (submittedEmail: string) => {
        setIsLoading(true);
        setEmail(submittedEmail);
        // Simulate find password API call
        setTimeout(() => {
            setIsLoading(false);
            setIsSent(true);
            console.log('Find password attempt', { email: submittedEmail });
        }, 1500);
    };

    if (isSent) {
        return <EmailSentMessage email={email} />;
    }

    return <FindPasswordForm onSubmit={handleFindPassword} isLoading={isLoading} />;
}
