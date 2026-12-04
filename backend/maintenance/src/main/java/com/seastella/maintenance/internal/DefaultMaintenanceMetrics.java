package com.seastella.maintenance.internal;

import com.seastella.core.api.time.BusinessTime;
import com.seastella.maintenance.api.DueStatus;
import com.seastella.maintenance.api.MaintenanceMetrics;
import com.seastella.maintenance.api.MaintenanceStatusEngine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Maintenance aggregates.
 *
 * <p>The banding is <b>not</b> re-implemented in SQL. Rows come back with a raw
 * day count and every one is classified through
 * {@link MaintenanceStatusEngine#classify}, so a dashboard count and a spare
 * badge are the same rule applied to the same number. A {@code CASE WHEN
 * days <= 9} in this query would be a second copy of the threshold logic that
 * configuration changes would silently fail to update.
 *
 * <p>The counts that do filter in SQL - overdue, in grace, due soon - only
 * compare against dates, and take them from the engine: an annual survey (the
 * calendar rule) is overdue once it is past
 * {@link MaintenanceStatusEngine#annualGraceEnds}, in grace from its due date
 * until then; anything else is overdue the day after its due date. The three
 * predicates below are the only place that is written down.
 */
@Service
class DefaultMaintenanceMetrics implements MaintenanceMetrics {

    private final NamedParameterJdbcTemplate named;
    private final MaintenanceStatusEngine engine;

    DefaultMaintenanceMetrics(JdbcTemplate jdbc, MaintenanceStatusEngine engine) {
        this.named = new NamedParameterJdbcTemplate(jdbc);
        this.engine = engine;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<DueStatus, Long> dueBreakdown(Set<Long> vesselIds) {
        Map<DueStatus, Long> result = new EnumMap<>(DueStatus.class);
        for (DueStatus s : DueStatus.values()) result.put(s, 0L);
        if (vesselIds.isEmpty()) return result;

        LocalDate today = BusinessTime.today();

        // One pass over the active rules; each classified by the engine.
        named.query("""
                select r.vessel_id, r.next_due_date, r.rule_type, v.organization_id
                from spare_maintenance_rule r
                join vessel v on v.id = r.vessel_id
                where r.vessel_id in (:ids) and r.active = true
                """, new MapSqlParameterSource("ids", vesselIds), rs -> {
            Date due = rs.getDate("next_due_date");
            if (due == null) {
                result.merge(DueStatus.NOT_TRACKED, 1L, Long::sum);
                return;
            }
            result.merge(status(rs.getString("rule_type"), due.toLocalDate(), today,
                    rs.getLong("organization_id")), 1L, Long::sum);
        });
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DueItem> dueSoon(Set<Long> vesselIds, int withinDays, int limit) {
        if (vesselIds.isEmpty()) return List.of();
        LocalDate today = BusinessTime.today();

        return named.query(DUE_SELECT + """
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + DUE_SOON + """
                order by r.next_due_date asc
                limit :lim
                """, dates(vesselIds, today).addValue("cutoff", Date.valueOf(today.plusDays(withinDays)))
                        .addValue("lim", limit),
                (rs, i) -> mapDueItem(rs, today));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DueItem> overdue(Set<Long> vesselIds, int limit) {
        if (vesselIds.isEmpty()) return List.of();
        LocalDate today = BusinessTime.today();

        return named.query(DUE_SELECT + """
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + OVERDUE + """
                order by r.next_due_date asc
                limit :lim
                """, dates(vesselIds, today).addValue("lim", limit),
                (rs, i) -> mapDueItem(rs, today));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DueItem> inGrace(Set<Long> vesselIds, int limit) {
        if (vesselIds.isEmpty()) return List.of();
        LocalDate today = BusinessTime.today();

        return named.query(DUE_SELECT + """
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + IN_GRACE + """
                order by r.next_due_date asc
                limit :lim
                """, dates(vesselIds, today).addValue("lim", limit),
                (rs, i) -> mapDueItem(rs, today));
    }

    @Override
    @Transactional(readOnly = true)
    public long graceCount(Set<Long> vesselIds) {
        if (vesselIds.isEmpty()) return 0;
        Long n = named.queryForObject("""
                select count(*) from spare_maintenance_rule r
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + IN_GRACE,
                dates(vesselIds, BusinessTime.today()), Long.class);
        return n == null ? 0 : n;
    }

    @Override
    @Transactional(readOnly = true)
    public long overdueCount(Set<Long> vesselIds) {
        if (vesselIds.isEmpty()) return 0;
        Long n = named.queryForObject("""
                select count(*) from spare_maintenance_rule r
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + OVERDUE,
                dates(vesselIds, BusinessTime.today()), Long.class);
        return n == null ? 0 : n;
    }

    @Override
    @Transactional(readOnly = true)
    public long dueSoonCount(Set<Long> vesselIds, int withinDays) {
        if (vesselIds.isEmpty()) return 0;
        LocalDate today = BusinessTime.today();
        Long n = named.queryForObject("""
                select count(*) from spare_maintenance_rule r
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null and """ + DUE_SOON,
                dates(vesselIds, today).addValue("cutoff", Date.valueOf(today.plusDays(withinDays))), Long.class);
        return n == null ? 0 : n;
    }

    @Override
    @Transactional(readOnly = true)
    public long attentionCount(Set<Long> vesselIds) {
        Map<DueStatus, Long> breakdown = dueBreakdown(vesselIds);
        return breakdown.entrySet().stream()
                .filter(e -> e.getKey().needsAttention())
                .mapToLong(Map.Entry::getValue)
                .sum();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RadarPoint> radarPoints(Set<Long> vesselIds, int limit) {
        if (vesselIds.isEmpty()) return List.of();
        LocalDate today = BusinessTime.today();

        // One row per tracked spare. Banding is applied by the engine, as
        // everywhere else - the plot colours points by the same rule the
        // badges use, so a blip and a badge can never disagree.
        return named.query(DUE_SELECT + """
                where r.vessel_id in (:ids) and r.active = true
                  and r.next_due_date is not null
                order by r.next_due_date asc
                limit :lim
                """, new MapSqlParameterSource("ids", vesselIds).addValue("lim", limit),
                (rs, i) -> {
                    Date due = rs.getDate("next_due_date");
                    int days = (int) ChronoUnit.DAYS.between(today, due.toLocalDate());
                    return new RadarPoint(
                            rs.getLong("spare_id"), rs.getLong("vessel_id"),
                            rs.getString("vessel_name"), rs.getString("spare_name"),
                            rs.getString("cat_code"), days,
                            status(rs.getString("rule_type"), due.toLocalDate(), today,
                                    rs.getLong("organization_id")));
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, VesselDueCounts> perVessel(Set<Long> vesselIds) {
        Map<Long, VesselDueCounts> result = new HashMap<>();
        if (vesselIds.isEmpty()) return result;

        LocalDate today = BusinessTime.today();

        // One grouped query for every vessel, rather than two queries each.
        named.query("""
                select r.vessel_id,
                       sum(case when """ + OVERDUE + """
                                then 1 else 0 end) as overdue_n,
                       sum(case when """ + IN_GRACE + """
                                then 1 else 0 end) as grace_n,
                       sum(case when """ + DUE_SOON + """
                                then 1 else 0 end) as due_soon_n,
                       count(*) as total_n
                from spare_maintenance_rule r
                where r.vessel_id in (:ids) and r.active = true and r.next_due_date is not null
                group by r.vessel_id
                """, dates(vesselIds, today).addValue("cutoff", Date.valueOf(today.plusDays(15))),
                rs -> { result.put(rs.getLong("vessel_id"), new VesselDueCounts(
                        rs.getLong("due_soon_n"), rs.getLong("grace_n"), rs.getLong("overdue_n"),
                        rs.getLong("total_n"))); });

        for (Long id : vesselIds) {
            result.putIfAbsent(id, VesselDueCounts.NONE);
        }
        return result;
    }

    /**
     * Red. An annual survey once its grace has run out; anything else from the
     * day after it fell due. Needs {@code :today} and {@code :graceEnds}.
     */
    private static final String OVERDUE = """
            ((r.rule_type = 'CALENDAR' and r.next_due_date < :graceEnds)
              or (r.rule_type <> 'CALENDAR' and r.next_due_date < :today))
            """;

    /** Orange. An annual survey from its due date until its grace runs out. */
    private static final String IN_GRACE = """
            (r.rule_type = 'CALENDAR' and r.next_due_date >= :graceEnds and r.next_due_date <= :today)
            """;

    /**
     * Not yet due, due by {@code :cutoff}. A running-hour service due today
     * counts here; an annual survey due today is already in its grace period.
     */
    private static final String DUE_SOON = """
            (r.next_due_date <= :cutoff
              and (r.next_due_date > :today or (r.rule_type <> 'CALENDAR' and r.next_due_date = :today)))
            """;

    private static MapSqlParameterSource dates(Set<Long> vesselIds, LocalDate today) {
        return new MapSqlParameterSource("ids", vesselIds)
                .addValue("today", Date.valueOf(today))
                .addValue("graceEnds", Date.valueOf(MaintenanceStatusEngine.annualGraceEnds(today)));
    }

    /** The engine's verdict for one rule: the annual ladder for the calendar rule. */
    private DueStatus status(String ruleType, LocalDate due, LocalDate today, Long organizationId) {
        if ("CALENDAR".equals(ruleType)) {
            return MaintenanceStatusEngine.classifyAnnual(due, today);
        }
        return engine.classify((int) ChronoUnit.DAYS.between(today, due), organizationId);
    }

    private static final String DUE_SELECT = """
            select r.spare_id, r.vessel_id, v.name as vessel_name, v.organization_id,
                   s.name as spare_name, s.path, c.code as cat_code,
                   r.next_due_date, r.rule_type
            from spare_maintenance_rule r
            join spare s on s.id = r.spare_id
            join vessel v on v.id = r.vessel_id
            join equipment_category c on c.id = s.equipment_category_id
            """;

    private DueItem mapDueItem(java.sql.ResultSet rs, LocalDate today) throws java.sql.SQLException {
        Date due = rs.getDate("next_due_date");
        LocalDate dueDate = due == null ? null : due.toLocalDate();
        Integer days = dueDate == null ? null : (int) ChronoUnit.DAYS.between(today, dueDate);

        DueStatus status = dueDate == null
                ? DueStatus.NOT_TRACKED
                : status(rs.getString("rule_type"), dueDate, today, rs.getLong("organization_id"));

        return new DueItem(
                rs.getLong("spare_id"), rs.getLong("vessel_id"), rs.getString("vessel_name"),
                rs.getString("spare_name"), rs.getString("path"), rs.getString("cat_code"),
                dueDate, days, status, status.colour(), status.shape(),
                rs.getString("rule_type"));
    }
}
