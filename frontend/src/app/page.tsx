/**
 * 기능: 홈
 * 하는 일: / 화면. 인사, 지금 먹을 영양제, 오늘 일정을 보여 주고 먹음 표시를 한다
 * 연결: ScheduleContext, features/home/components/*, services/useUserInfo
 */
"use client";

import { useState, useEffect } from "react";
import HomeHeader from "@/features/home/components/HomeHeader";
import NowCard from "@/features/home/components/NowCard";
import TimelineSection from "@/features/home/components/TimelineSection";
import { useScheduleContext, isItemDue } from "@/features/notification/contexts/ScheduleContext";
import { VStack } from '@astryxdesign/core/VStack';
import '@/features/home/home.css';
import '@/features/page.css';

// 시간대별 인사말 유틸리티 함수
const getGreeting = (date: Date): string => {
  const hour = date.getHours();
  if (hour >= 5 && hour < 11) return "좋은 아침이에요,";
  if (hour >= 11 && hour < 17) return "좋은 오후예요,";
  if (hour >= 17 && hour < 22) return "오늘도 수고하셨어요,";
  return "편안한 밤 되세요,";
};

/** 홈 화면 */
export default function Home() {
  const [userName, setUserName] = useState("사용자");
  const [isLoading, setIsLoading] = useState(true);
  const { schedules, toggleItemTaken, refreshSchedules } = useScheduleContext();
  const [today, setToday] = useState<Date | null>(null);

  useEffect(() => {
    setToday(new Date());
    refreshSchedules();

    /** 사용자 이름과 오늘 일정을 다시 읽는다 */
    const loadData = async () => {
      setIsLoading(true);
      try {
        // 1. 로컬 스토리지에서 우선 로드 (빠른 초기 화면)
        const storedName = localStorage.getItem("userName");
        if (storedName) {
          setUserName(storedName);
          // 스토리지에 있으면 일단 로딩 해제, 백그라운드에서 최신화
          setIsLoading(false);
        }

        // 2. 최신 데이터 동기화
        const { fetchUserName } = await import('@/services/userService');
        const user = await fetchUserName();
        if (user) {
          setUserName(user.name);
          localStorage.setItem("userName", user.name);
        }
      } catch (error) {
        console.error("Failed to load user data", error);
      } finally {
        // 스토리지 데이터가 없었을 경우 여기서 로딩 해제
        setIsLoading(false);
      }
    };

    loadData();
  }, []);

  // Schedule Logic for Progress Card
  const allDueItems = today ? schedules.flatMap(s =>
    s.items.filter(item => isItemDue(item, today) && item.status !== 'stopped')
  ) : [];
  const totalMeds = allDueItems.length;
  const takenMeds = allDueItems.filter(i => i.isTaken).length;
  const greetingText = today ? getGreeting(today) : "반갑습니다,";

  return (
    <VStack className="pg" gap={5}>
      <HomeHeader userName={userName} greetingText={greetingText} isLoading={isLoading}
        dateText={today ? today.toLocaleDateString('ko-KR', { month: 'long', day: 'numeric', weekday: 'long' }) : ''} />
      {today && totalMeds > 0 && <NowCard today={today} schedules={schedules} total={totalMeds} taken={takenMeds} onToggleItem={toggleItemTaken} />}
      <TimelineSection today={today} schedules={schedules} onToggleItem={toggleItemTaken} />
    </VStack>
  );
}
