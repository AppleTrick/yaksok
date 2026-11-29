/**
 * 기능: 사진 분석 (예전 화면)
 * 하는 일: 촬영 화면용 버튼
 * 주의: 예전 화면(ResultStep, ReviewStep)에서만 쓴다
 */
"use client";

import React from 'react';

interface ActionButtonProps {
    onClick: () => void;
    children: React.ReactNode;
    variant?: 'primary' | 'secondary' | 'outline';
    className?: string;
    disabled?: boolean;
}

/** 촬영 화면 버튼 */
export default function ActionButton({ onClick, children, variant = 'primary', className = "", disabled }: ActionButtonProps) {
    const variantClass = `cam-btn-${variant}`;

    return (
        <button
            onClick={onClick}
            className={`cam-btn-base ${variantClass} ${className}`}
            disabled={disabled}
        >
            {children}
        </button>
    );
}
