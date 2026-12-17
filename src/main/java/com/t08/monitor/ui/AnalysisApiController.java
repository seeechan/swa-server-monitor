package com.t08.monitor.ui;

import com.t08.monitor.analysis.AnalysisController;
import com.t08.monitor.contract.AnalysisWindow;
import com.t08.monitor.contract.DatasetRow;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

/**
 * 분석 파티션의 JSON/CSV 엔드포인트(계획서 8.2). ui 계층이 analysis 파티션 입구를 호출한다.
 * - GET /api/analysis/incidents/{id}/window?minutes=10
 * - GET /api/analysis/dataset.csv?minutes=10
 */
@RestController
@RequestMapping("/api/analysis")
public class AnalysisApiController {

    private final AnalysisController analysis;

    public AnalysisApiController(AnalysisController analysis) {
        this.analysis = analysis;
    }

    @GetMapping("/incidents/{id}/window")
    public AnalysisWindow window(@PathVariable long id, @RequestParam(defaultValue = "10") int minutes) {
        return analysis.incidentWindow(id, minutes);
    }

    @GetMapping(value = "/dataset.csv", produces = "text/csv; charset=UTF-8")
    public String datasetCsv(@RequestParam(defaultValue = "10") int minutes) {
        List<DatasetRow> rows = analysis.dataset(minutes, Instant.now());
        StringBuilder sb = new StringBuilder("serverId,collectedAt,httpResult,responseTimeMs,cpu,memory,disk,label\n");
        for (DatasetRow r : rows) {
            sb.append(r.serverId()).append(',')
              .append(r.collectedAt()).append(',')
              .append(r.httpResult()).append(',')
              .append(nullable(r.responseTimeMs())).append(',')
              .append(nullable(r.cpu())).append(',')
              .append(nullable(r.memory())).append(',')
              .append(nullable(r.disk())).append(',')
              .append(r.label()).append('\n');
        }
        return sb.toString();
    }

    private static String nullable(Object v) {
        return v == null ? "" : v.toString();
    }
}
