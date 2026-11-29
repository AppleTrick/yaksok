/**
 * 기능: 화면 공통
 * 하는 일: 화면 폭을 모바일 틀로 맞추고 아래 탭을 붙인다
 */
"use client";

import React from 'react';

interface AppContainerProps {
  children: React.ReactNode;
}

/** 모바일 틀 */
export default function AppContainer({ children }: AppContainerProps) {
  // Full screen pages (optional logic, if we want camera to really be full screen even on desktop)
  // For now, consistent app simulator everywhere feels better.
  
  return (
    <div className="app-wrapper">
      <div className="app-content">
        {children}
      </div>
    </div>
  );
}
