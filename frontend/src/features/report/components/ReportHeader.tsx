/**
 * 기능: 영양제 리포트 (예전)
 * 하는 일: 리포트 머리
 * 주의: 어디서도 쓰지 않는다
 */
"use client";

import { ArrowLeft } from 'lucide-react';

interface ReportHeaderProps {
    onBack: () => void;
    title: string;
    subtitle?: string;
}

/** 리포트 머리 */
export default function ReportHeader({ onBack, title, subtitle }: ReportHeaderProps) {
    return (
        <header className="report-header">
            <button className="report-back-btn" onClick={onBack} aria-label="Go back">
                <ArrowLeft size={20} />
            </button>
            <div className="report-title-section">
                <h1 className="report-title">{title}</h1>
                {subtitle && <p className="report-subtitle">{subtitle}</p>}
            </div>
            <div style={{ width: 40 }} /> {/* Spacer for symmetry */}
        </header>
    );
}
