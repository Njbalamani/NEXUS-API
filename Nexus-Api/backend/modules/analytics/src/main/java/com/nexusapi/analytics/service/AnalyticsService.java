package com.nexusapi.analytics.service;

import com.nexusapi.analytics.dto.*;
import com.nexusapi.common.ApiEvent;
import com.nexusapi.common.ApiException;
import com.nexusapi.common.Roles;
import com.nexusapi.persistence.entity.ApiDefinition;
import com.nexusapi.persistence.entity.ApiRequestLog;
import com.nexusapi.persistence.repository.ApiRepository;
import com.nexusapi.persistence.repository.ApiRequestLogRepository;
import com.nexusapi.platform.config.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AnalyticsService {
    private record Range(Instant from, Instant to) {}
    private final ApiRequestLogRepository logs;
    private final ApiRepository apis;
    private final CurrentUser currentUser;

    public AnalyticsService(ApiRequestLogRepository logs, ApiRepository apis, CurrentUser currentUser) {
        this.logs = logs;
        this.apis = apis;
        this.currentUser = currentUser;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void persist(ApiEvent event) {
        ApiRequestLog log = new ApiRequestLog();
        log.setOrganizationId(event.organizationId());
        log.setApiId(event.apiId());
        log.setApiVersionId(event.apiVersionId());
        log.setSubscriptionId(event.subscriptionId());
        log.setApiKeyId(event.apiKeyId());
        log.setMethod(event.method());
        log.setPath(event.path());
        log.setStatusCode(event.statusCode());
        log.setLatencyMs(event.latencyMs());
        log.setSuccess(event.success());
        log.setErrorMessage(event.errorMessage());
        logs.save(log);
    }

    public SummaryResponse summary(String from, String to, UUID apiId) {
        Range range = range(from, to);
        List<ApiRequestLog> data = scoped(range, apiId);
        long success = data.stream().filter(ApiRequestLog::isSuccess).count();
        long failed = data.size() - success;
        List<Long> latencies = data.stream().map(ApiRequestLog::getLatencyMs).sorted().toList();
        return new SummaryResponse(data.size(), success, failed, rate(failed, data.size()), avg(data),
                percentile(latencies, 95), data.stream().map(ApiRequestLog::getApiId).filter(Objects::nonNull).distinct().count(),
                range.from(), range.to());
    }

    public List<TrendPoint> trend(String from, String to, UUID apiId) {
        Range range = range(from, to);
        ChronoUnit unit = Duration.between(range.from(), range.to()).toHours() > 168 ? ChronoUnit.DAYS : ChronoUnit.HOURS;
        Map<Instant, List<ApiRequestLog>> grouped = scoped(range, apiId).stream()
                .collect(Collectors.groupingBy(log -> log.getTimestamp().truncatedTo(unit), TreeMap::new, Collectors.toList()));
        return grouped.entrySet().stream().map(entry -> {
            List<ApiRequestLog> bucket = entry.getValue();
            long errors = bucket.stream().filter(log -> !log.isSuccess()).count();
            return new TrendPoint(entry.getKey(), bucket.size(), errors, avg(bucket));
        }).toList();
    }

    public List<EndpointPerformance> endpoints(String from, String to, UUID apiId) {
        Range range = range(from, to);
        Map<String, List<ApiRequestLog>> grouped = scoped(range, apiId).stream()
                .collect(Collectors.groupingBy(log -> log.getMethod() + " " + log.getPath()));
        return grouped.entrySet().stream().map(entry -> {
            List<ApiRequestLog> bucket = entry.getValue();
            int split = entry.getKey().indexOf(' ');
            List<Long> latencies = bucket.stream().map(ApiRequestLog::getLatencyMs).sorted().toList();
            return new EndpointPerformance(entry.getKey().substring(0, split), entry.getKey().substring(split + 1),
                    bucket.size(), bucket.stream().filter(log -> !log.isSuccess()).count(), avg(bucket), percentile(latencies, 95));
        }).sorted(Comparator.comparingLong(EndpointPerformance::requests).reversed()).toList();
    }

    public List<ApiUsage> apiUsage(String from, String to) {
        Range range = range(from, to);
        Map<UUID, List<ApiRequestLog>> grouped = scoped(range, null).stream()
                .filter(log -> log.getApiId() != null)
                .collect(Collectors.groupingBy(ApiRequestLog::getApiId));
        return grouped.entrySet().stream().map(entry -> {
            List<ApiRequestLog> bucket = entry.getValue();
            String name = apis.findById(entry.getKey()).map(ApiDefinition::getName).orElse("Unknown API");
            return new ApiUsage(entry.getKey(), name, bucket.size(),
                    bucket.stream().filter(log -> !log.isSuccess()).count(), avg(bucket));
        }).sorted(Comparator.comparingLong(ApiUsage::requests).reversed()).toList();
    }

    public List<RecentRequest> recent(String from, String to, int limit) {
        Range range = range(from, to);
        return scoped(range, null).stream().sorted(Comparator.comparing(ApiRequestLog::getTimestamp).reversed())
                .limit(Math.min(200, Math.max(1, limit)))
                .map(log -> new RecentRequest(log.getId(), log.getApiId(), log.getMethod(), log.getPath(),
                        log.getStatusCode(), log.getLatencyMs(), log.isSuccess(), log.getTimestamp(), log.getOrganizationId()))
                .toList();
    }

    public String usageReport(String from, String to) {
        Range range = range(from, to);
        StringBuilder csv = new StringBuilder("timestamp,organization_id,api_id,method,path,status,latency_ms,success\n");
        scoped(range, null).stream().sorted(Comparator.comparing(ApiRequestLog::getTimestamp))
                .forEach(log -> csv.append(log.getTimestamp()).append(',')
                        .append(nullToEmpty(log.getOrganizationId())).append(',')
                        .append(nullToEmpty(log.getApiId())).append(',')
                        .append(escape(log.getMethod())).append(',')
                        .append(escape(log.getPath())).append(',')
                        .append(log.getStatusCode()).append(',')
                        .append(log.getLatencyMs()).append(',')
                        .append(log.isSuccess()).append('\n'));
        return csv.toString();
    }

    private List<ApiRequestLog> scoped(Range range, UUID apiId) {
        var principal = currentUser.required();
        List<ApiRequestLog> data;
        if (apiId != null) {
            data = logs.findByApiIdAndTimestampBetween(apiId, range.from(), range.to());
        } else if (principal.hasRole(Roles.ADMIN)) {
            data = logs.findByTimestampBetween(range.from(), range.to());
        } else {
            data = logs.findByOrganizationIdAndTimestampBetween(principal.organizationId(), range.from(), range.to());
        }
        if (!principal.hasRole(Roles.ADMIN) && apiId != null) {
            data = data.stream().filter(log -> Objects.equals(log.getOrganizationId(), principal.organizationId())).toList();
        }
        return data;
    }

    private Range range(String from, String to) {
        Instant end = to == null || to.isBlank() ? Instant.now() : Instant.parse(to);
        Instant start = from == null || from.isBlank() ? end.minus(24, ChronoUnit.HOURS) : Instant.parse(from);
        if (!start.isBefore(end)) throw ApiException.badRequest("from must be before to");
        return new Range(start, end);
    }

    private double avg(List<ApiRequestLog> data) {
        return data.isEmpty() ? 0 : Math.round(data.stream().mapToLong(ApiRequestLog::getLatencyMs).average().orElse(0) * 100.0) / 100.0;
    }

    private long percentile(List<Long> sorted, int percentile) {
        if (sorted.isEmpty()) return 0;
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }

    private double rate(long failed, long total) {
        return total == 0 ? 0 : Math.round((failed * 10000.0 / total)) / 100.0;
    }

    private String escape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String nullToEmpty(UUID value) {
        return value == null ? "" : value.toString();
    }
}
