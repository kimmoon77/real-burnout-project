package com.realburn2.real2.service;

/** AI 분석을 받지 못했거나 답의 모양이 잘못됐을 때 */
public class AnalysisFailedException extends RuntimeException {

    public AnalysisFailedException(String message) {
        super(message);
    }

    public AnalysisFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
