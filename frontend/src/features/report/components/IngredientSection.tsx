/**
 * 기능: 영양제 리포트 (예전)
 * 하는 일: 성분 목록 칸
 * 주의: 어디서도 쓰지 않는다
 */
"use client";

import { ListChecks } from 'lucide-react';

interface Ingredient {
    name: string;
    amount: string;
    dailyPercent: number;
}

interface IngredientSectionProps {
    ingredients: Ingredient[];
}

/** 성분 목록 */
export default function IngredientSection({ ingredients }: IngredientSectionProps) {
    return (
        <section className="report-section-wrap">
            <div className="section-title">
                <ListChecks size={20} className="icon" />
                <h2>인식된 성분</h2>
            </div>

            <div className="ingredient-grid-modern">
                {ingredients.map((ing, idx) => (
                    <div key={idx} className="ingredient-card-modern">
                        <div className="ing-header-modern">
                            <span className="ing-name-modern">{ing.name}</span>
                            <span className="ing-percent-modern">{ing.dailyPercent}%</span>
                        </div>
                        <div className="ing-progress-bg">
                            <div
                                className="ing-progress-fill"
                                style={{ width: `${Math.min(ing.dailyPercent, 100)}%` }}
                            />
                        </div>
                        <span className="ing-amount-modern">{ing.amount}</span>
                    </div>
                ))}
            </div>
        </section>
    );
}
