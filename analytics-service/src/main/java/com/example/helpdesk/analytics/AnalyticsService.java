package com.example.helpdesk.analytics;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AnalyticsService {

    private final JdbcTemplate jdbc;

    public AnalyticsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getOverview() {

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("summary", jdbc.queryForMap("""
            SELECT
                COUNT(*) AS total,
                COUNT(*) FILTER (
                    WHERE status = 'OPEN'
                ) AS open,
                COUNT(*) FILTER (
                    WHERE status = 'IN_PROGRESS'
                ) AS in_progress,
                COUNT(*) FILTER (
                    WHERE status = 'RESOLVED'
                ) AS resolved
            FROM ticket
            """));

        result.put("today", jdbc.queryForMap("""
            SELECT
                COUNT(*) FILTER (
                    WHERE (created_at AT TIME ZONE 'Asia/Almaty')::date =
                    (NOW() AT TIME ZONE 'Asia/Almaty')::date
                ) AS created,
                COUNT(*) FILTER (
                    WHERE (resolved_at AT TIME ZONE 'Asia/Almaty')::date =
                    (NOW() AT TIME ZONE 'Asia/Almaty')::date
                ) AS resolved
            FROM ticket
            """));

        result.put("performance", jdbc.queryForMap("""
            SELECT
                ROUND(AVG(EXTRACT(EPOCH FROM
                    (started_at - created_at)) / 60), 2)
                    AS avg_response_minutes,
                ROUND(AVG(EXTRACT(EPOCH FROM
                    (resolved_at - created_at)) / 60), 2)
                    AS avg_resolution_minutes
            FROM ticket
            """));

        result.put("priorities", jdbc.queryForList("""
            SELECT priority, COUNT(*) AS total
            FROM ticket
            GROUP BY priority
            ORDER BY total DESC
            """));

        result.put("categories", jdbc.queryForList("""
            SELECT
                COALESCE(category, 'Uncategorized') AS category,
                COUNT(*) AS total
            FROM ticket
            GROUP BY category
            ORDER BY total DESC
            """));

        return result;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Object getTrends(int days) {

        if (days != 7 && days != 30 && days != 90) {
            throw new IllegalArgumentException(
                "Days must be 7, 30 or 90"
            );
        }

        return jdbc.queryForList("""
            WITH dates AS (
                SELECT generate_series(
                    (NOW() AT TIME ZONE 'Asia/Almaty')::date
                        - (? - 1),
                    (NOW() AT TIME ZONE 'Asia/Almaty')::date,
                    INTERVAL '1 day'
                )::date AS day
            ),
            created AS (
                SELECT
                    (created_at AT TIME ZONE 'Asia/Almaty')::date AS day,
                    COUNT(*) AS total
                FROM ticket
                GROUP BY 1
            ),
            resolved AS (
                SELECT
                    (resolved_at AT TIME ZONE 'Asia/Almaty')::date AS day,
                    COUNT(*) AS total
                FROM ticket
                WHERE resolved_at IS NOT NULL
                GROUP BY 1
            )
            SELECT
                dates.day,
                COALESCE(created.total, 0) AS created,
                COALESCE(resolved.total, 0) AS resolved
            FROM dates
            LEFT JOIN created ON dates.day = created.day
            LEFT JOIN resolved ON dates.day = resolved.day
            ORDER BY dates.day
            """, days);
    }
}
