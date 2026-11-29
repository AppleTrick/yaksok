/**
 * 기능: 영양제 리포트
 * 하는 일: 분석 화면에서 고른 제품을 리포트 화면에 넘긴다
 * 연결: app/camera/page(넣기), app/report/page(읽기)
 * 주의: 새로 고침하면 사라진다
 */
"use client";

import { createContext, useCallback, useContext, useState, ReactNode } from 'react';
import type { ReportItem } from '@/features/scan/types';

/** 분석 결과에서 사용자가 고른 제품들. 리포트 화면이 이것으로 등록까지 한다. */
interface ReportData {
    items: ReportItem[];
    capturedImage: string | null;
}

interface ReportContextType {
    reportData: ReportData;
    setReportData: (data: ReportData) => void;
    clearReportData: () => void;
}

const EMPTY: ReportData = { items: [], capturedImage: null };
const ReportContext = createContext<ReportContextType | undefined>(undefined);

/** 고른 제품 상태를 나눠 준다 */
export function ReportProvider({ children }: { children: ReactNode }) {
    const [reportData, setReportData] = useState<ReportData>(EMPTY);
    /** 고른 제품을 비운다 */
    const clearReportData = useCallback(() => setReportData(EMPTY), []);
    return (
        <ReportContext.Provider value={{ reportData, setReportData, clearReportData }}>
            {children}
        </ReportContext.Provider>
    );
}

/** 고른 제품을 읽는 훅 */
export function useReportContext() {
    const context = useContext(ReportContext);
    if (!context) throw new Error('useReportContext must be used within a ReportProvider');
    return context;
}
