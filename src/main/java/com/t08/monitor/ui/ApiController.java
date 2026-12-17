package com.t08.monitor.ui;

import com.t08.monitor.contract.*;
import com.t08.monitor.query.QueryController;
import com.t08.monitor.target.DuplicateUrlException;
import com.t08.monitor.target.ServerAdminController;
import com.t08.monitor.target.ServerValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 스크립트·데모용 JSON API(계획서 3.7). ui 계층이므로 ServerAdminController·QueryController만 호출한다.
 */
@RestController
@RequestMapping("/api/servers")
public class ApiController {

    private final ServerAdminController admin;
    private final QueryController query;

    public ApiController(ServerAdminController admin, QueryController query) {
        this.admin = admin;
        this.query = query;
    }

    @GetMapping
    public List<ServerListItem> list() {
        return query.listServers();
    }

    @GetMapping("/{id}")
    public ServerDetail detail(@PathVariable long id) {
        return query.getServerDetail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServerSummary create(@RequestBody CreateServerRequest req) {
        return admin.registerServer(req.name(), req.url(), req.toOptions());
    }

    /** 등록 요청 본문. 미지정 설정은 null → 기본값. */
    public record CreateServerRequest(
            String name, String url,
            Integer periodMs, Integer httpTimeoutMs,
            Integer failThreshold, Integer recoverThreshold,
            CollectMode collectMode, String diskPath,
            Double cpuThreshold, Double memoryThreshold, Double diskThreshold, Double responseTimeThreshold,
            String agentUrl, String agentToken, Integer agentTimeoutMs) {

        ServerOptions toOptions() {
            Map<MetricType, Double> thresholds = new EnumMap<>(MetricType.class);
            if (cpuThreshold != null) thresholds.put(MetricType.CPU, cpuThreshold);
            if (memoryThreshold != null) thresholds.put(MetricType.MEMORY, memoryThreshold);
            if (diskThreshold != null) thresholds.put(MetricType.DISK, diskThreshold);
            if (responseTimeThreshold != null) thresholds.put(MetricType.RESPONSE_TIME, responseTimeThreshold);
            return new ServerOptions(periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
                    collectMode, diskPath, thresholds, agentUrl, agentToken, agentTimeoutMs);
        }
    }

    @ExceptionHandler(ServerValidationException.class)
    public ResponseEntity<Map<String, Object>> onValidation(ServerValidationException e) {
        return ResponseEntity.badRequest().body(Map.of("errors", e.errors()));
    }

    @ExceptionHandler(DuplicateUrlException.class)
    public ResponseEntity<Map<String, Object>> onDuplicate(DuplicateUrlException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
