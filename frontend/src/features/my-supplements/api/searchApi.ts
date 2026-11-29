/**
 * 기능: 내 영양제 (예전)
 * 하는 일: 가짜 목록에서 찾는 검색 흉내
 * 주의: 어디서도 쓰지 않는다
 */
import { MOCK_SUPPLEMENTS_DB, MockSupplement } from './mockData';

// Simulate API latency
const SIMULATED_DELAY_MS = 300;

/** 가짜 목록에서 이름으로 찾는다 */
export const searchSupplements = async (query: string): Promise<MockSupplement[]> => {
    return new Promise((resolve) => {
        setTimeout(() => {
            if (!query.trim()) {
                resolve([]);
                return;
            }

            const lowerQuery = query.toLowerCase();
            const results = MOCK_SUPPLEMENTS_DB.filter(item =>
                item.name.toLowerCase().includes(lowerQuery) ||
                item.category?.toLowerCase().includes(lowerQuery) ||
                item.efficacy?.toLowerCase().includes(lowerQuery)
            );

            resolve(results);
        }, SIMULATED_DELAY_MS);
    });
};
