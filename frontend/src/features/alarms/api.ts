/**
 * 기능: 복용 알림
 * 하는 일: 알림 화면이 부르는 API와 요일·시간 글자 다루기
 * 연결: /api/v1/notification/*
 */
import axios from '@/lib/axios';

export type AlarmCategory = 'BEFOREMEAL' | 'AFTERMEAL' | 'BEFORESLEEP';

export interface Alarm {
    id: number;
    userProductId: number;
    nickname: string;
    intakeTime: string | null; // "HH:mm:ss"
    enabled: boolean;
    intaken: boolean;
    category: AlarmCategory;
    daysOfWeek: string | null; // "1,3,5" (1=월), 비어 있으면 매일
}

export interface QuietHours {
    quietStart: string;
    quietEnd: string;
    enabled: boolean;
}

const BASE = '/api/v1/notification';

export const CATEGORY_LABEL: Record<AlarmCategory, string> = {
    BEFOREMEAL: '식전',
    AFTERMEAL: '식후',
    BEFORESLEEP: '자기 전',
};

export const DAY_LABELS = ['월', '화', '수', '목', '금', '토', '일'];

/** "1,3,5"를 요일 숫자 배열로 (없으면 매일) */
export const parseDays = (v: string | null): number[] => (v ? v.split(',').map(Number) : [1, 2, 3, 4, 5, 6, 7]);

/** 요일 배열을 "매일", "평일" 같은 말로 */
export const describeDays = (days: number[]): string => {
    const sorted = [...days].sort();
    const key = sorted.join('');
    if (key === '1234567') return '매일';
    if (key === '12345') return '평일';
    if (key === '67') return '주말';
    return sorted.map((d) => DAY_LABELS[d - 1]).join('·');
};

/** 오늘 울리는 알림인지 */
export const runsToday = (alarm: Alarm, now: Date): boolean => parseDays(alarm.daysOfWeek).includes(now.getDay() || 7);

/** "09:00"을 "오전 9:00"으로 */
export const formatTime = (time: string): string => {
    const [h, m] = time.split(':').map(Number);
    return `${h < 12 ? '오전' : '오후'} ${h % 12 || 12}:${String(m).padStart(2, '0')}`;
};

/** 내 알림 목록 */
export const fetchAlarms = async (): Promise<Alarm[]> => (await axios.get(`${BASE}/info`)).data.data.notifications ?? [];

/** 알림 켜고 끄기 */
export const toggleAlarm = (notificationId: number) => axios.put(`${BASE}/enable/toggle`, { notificationId });

/** 알림 시간·끼니·요일 저장 */
export const saveAlarm = (alarm: Alarm, time: string, category: AlarmCategory, days: number[]) =>
    axios.put(`${BASE}/edit`, {
        notificationId: alarm.id,
        userProductId: alarm.userProductId,
        intakeTime: `${time.slice(0, 5)}:00`,
        category,
        daysOfWeek: days,
    });

/** 알림 삭제 */
export const deleteAlarm = (notificationId: number) => axios.delete(`${BASE}/delete`, { params: { notificationId } });

/** 방해금지 시간 읽기 */
export const fetchQuietHours = async (): Promise<QuietHours> => (await axios.get(`${BASE}/setting`)).data.data;

/** 방해금지 시간 저장 */
export const saveQuietHours = (q: QuietHours) => axios.put(`${BASE}/setting`, { notificationId: 0, ...q });
