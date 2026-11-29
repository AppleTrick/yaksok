/**
 * 기능: 화면 공통
 * 하는 일: 밝은·어두운 모드를 기억하고 나눠 준다
 * 연결: AstryxRoot, MyPageScreen(바꾸는 버튼)
 */
"use client";

import React, { createContext, useContext, useEffect, useState } from 'react';

type Theme = 'light' | 'dark';

interface ThemeContextType {
    theme: Theme;
    toggleTheme: () => void;
    setTheme: (theme: Theme) => void;
}

const ThemeContext = createContext<ThemeContextType | undefined>(undefined);

/** 모드 상태를 화면 전체에 나눠 준다 */
export function ThemeProvider({ children }: { children: React.ReactNode }) {
    const [theme, setThemeState] = useState<Theme>('light');

    useEffect(() => {
        // Initialize theme
        const savedTheme = localStorage.getItem('theme') as Theme | null;
        if (savedTheme) {
            setThemeState(savedTheme);
            document.documentElement.setAttribute('data-theme', savedTheme);
        } else {
            const systemPrefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
            const initialTheme = systemPrefersDark ? 'dark' : 'light';
            setThemeState(initialTheme);
            document.documentElement.setAttribute('data-theme', initialTheme);
        }
    }, []);

    /** 모드를 정하고 기억한다 */
    const setTheme = (newTheme: Theme) => {
        setThemeState(newTheme);
        localStorage.setItem('theme', newTheme);
        document.documentElement.setAttribute('data-theme', newTheme);
    };

    /** 밝은·어두운 모드를 바꾼다 */
    const toggleTheme = () => {
        const newTheme = theme === 'light' ? 'dark' : 'light';
        setTheme(newTheme);
    };

    // Eliminate flash of unstyled theme on initial load by rendering only after mount
    // Or render children anyway but with default light theme potentially causing hydration mismatch if not handled carefully.
    // In this simple case, we render children to avoid blocking UI, effect handles the attribute update.

    return (
        <ThemeContext.Provider value={{ theme, toggleTheme, setTheme }}>
            {children}
        </ThemeContext.Provider>
    );
}

/** 지금 모드를 읽는 훅 */
export function useTheme() {
    const context = useContext(ThemeContext);
    if (context === undefined) {
        throw new Error('useTheme must be used within a ThemeProvider');
    }
    return context;
}
