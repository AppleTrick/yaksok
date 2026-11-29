/**
 * 기능: 사진 분석 (예전 화면)
 * 하는 일: 촬영, 확인, 결과를 잇던 예전 흐름
 * 주의: 어디서도 쓰지 않는다. 지금 흐름은 app/camera/page가 맡는다
 */
"use client";

import { useState } from "react";
import "./styles.css";
import CaptureStep from "./components/CaptureStep";
import ReviewStep from "./components/ReviewStep";
import ResultStep from "./components/ResultStep";

type CameraFlowStep = 'capture' | 'review' | 'result';

/** 예전 촬영 흐름 */
export default function CameraFeature() {
    const [step, setStep] = useState<CameraFlowStep>('capture');
    const [capturedImage, setCapturedImage] = useState<string | null>(null);
    const [analysisResult, setAnalysisResult] = useState<any>(null);
    const [isAnalyzing, setIsAnalyzing] = useState(false);

    /** 찍은 사진을 받아 확인 단계로 */
    const handleCapture = (imageDataUrl: string) => {
        setCapturedImage(imageDataUrl);
        setStep('review');
    };

    /** 다시 찍기 */
    const handleRetake = () => {
        setCapturedImage(null);
        setAnalysisResult(null);
        setStep('capture');
        setIsAnalyzing(false);
    };

    /** 분석을 요청한다 */
    const handleConfirm = async () => {
        if (!capturedImage) return;

        setIsAnalyzing(true);
        try {
            const response = await fetch(capturedImage);
            const blob = await response.blob();

            const formData = new FormData();
            formData.append("file", blob, "captured.jpg");

            console.log("[DEBUG] Feature Fetching /ai/v1/analyze...");
            const apiResponse = await fetch("/ai/v1/analyze", {
                method: "POST",
                body: formData,
            });

            console.log("[DEBUG] Feature Response status:", apiResponse.status);

            if (!apiResponse.ok) {
                const errorText = await apiResponse.text();
                console.error("[DEBUG] Feature Error response body:", errorText);
                throw new Error(`HTTP error! status: ${apiResponse.status}, body: ${errorText}`);
            }

            const data = await apiResponse.json();
            console.log("[DEBUG] Feature Analysis data received:", data);
            setAnalysisResult(data);
            setStep('result');
        } catch (error: any) {
            console.error("Upload error detail:", error);
            alert(`분석 중 오류가 발생했습니다: ${error.message || error}`);
        } finally {
            setIsAnalyzing(false);
        }
    };

    /** 등록했다고 알리고 홈으로 */
    const handleRegister = () => {
        alert("영양제가 등록되었습니다! (홈으로 이동)");
        window.location.href = "/";
    };

    // Render Steps
    switch (step) {
        case 'capture':
            return (
                <CaptureStep
                    onCapture={handleCapture}
                    onFileUpload={handleCapture}
                />
            );
        case 'review':
            return capturedImage && (
                <ReviewStep
                    imageSrc={capturedImage}
                    isAnalyzing={isAnalyzing}
                    onRetake={handleRetake}
                    onConfirm={handleConfirm}
                />
            );
        case 'result':
            return capturedImage && analysisResult && (
                <ResultStep
                    imageSrc={capturedImage}
                    result={analysisResult}
                    onRetake={handleRetake}
                    onRegister={handleRegister}
                />
            );
        default:
            return null;
    }
}
