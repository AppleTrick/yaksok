/**
 * 기능: 사진 분석
 * 하는 일: 정사각형 사진 틀
 */
"use client";

import React from 'react';

interface RatioBoxProps {
    children: React.ReactNode;
    overlay?: React.ReactNode;
    className?: string;
}

/** 정사각형 틀 */
export default function RatioBox({ children, overlay, className = "" }: RatioBoxProps) {
    return (
        <div className={`camera-ratio-box ${className}`}>
            {children}
            {overlay && <div className="absolute inset-0 z-10">{overlay}</div>}
        </div>
    );
}
