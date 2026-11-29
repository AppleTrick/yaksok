/**
 * 기능: 성분표 등록
 * 하는 일: 성분표 읽기와 직접 만든 제품 등록 API
 * 연결: POST /api/v1/analyze/label, POST /api/v1/products/user/custom
 */
// DB에 없는 영양제: 성분표 사진 읽기와 성분까지 넣는 등록

export interface LabelItem {
    ingredientId: number;
    name: string;
    amount: number;          // 성분의 기준 단위로 바꾼 값
    unit: string;
    line: string;            // 이 값이 나온 라벨 줄
    labelAmount: number;
    labelUnit: string;
    maxAmount: number | null;
}

export interface LabelResult {
    items: LabelItem[];
    unmatched: string[];     // 숫자는 있지만 성분 사전에 없는 줄 (넣지 않음)
    lines: string[];
}

export class LabelError extends Error {
    constructor(message: string, public retryAfter = 0) {
        super(message);
    }
}

/** 서버 오류 메시지를 꺼내 던진다 */
async function fail(res: Response, fallback: string): Promise<never> {
    const body = await res.json().catch(() => null);
    if (res.status === 401 || res.status === 403) throw new LabelError('로그인이 필요해요.');
    throw new LabelError(body?.error?.message ?? body?.message ?? fallback, Number(res.headers.get('Retry-After')) || 0);
}

/** 성분표 사진을 읽는다 */
export async function readLabel(file: Blob): Promise<LabelResult> {
    const form = new FormData();
    form.append('file', file, 'label.jpg');
    let res: Response;
    try {
        res = await fetch('/api/v1/analyze/label', { method: 'POST', credentials: 'include', body: form });
    } catch {
        throw new LabelError('인터넷 연결을 확인해 주세요.');
    }
    if (!res.ok) return fail(res, '성분표를 읽지 못했어요. 잠시 뒤 다시 시도해 주세요.');
    const body = await res.json();
    return body.data as LabelResult;
}

export interface CustomProductRequest {
    nickname: string;
    scannedName?: string;
    dailyDose: number;
    category: 'BEFOREMEAL' | 'AFTERMEAL' | 'BEFORESLEEP';
    time: string;                                   // HH:mm:ss
    ingredients: { ingredientId: number; amount: number; source: 'LABEL' | 'MANUAL' }[];
}

/** 직접 만든 제품을 등록하고 번호를 받는다 */
export async function registerCustom(req: CustomProductRequest): Promise<number> {
    const res = await fetch('/api/v1/products/user/custom', {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(req),
    });
    if (!res.ok) {
        const body = await res.clone().json().catch(() => null);
        if (body?.error?.code === 'USER_PRODUCT_409') throw new LabelError('같은 이름으로 등록한 영양제가 있어요. 이름을 바꿔 주세요.');
        return fail(res, '등록하지 못했어요. 잠시 뒤 다시 시도해 주세요.');
    }
    return (await res.json()).data as number;
}
