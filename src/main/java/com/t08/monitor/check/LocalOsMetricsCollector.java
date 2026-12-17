package com.t08.monitor.check;

import com.sun.management.OperatingSystemMXBean;
import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.CollectSpec;
import com.t08.monitor.contract.MetricType;
import com.t08.monitor.contract.Reading;
import com.t08.monitor.contract.Readings;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 로컬 운영체제 지표 수집(D6). 호스트의 CPU·메모리 사용률과 설정 경로가 속한 파일시스템의 디스크 사용률을 읽는다.
 * 지표별로 독립 실패(UC1 5a): 한 지표를 못 읽으면 그 지표만 수집 실패(값 없음), 나머지는 계속 수집한다.
 */
@Component
public class LocalOsMetricsCollector implements ResourceMetricsCollector {

    private final OperatingSystemMXBean os =
            (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

    @Override
    public CollectMode mode() {
        return CollectMode.LOCAL;
    }

    @Override
    public Readings collect(CollectSpec spec) {
        return Readings.of(readCpu(), readMemory(), readDisk(spec.diskPath()));
    }

    private Reading readCpu() {
        double load = os.getCpuLoad(); // 0.0~1.0, 준비 전엔 음수/NaN
        if (Double.isNaN(load) || load < 0) {
            return Reading.failed(MetricType.CPU, "CPU 사용률을 아직 읽을 수 없음");
        }
        return Reading.measured(MetricType.CPU, load * 100.0);
    }

    private Reading readMemory() {
        long total = os.getTotalMemorySize();
        long free = os.getFreeMemorySize();
        if (total <= 0) {
            return Reading.failed(MetricType.MEMORY, "메모리 총량을 읽을 수 없음");
        }
        double used = (double) (total - free) / total * 100.0;
        return Reading.measured(MetricType.MEMORY, used);
    }

    private Reading readDisk(String diskPath) {
        try {
            FileStore store = Files.getFileStore(Path.of(diskPath));
            long total = store.getTotalSpace();
            if (total <= 0) {
                return Reading.failed(MetricType.DISK, "디스크 총량을 읽을 수 없음: " + diskPath);
            }
            long usable = store.getUsableSpace();
            double used = (double) (total - usable) / total * 100.0;
            return Reading.measured(MetricType.DISK, used);
        } catch (Exception e) {
            return Reading.failed(MetricType.DISK, "디스크 경로 조회 실패: " + diskPath);
        }
    }
}
