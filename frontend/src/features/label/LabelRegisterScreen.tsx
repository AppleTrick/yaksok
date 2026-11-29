/**
 * 기능: 성분표 등록
 * 하는 일: DB에 없는 영양제를 성분표 사진으로 읽어 성분과 양을 고친 뒤 등록한다
 * 연결: features/label/api, 백엔드 LabelController·ProductController(/user/custom)
 * 주의: 이 기능의 대표 화면. 읽은 값은 사람이 확인해야 한다
 */
'use client';

import { useEffect, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { VStack } from '@astryxdesign/core/VStack';
import { HStack } from '@astryxdesign/core/HStack';
import { Card } from '@astryxdesign/core/Card';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { Banner } from '@astryxdesign/core/Banner';
import { Button } from '@astryxdesign/core/Button';
import { IconButton } from '@astryxdesign/core/IconButton';
import { FileInput } from '@astryxdesign/core/FileInput';
import { NumberInput } from '@astryxdesign/core/NumberInput';
import { TextInput } from '@astryxdesign/core/TextInput';
import { TimeInput, type ISOTimeString } from '@astryxdesign/core/TimeInput';
import { SegmentedControl, SegmentedControlItem } from '@astryxdesign/core/SegmentedControl';
import { List, ListItem } from '@astryxdesign/core/List';
import { Trash2 } from 'lucide-react';
import SubPageHeader from '@/components/SubPageHeader';
import { LabelError, LabelItem, LabelResult, readLabel, registerCustom } from './api';
import '@/features/page.css';
import './label.css';

type Category = 'BEFOREMEAL' | 'AFTERMEAL' | 'BEFORESLEEP';
const CATEGORIES: { value: Category; label: string }[] = [
    { value: 'BEFOREMEAL', label: '식전' },
    { value: 'AFTERMEAL', label: '식후' },
    { value: 'BEFORESLEEP', label: '자기 전' },
];

/** 양을 보기 좋게 */
const fmt = (n: number) => n.toLocaleString('ko-KR', { maximumFractionDigits: 3 });

/**
 * DB(식약처 데이터)에 없는 영양제를 성분표로 등록한다.
 * 성분표 사진 → AI 서버가 글자를 읽고 → 백엔드가 성분 사전과 맞춘다 → 사람이 숫자를 확인 → 내 영양제로만 저장.
 * AI가 함량을 지어내지 않는다: 라벨에 적힌 숫자만 쓰고, 사전에 없는 줄은 넣지 않고 보여 준다.
 */
export default function LabelRegisterScreen() {
    const router = useRouter();
    const params = useSearchParams();
    const scanned = params.get('scanned') ?? '';
    const [name, setName] = useState(params.get('name') ?? scanned);
    const [photo, setPhoto] = useState<File | null>(null);
    const [reading, setReading] = useState(false);
    const [result, setResult] = useState<LabelResult | null>(null);
    const [items, setItems] = useState<LabelItem[]>([]);
    const [error, setError] = useState('');
    const [wait, setWait] = useState(0);
    const [category, setCategory] = useState<Category>('AFTERMEAL');
    const [time, setTime] = useState('08:00');
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        if (wait <= 0) return;
        const t = setTimeout(() => setWait((w) => w - 1), 1000);
        return () => clearTimeout(t);
    }, [wait]);

    /** 사진을 보내 성분표를 읽는다 */
    const read = async (file: File | null) => {
        setPhoto(file);
        if (!file) return;
        setError('');
        setReading(true);
        try {
            const r = await readLabel(file);
            setResult(r);
            setItems(r.items);
        } catch (e) {
            setError(e instanceof LabelError ? e.message : '성분표를 읽지 못했어요.');
            if (e instanceof LabelError) setWait(e.retryAfter);
        } finally {
            setReading(false);
        }
    };

    /** 이름·성분을 확인하고 등록한다 */
    const save = async () => {
        setError('');
        setSaving(true);
        try {
            await registerCustom({
                nickname: name.trim(),
                scannedName: scanned || undefined,
                dailyDose: 1,   // 성분표 숫자는 "1일 섭취량당"이라 그대로 하루 양으로 센다
                category,
                time: `${time}:00`,
                ingredients: items.map((x) => ({ ingredientId: x.ingredientId, amount: x.amount, source: 'LABEL' as const })),
            });
            router.push('/my-supplements');
        } catch (e) {
            setError(e instanceof LabelError ? e.message : '등록하지 못했어요.');
        } finally {
            setSaving(false);
        }
    };

    /** 성분 양을 고친다 */
    const setAmount = (id: number, amount: number) => setItems((v) => v.map((x) => (x.ingredientId === id ? { ...x, amount } : x)));
    /** 성분 한 줄을 뺀다 */
    const remove = (id: number) => setItems((v) => v.filter((x) => x.ingredientId !== id));

    return (
        <VStack className="pg lg-page" gap={4}>
            <SubPageHeader title="성분표로 등록" />
            <Text color="secondary">
                목록에 없는 영양제는 포장 뒷면의 <Text as="span" weight="bold" color="inherit">영양·기능정보</Text> 표를 찍어 성분을 넣을 수 있어요.
                넣은 성분은 과다 섭취 계산에 들어가요. 성분표의 “1일 섭취량당” 숫자를 그대로 하루 양으로 계산해요.
            </Text>

            <Card padding={4}>
                <VStack gap={3}>
                    <Heading level={2}>1. 성분표 사진</Heading>
                    <FileInput label="성분표 사진" isLabelHidden accept="image/jpeg,image/png,image/webp" maxSize={10 * 1024 * 1024}
                        placeholder="사진 찍기 또는 고르기" value={photo} onChange={(f) => read(Array.isArray(f) ? f[0] ?? null : f)}
                        isLoading={reading} isDisabled={wait > 0} width="100%" />
                    {reading && <Text size="sm" color="secondary">AI가 성분표 글자를 읽고 있어요…</Text>}
                    {error && <Banner status="error" title={error} description={wait > 0 ? `${wait}초 뒤에 다시 시도할 수 있어요` : undefined} />}
                </VStack>
            </Card>

            {result && (
                <Card padding={4}>
                    <VStack gap={3}>
                        <Heading level={2}>2. 성분 확인</Heading>
                        {items.length > 0 ? (
                            <Banner status="info" title={`성분 ${items.length}개를 읽었어요`}
                                description="AI가 읽은 숫자예요. 포장에 적힌 값과 같은지 꼭 확인해 주세요." />
                        ) : (
                            <Banner status="warning" title="아는 성분을 찾지 못했어요"
                                description="표 전체가 밝고 반듯하게 나오게 다시 찍어 주세요. 성분 없이 등록할 수도 있어요." />
                        )}
                        {items.length > 0 && (
                            <List hasDividers edge="flush">
                                {items.map((x) => {
                                    const over = x.maxAmount !== null && x.amount > x.maxAmount;
                                    return (
                                        <ListItem key={x.ingredientId} label={x.name} align="first-line"
                                            description={
                                                // 좁은 화면에서도 이름이 잘리지 않게 입력칸은 이름 아래 한 줄을 다 쓴다
                                                <VStack gap={1}>
                                                    <HStack gap={2} vAlign="center">
                                                        <NumberInput label={`${x.name} 함량 (${x.unit})`} isLabelHidden min={0} step={null}
                                                            value={x.amount} onChange={(v) => setAmount(x.ingredientId, v)} />
                                                        <Text color="secondary">{x.unit}</Text>
                                                    </HStack>
                                                    <Text size="sm" color="secondary">라벨: {x.line}</Text>
                                                    {x.maxAmount !== null && (
                                                        <Text size="sm" color={over ? 'inherit' : 'secondary'} className={over ? 'lb-over' : undefined}>
                                                            식약처 권장 범위 {fmt(x.maxAmount)}{x.unit}까지{over ? ' · 이 제품만으로 넘어요' : ''}
                                                        </Text>
                                                    )}
                                                </VStack>
                                            }
                                            endContent={
                                                <IconButton variant="ghost" label={`${x.name} 빼기`} icon={<Trash2 size={18} />} onClick={() => remove(x.ingredientId)} />
                                            } />
                                    );
                                })}
                            </List>
                        )}
                        {result.unmatched.length > 0 && (
                            <VStack gap={1}>
                                <Text size="sm" weight="bold">성분 사전에 없어 넣지 않은 줄</Text>
                                {result.unmatched.map((l) => <Text key={l} size="sm" color="secondary">{l}</Text>)}
                                <Text size="sm" color="secondary">추측해서 넣지 않아요. 이 성분은 과다 섭취 계산에서 빠져요.</Text>
                            </VStack>
                        )}
                    </VStack>
                </Card>
            )}

            <Card padding={4}>
                <VStack gap={4}>
                    <Heading level={2}>{result ? '3' : '2'}. 이름과 복용 시간</Heading>
                    <TextInput label="영양제 이름" placeholder="포장에 적힌 이름" value={name} onChange={setName} size="lg" />
                    <SegmentedControl label="복용 시점" layout="fill" value={category} onChange={(v) => setCategory(v as Category)}>
                        {CATEGORIES.map((c) => <SegmentedControlItem key={c.value} value={c.value} label={c.label} />)}
                    </SegmentedControl>
                    <TimeInput label="알림 시간" value={time as ISOTimeString} onChange={(v) => v && setTime(v.slice(0, 5))} />
                </VStack>
            </Card>

            <Button variant="primary" size="lg" width="100%" isLoading={saving} isDisabled={!name.trim() || reading}
                label={items.length ? `성분 ${items.length}개와 함께 등록` : '성분 없이 등록'} onClick={save} />
        </VStack>
    );
}
