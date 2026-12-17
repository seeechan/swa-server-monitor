package com.t08.monitor.contract;

import java.util.List;

/** 장애 1건과 확정 시각 직전 N분의 검사 결과·측정값(계획서 8.2, AIOps 학습 데이터 창). */
public record AnalysisWindow(IncidentView incident, int minutes, List<ResultView> precedingResults) {
    public AnalysisWindow {
        precedingResults = List.copyOf(precedingResults);
    }
}
