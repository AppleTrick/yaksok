package com.ssafy.yaksok.global.llm.service;

/**
 * 기능: 공통(LLM)
 * 하는 일: LLM 호출의 모양 (프롬프트를 주면 답 글자).
 */
public interface LLMService {
    String query(String prompt);
    String query(String prompt, double temperature);
}