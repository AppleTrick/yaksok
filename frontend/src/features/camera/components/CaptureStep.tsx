/**
 * 기능: 사진 분석
 * 하는 일: 카메라로 찍거나 앨범 사진을 골라 정사각형으로 맞춘다
 * 연결: app/camera/page, common/CameraHeader, common/RatioBox
 * 주의: 큰 사진은 줄이고 방향(EXIF)을 바로 세워 넘긴다
 */
"use client";

import React, { useRef, useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { Image as ImageIcon, HelpCircle } from 'lucide-react';
import '../styles.css';
import CameraHeader from './common/CameraHeader';
import RatioBox from './common/RatioBox';

interface CaptureStepProps {
    onCapture: (imageSrc: string) => void;
    onFileUpload: (imageSrc: string) => void;
}

/** 촬영 화면 */
export default function CaptureStep({ onCapture, onFileUpload }: CaptureStepProps) {
    const router = useRouter();
    const videoRef = useRef<HTMLVideoElement>(null);
    const canvasRef = useRef<HTMLCanvasElement>(null);
    const fileInputRef = useRef<HTMLInputElement>(null);
    const guideBoxRef = useRef<HTMLDivElement>(null);
    const streamRef = useRef<MediaStream | null>(null);
    const [isStreaming, setIsStreaming] = useState(false);
    const [cameraError, setCameraError] = useState(false);

    useEffect(() => {
        startCamera();
        return () => stopCamera();
    }, []);

    /** 뒤쪽 카메라를 켠다 */
    const startCamera = async () => {
        try {
            const constraints = {
                video: {
                    facingMode: "environment",
                    width: { ideal: 1920 },
                    height: { ideal: 1080 }
                },
                audio: false,
            };
            const stream = await navigator.mediaDevices.getUserMedia(constraints);
            streamRef.current = stream; // Store stream in ref for reliable cleanup

            if (videoRef.current) {
                videoRef.current.srcObject = stream;
                setIsStreaming(true);
            }
        } catch (err) {
            console.error("Camera access error:", err);
            setCameraError(true);   // 카메라가 없어도 갤러리 사진으로 계속할 수 있다
        }
    };

    /** 카메라를 끈다 */
    const stopCamera = () => {
        if (streamRef.current) {
            streamRef.current.getTracks().forEach(track => {
                track.stop();
                console.log(`[CaptureStep] Track ${track.label} stopped`);
            });
            streamRef.current = null;
        }

        if (videoRef.current) {
            videoRef.current.srcObject = null;
        }
        setIsStreaming(false);
    };

    /** 지금 화면을 사진으로 찍는다 */
    const handleCapture = () => {
        if (!videoRef.current || !canvasRef.current || !isStreaming) return;

        const video = videoRef.current;
        const canvas = canvasRef.current;

        // Capture Full Screen (Original Resolution)
        canvas.width = video.videoWidth;
        canvas.height = video.videoHeight;

        const ctx = canvas.getContext("2d");
        if (ctx) {
            ctx.drawImage(video, 0, 0, video.videoWidth, video.videoHeight);
            const dataUrl = canvas.toDataURL("image/jpeg", 0.95);
            onCapture(dataUrl);
        }
    };

    // EXIF 정규화: 캔버스에 다시 그려서 EXIF 방향을 적용
    const normalizeImage = (dataUrl: string): Promise<string> => {
        return new Promise((resolve) => {
            const img = new Image();
            img.onload = () => {
                const canvas = document.createElement('canvas');
                // 브라우저가 EXIF를 자동 적용한 크기 사용
                canvas.width = img.width;
                canvas.height = img.height;
                const ctx = canvas.getContext('2d');
                if (ctx) {
                    ctx.drawImage(img, 0, 0);
                    resolve(canvas.toDataURL('image/jpeg', 0.95));
                } else {
                    resolve(dataUrl);
                }
            };
            img.src = dataUrl;
        });
    };

    /** 앨범에서 고른 사진을 읽는다 */
    const handleFileChange = async (event: React.ChangeEvent<HTMLInputElement>) => {
        const file = event.target.files?.[0];
        if (file) {
            const reader = new FileReader();
            reader.onloadend = async () => {
                const rawDataUrl = reader.result as string;
                // 캔버스를 통해 EXIF 정규화
                const normalizedDataUrl = await normalizeImage(rawDataUrl);
                console.log('[CaptureStep] Image normalized via canvas');
                onFileUpload(normalizedDataUrl);
            };
            reader.readAsDataURL(file);
        }
    };

    return (
        <div className="camera-container theme-dark">
            <CameraHeader
                title="영양제 촬영"
                stepInfo=""
                onClose={() => router.push('/')}
            />

            <div className="camera-content-center">
                <RatioBox>
                    <video
                        ref={videoRef}
                        autoPlay
                        playsInline
                        className="camera-video"
                        style={{ width: '100%', height: '100%', objectFit: 'contain', backgroundColor: '#000' }}
                    />
                    <canvas ref={canvasRef} style={{ display: 'none' }} />

                    <div ref={guideBoxRef} className="guide-box">
                        {/* Guide Corners handled by CSS or separate divs if needed, currently box border? */}
                    </div>
                </RatioBox>
                <p className="guide-text">
                    {cameraError ? <>카메라를 쓸 수 없어요<br /><span>갤러리에서 사진을 골라 주세요</span></> : <>이름이 보이는 병 앞면을<br /><span>여러 개도 한 번에 찍을 수 있어요</span></>}
                </p>
            </div>

            <footer className="pwa-controls">
                <button className="glass-ctrl-btn" onClick={() => fileInputRef.current?.click()}>
                    <ImageIcon size={28} />
                    <span>갤러리</span>
                </button>

                <button type="button" aria-label="사진 찍기" className="shutter-ring" onClick={handleCapture} disabled={!isStreaming}>
                    <div className="shutter-ball"></div>
                </button>

                <span className="glass-ctrl-btn" aria-hidden style={{ visibility: "hidden" }}><HelpCircle size={28} /></span>
            </footer>

            <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                onChange={handleFileChange}
                style={{ display: 'none' }}
            />
        </div>
    );
}
