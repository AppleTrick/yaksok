/**
 * 기능: 내 영양제
 * 하는 일: 영양제 아이콘 모양 9가지와, 고르지 않았을 때 이름으로 모양을 짐작하는 규칙. 색은 하나로 둔다.
 * 연결: 백엔드 SupplementIcon(이름을 맞춘다), SupplementList, SupplementDetailModal, NowCard, 리포트
 * 주의: 모양을 더하면 백엔드 SupplementIcon에도 같은 이름을 더한다
 */
import { Bone, Candy, Droplet, Eye, Heart, Leaf, Pill, PillBottle, Tablets, type LucideIcon } from 'lucide-react';

export type IconKey = 'CAPSULE' | 'TABLET' | 'BOTTLE' | 'DROP' | 'GUMMY' | 'EYE' | 'BONE' | 'LEAF' | 'HEART';

export const SUPPLEMENT_ICONS: { key: IconKey; label: string; Icon: LucideIcon }[] = [
    { key: 'CAPSULE', label: '캡슐', Icon: Pill },
    { key: 'TABLET', label: '알약', Icon: Tablets },
    { key: 'BOTTLE', label: '병', Icon: PillBottle },
    { key: 'DROP', label: '물방울', Icon: Droplet },
    { key: 'GUMMY', label: '젤리', Icon: Candy },
    { key: 'EYE', label: '눈', Icon: Eye },
    { key: 'BONE', label: '뼈', Icon: Bone },
    { key: 'LEAF', label: '잎', Icon: Leaf },
    { key: 'HEART', label: '하트', Icon: Heart },
];

// 이름에 이 말이 있으면 이 모양으로 짐작한다. 앞에 있는 것이 먼저다.
// 여러 성분이 든 제품은 이름에 성분이 같이 적히므로("유산균 아연&비타민D", "멀티비타민 칼슘마그네슘")
// 먹는 모양(구미, 액상)과 제품 종류(유산균, 멀티)를 성분 이름(칼슘)보다 먼저 본다.
const GUESS: [RegExp, IconKey][] = [
    [/루테인|지아잔틴|아스타잔틴|빌베리/, 'EYE'],
    [/구미|젤리|gummy/i, 'GUMMY'],
    [/액상|시럽|드롭|앰플/, 'DROP'],
    [/유산균|프로바이오|락토|비피더스|식물|녹차|홍삼|밀크씨슬/, 'LEAF'],
    [/멀티|종합/, 'TABLET'],
    [/오메가|EPA|DHA|크릴|코큐텐|코엔자임|혈행/i, 'HEART'],
    [/칼슘|마그네슘|관절|글루코사민|MSM|뼈/i, 'BONE'],
];

/** 이름으로 모양을 짐작한다. 맞는 말이 없으면 캡슐 */
export function guessIcon(name?: string | null): IconKey {
    const n = name ?? '';
    return GUESS.find(([re]) => re.test(n))?.[1] ?? 'CAPSULE';
}

/** 고른 모양이 있으면 그것, 없으면 이름으로 짐작한 모양 */
export function iconKeyOf(icon: string | null | undefined, name?: string | null): IconKey {
    return SUPPLEMENT_ICONS.some((x) => x.key === icon) ? (icon as IconKey) : guessIcon(name);
}

/** 영양제 아이콘 하나 (색은 부모가 정한다) */
export function SupplementIcon({ icon, name, size = 24 }: { icon?: string | null; name?: string | null; size?: number }) {
    const key = iconKeyOf(icon, name);
    const { Icon } = SUPPLEMENT_ICONS.find((x) => x.key === key)!;
    return <Icon size={size} aria-hidden="true" />;
}
