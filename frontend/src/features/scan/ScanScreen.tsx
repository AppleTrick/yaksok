/**
 * 기능: 사진 분석
 * 하는 일: 사진을 분석 서버에 보내고, 찾은 제품마다 후보를 고르거나 찾아보게 한 뒤 리포트로 넘긴다
 * 연결: scan/types(analyze, lookup), ScanStage, 백엔드 /api/v1/analyze, /api/v1/products/lookup
 * 주의: 이 기능의 대표 화면. 후보가 없으면 DB, 식약처, 웹 순서로 찾아본다. 웹에서 찾은 정보는 그렇다고 표시한다
 */
'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { Theme } from '@astryxdesign/core/theme';
import { HStack } from '@astryxdesign/core/HStack';
import { VStack } from '@astryxdesign/core/VStack';
import { Text } from '@astryxdesign/core/Text';
import { Card } from '@astryxdesign/core/Card';
import { Button } from '@astryxdesign/core/Button';
import { IconButton } from '@astryxdesign/core/IconButton';
import { Banner } from '@astryxdesign/core/Banner';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { TextInput } from '@astryxdesign/core/TextInput';
import { themes, defaultThemeSlug } from '@/astryx-themes';
import { ArrowRight, Check, CircleHelp, ClipboardList, RotateCcw, ScanLine, ScanText, Search, Sparkles, X } from 'lucide-react';
import ScanStage, { COLORS, Phase, usePhases } from './ScanStage';
import { Candidate, Found, LookupResult, ReportItem, ScanError, ScanResult, analyze, guessQuery, lookup } from './types';
import './scan.css';

const STEPS: { key: string; label: string; icon: React.ReactNode; phases: Phase[] }[] = [
    { key: 'detect', label: '병 찾기', icon: <ScanLine size={16} />, phases: ['detect', 'read', 'done'] },
    { key: 'ocr', label: '글자 읽기', icon: <ScanText size={16} />, phases: ['read', 'done'] },
    { key: 'match', label: '제품 찾기', icon: <Search size={16} />, phases: ['done'] },
];

/** 밀리초를 "1.23초"로 */
const sec = (ms: number) => `${(ms / 1000).toFixed(2)}초`;

/** 예전 AI 결과이거나 서버가 유력하다고 본 제품은 미리 골라 둔다 */
const initialPick = (p: Found): string | null =>
    p.candidates.length === 1 && p.candidates[0].score === null ? p.candidates[0].name : p.name;

/**
 * 사진 확인 → AI 분석 → 분석 결과 (예전 흐름의 2·3단계).
 * 확실하지 않은 제품만 후보에서 고르게 하고, 고른 것을 리포트로 넘긴다. 등록은 리포트에서 한다.
 */
export default function ScanScreen({ src, onRetake, onReport }: {
    src: string; onRetake: () => void; onReport: (items: ReportItem[]) => void;
}) {
    const router = useRouter();
    const [result, setResult] = useState<ScanResult | null>(null);
    const [analyzing, setAnalyzing] = useState(false);
    const [error, setError] = useState('');
    const [wait, setWait] = useState(0);
    const [selected, setSelected] = useState(0);
    const [picks, setPicks] = useState<(string | null)[]>([]);
    const phase = usePhases(result, analyzing);
    const found = result?.products[selected];

    useEffect(() => {
        if (wait <= 0) return;
        const t = setTimeout(() => setWait((w) => w - 1), 1000);
        return () => clearTimeout(t);
    }, [wait]);

    /** 분석을 시작한다 */
    const start = async () => {
        setError('');
        setAnalyzing(true);
        try {
            const r = await analyze(await (await fetch(src)).blob());
            setResult(r);
            setPicks(r.products.map(initialPick));
        } catch (e) {
            setError(e instanceof ScanError ? e.message : '분석하지 못했어요.');
            if (e instanceof ScanError) setWait(e.retryAfter);
        } finally {
            setAnalyzing(false);
        }
    };

    const items: ReportItem[] = (result?.products ?? []).flatMap((p, i) => {
        const c = p.candidates.find((x) => x.name === picks[i]);
        return c ? [{ productId: c.productId, name: c.name, ingredients: c.ingredients, intakeMethod: c.intakeMethod ?? null, source: c.source ?? null, sourceUrl: c.sourceUrl ?? null, intakeTime: p.intakeTime, intakeCategory: p.intakeCategory }] : [];
    });
    const title = analyzing ? 'AI 분석' : !result ? '사진 확인' : phase === 'done' ? '분석 결과' : 'AI 분석';

    return (
        // 카메라·스캔은 항상 어두운 화면이다: 이 화면에만 어두운 Astryx 테마를 겹쳐 씌운다
        <Theme theme={themes[defaultThemeSlug]} mode="dark">
        <div className="sc-page">
            <header className="sc-top">
                <IconButton variant="ghost" label="닫기" icon={<X size={22} />} onClick={onRetake} />
                {phase === 'done' && result ? <span className="sc-ai">✦ AI 분석 완료 · {sec(result.totalMs)}</span> : <strong>{title}</strong>}
                <span />
            </header>

            <ScanStage src={src} phase={phase} result={result} selected={selected} onSelect={setSelected} />

            {(analyzing || result) && (
                <ol className="sc-steps">
                    {STEPS.map((s) => {
                        const on = s.phases.includes(phase);
                        return (
                            <li key={s.key} className={on ? 'on' : analyzing ? 'wait' : ''}>
                                {s.icon}<span>{s.label}</span>
                                <b>{!on || !result ? '–' : s.key in result.timings ? sec(result.timings[s.key]) : '완료'}</b>
                            </li>
                        );
                    })}
                </ol>
            )}

            {error && <div className="sc-pad"><Banner status="error" title={error} description={wait > 0 ? `${wait}초 뒤에 다시 시도할 수 있어요` : undefined} /></div>}

            {!result && (
                <>
                    {!analyzing && <p className="sc-guide">이 사진으로 분석할까요? 제품 이름이 잘 보여야 정확해요.</p>}
                    <HStack className="sc-actions" gap={2}>
                        <Button size="lg" width="100%" icon={<RotateCcw size={18} />} label="다시 찍기" onClick={onRetake} isDisabled={analyzing} />
                        <Button variant="primary" size="lg" width="100%" icon={<Sparkles size={18} />} label="분석 시작" onClick={start} isLoading={analyzing} isDisabled={wait > 0} />
                    </HStack>
                </>
            )}

            {phase === 'done' && result && (
                // 결과 확인은 아래에서 올라오는 밝은 시트 (엄지로 고른다)
                <Theme theme={themes[defaultThemeSlug]} mode="light">
                <section className="sc-result">
                    {result.products.length === 0 ? (
                        <EmptyState isCompact icon={<CircleHelp size={28} />} title="영양제 병이나 상자를 찾지 못했어요" description="알약만으로는 제품을 알 수 없어요. 이름이 보이는 병 앞면을 찍어 주세요." />
                    ) : (
                        <>
                            <Summary result={result} items={items} />
                            {result.products.length > 1 && (
                                <div className="sc-tabs" role="tablist">
                                    {result.products.map((_, i) => (
                                        <button key={i} role="tab" aria-selected={i === selected} onClick={() => setSelected(i)}>
                                            <i style={{ background: COLORS[i % COLORS.length] }} />{i + 1}번{picks[i] && <Check size={14} />}
                                        </button>
                                    ))}
                                </div>
                            )}
                            {found && (
                                <Picker key={selected} found={found} candidates={found.candidates} sure={found.name} legacy={result.legacy} picked={picks[selected]}
                                    onPick={(name) => setPicks((v) => v.map((x, i) => (i === selected ? name : x)))}
                                    onFound={(c) => {
                                        // 찾은 제품을 이 상자의 후보 맨 앞에 넣고 바로 고른다
                                        setResult((r) => r && { ...r, products: r.products.map((p, i) => (i === selected
                                            ? { ...p, candidates: [c, ...p.candidates.filter((x) => x.name !== c.name)] } : p)) });
                                        setPicks((v) => v.map((x, i) => (i === selected ? c.name : x)));
                                    }}
                                    onNotListed={() => router.push(`/my-supplements/label?scanned=${encodeURIComponent(found.name ?? found.candidates[0]?.name ?? '')}`)} />
                            )}
                        </>
                    )}
                    <HStack className="sc-actions" gap={2}>
                        <Button size="lg" width="100%" icon={<RotateCcw size={18} />} label="다시 찍기" onClick={onRetake} />
                        <Button variant="primary" size="lg" width="100%" label={`리포트 보기${items.length > 0 ? ` (${items.length})` : ''}`}
                            endContent={<ArrowRight size={18} />} isDisabled={!items.length} onClick={() => onReport(items)} />
                    </HStack>
                </section>
                </Theme>
            )}
        </div>
        </Theme>
    );
}

/** 예전 결과 화면의 요약 (찾은 제품, 성분, 주의 성분) */
function Summary({ result, items }: { result: ScanResult; items: ReportItem[] }) {
    const ingredients = items.reduce((n, x) => n + x.ingredients.length, 0);
    const warnings = items.reduce((n, x) => n + x.ingredients.filter((g) => g.status === 'warning' || g.status === 'danger').length, 0);
    return (
        <>
            <HStack gap={2}>
                <SummaryStat value={result.products.length} label="찾은 제품" />
                <SummaryStat value={ingredients} label="확인된 성분" />
                <SummaryStat value={warnings || <Check size={20} />} label={warnings ? '주의 성분' : '주의 성분 없음'} warn={!!warnings} />
            </HStack>
            <p className="sc-summary">
                {result.legacy ? '' : `글자 ${result.products.reduce((n, p) => n + p.texts.length, 0)}줄을 읽었어요 · `}전체 {sec(result.totalMs)}
            </p>
        </>
    );
}

/** 요약 숫자 한 칸 */
function SummaryStat({ value, label, warn }: { value: React.ReactNode; label: string; warn?: boolean }) {
    return (
        <Card className={`sc-stat ${warn ? 'warn' : ''}`} padding={3}>
            <VStack gap={0.5} hAlign="center">
                <Text size="2xl" weight="bold" hasTabularNumbers color="inherit">{value}</Text>
                <Text size="sm" color="secondary" justify="center">{label}</Text>
            </VStack>
        </Card>
    );
}

/** 확실하지 않을 때만 사람이 고른다. 고르지 않은 제품은 리포트에 넣지 않는다. */
function Picker({ found, candidates, sure, legacy, picked, onPick, onNotListed, onFound }: {
    found: Found; candidates: Candidate[]; sure: string | null; legacy: boolean; picked: string | null; onPick: (name: string | null) => void;
    onNotListed: () => void; onFound: (c: Candidate) => void;
}) {
    // DB(식약처 데이터)에 없는 제품: 포장 뒷면 성분표를 찍어 내 영양제로 등록한다
    const notListed = <Button variant="secondary" width="100%" icon={<ClipboardList size={18} />} label="목록에 없어요 · 성분표로 등록" onClick={onNotListed} />;
    if (!candidates.length) {
        return (
            <>
                <EmptyState isCompact icon={<CircleHelp size={28} />} title="제품 목록에서 바로 찾지 못했어요" description="식약처와 인터넷에서 찾아볼게요." />
                <LookupPanel found={found} auto onFound={onFound} />
                {notListed}
            </>
        );
    }
    return (
        <>
            <p className="sc-ask">{candidates.length === 1 ? '이 제품이 맞나요?' : '어느 제품인가요?'}</p>
            <ul className="sc-cands">
                {candidates.map((x) => (
                    <li key={x.name}>
                        <button aria-pressed={picked === x.name} onClick={() => onPick(picked === x.name ? null : x.name)}>
                            <span className="sc-radio">{picked === x.name && <Check size={14} />}</span>
                            <span className="sc-cand-name">{x.name}{sure === x.name && <em>✦ AI 유력 후보</em>}</span>
                            {x.score !== null && <span className="sc-score"><small>일치</small>{Math.round(x.score * 100)}%</span>}
                        </button>
                    </li>
                ))}
            </ul>
            <p className="sc-hint">
                {legacy ? '성분은 AI가 추정한 값일 수 있어요. ' : '숫자는 사진의 글자와 겹치는 정도예요. '}
                포장의 이름과 함량을 꼭 비교해 주세요. 다시 누르면 선택이 풀려요.
            </p>
            {!picked && <LookupPanel found={found} onFound={onFound} />}
            {!picked && notListed}
        </>
    );
}

const SOURCE_LABEL: Record<string, string> = { DB: '제품 목록', MFDS_API: '식약처', WEB: '인터넷 검색' };

/**
 * 목록에 없는 제품 찾기: 우리 DB → 식약처 실시간 조회 → 인터넷 검색.
 * 사진에서 크게 쓰인 글자로 이름을 짐작해 채워 두고, 사용자는 고치거나 그대로 찾는다.
 */
function LookupPanel({ found, auto = false, onFound }: { found: Found; auto?: boolean; onFound: (c: Candidate) => void }) {
    const [query, setQuery] = useState(() => guessQuery(found));
    // 자동으로 찾을 때는 처음부터 "찾는 중"으로 시작한다
    const [busy, setBusy] = useState(() => auto && guessQuery(found).trim().length >= 2);
    const [out, setOut] = useState<LookupResult | null>(null);
    const [error, setError] = useState('');

    /** 검색어로 제품을 찾아본다 */
    const fetchResult = (q: string) => lookup(q.trim())
        .then((r) => setOut(r))
        .catch((e) => setError(e instanceof ScanError ? e.message : '찾지 못했어요.'))
        .finally(() => setBusy(false));

    /** 두 글자 이상이면 찾아본다 */
    const run = (q: string) => {
        if (q.trim().length < 2) return;
        setBusy(true);
        setError('');
        fetchResult(q);
    };

    useEffect(() => {
        // 처음 한 번만 자동으로 찾는다 (상태는 응답이 온 뒤에만 바꾼다)
        if (busy) fetchResult(query);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    return (
        <VStack gap={2} className="sc-lookup">
            <HStack gap={2} vAlign="end">
                <TextInput label="제품 이름으로 찾기" value={query} onChange={setQuery} placeholder="포장에 적힌 이름" width="100%" />
                <IconButton variant="primary" size="lg" icon={<Search size={20} />} label="찾기" isLoading={busy} isDisabled={query.trim().length < 2} onClick={() => run(query)} />
            </HStack>
            {busy && <Text size="sm" color="secondary">식약처와 인터넷에서 찾고 있어요…</Text>}
            {error && <Banner status="error" title={error} />}
            {out && out.source === 'NONE' && <Text size="sm" color="secondary">식약처와 인터넷에서도 찾지 못했어요. 이름을 고쳐 다시 찾거나, 성분표로 직접 등록할 수 있어요.</Text>}
            {out && out.products.length > 0 && (
                <>
                    {out.notice && <Banner status={out.source === 'WEB' ? 'warning' : 'info'} title={out.notice} />}
                    <ul className="sc-cands">
                        {out.products.map((c) => (
                            <li key={c.name}>
                                <button onClick={() => onFound(c)}>
                                    <span className="sc-cand-name">{c.name}
                                        <em>{SOURCE_LABEL[out.source] ?? ''}{c.manufacturer ? ` · ${c.manufacturer}` : ''} · 성분 {c.ingredients.length}개</em>
                                    </span>
                                    <span className="sc-score"><small>이 제품</small><ArrowRight size={16} /></span>
                                </button>
                            </li>
                        ))}
                    </ul>
                    {out.source === 'WEB' && out.products[0]?.sourceUrl && (
                        <Text size="sm" color="secondary">출처: <a href={out.products[0].sourceUrl} target="_blank" rel="noreferrer">{new URL(out.products[0].sourceUrl).hostname}</a></Text>
                    )}
                </>
            )}
        </VStack>
    );
}
