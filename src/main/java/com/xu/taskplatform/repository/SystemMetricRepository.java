package com.xu.taskplatform.repository;

import com.xu.taskplatform.entity.SystemMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface SystemMetricRepository extends JpaRepository<SystemMetric, Long> {

    List<SystemMetric> findByMetricNameAndRecordedAtAfterOrderByRecordedAtAsc(String metricName, Instant since);
}
