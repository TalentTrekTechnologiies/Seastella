package com.seastella.maintenance.api;

import java.time.LocalDate;

/**
 * <b>The single source of truth for maintenance colour status</b> (MNT-07).
 *
 * <p>The master brief is blunt about why this is one component: "Do not
 * calculate different statuses independently in different frontend components."
 * Dashboards, spare screens, alerts and reports all call this. The frontend
 * badge <em>receives</em> a status and never derives one - a {@code
 * daysRemaining} prop with a comparison in a React component is exactly the bug
 * this interface exists to prevent.
 */
public interface MaintenanceStatusEngine {

    /** Assess one spare against today. */
    DueAssessment assess(Long spareId);

    /** Assess against an explicit date - used by tests and by back-dated reports. */
    DueAssessment assess(Long spareId, LocalDate asOf);

    /**
     * Classify a raw day count. Exposed so callers holding a due date already
     * (the import preview, for instance) need not re-read the rule.
     *
     * @param daysRemaining negative when past due
     */
    DueStatus classify(int daysRemaining, Long organizationId);

    /**
     * Months of yellow before an annual survey falls due, and months of
     * orange grace after it, as the issuing authority allows (client request,
     * Dec 2026).
     */
    int ANNUAL_WINDOW_MONTHS = 3;

    /**
     * The colour of an annual survey: the calendar rule, which is always the
     * yearly survey on this platform. Unlike {@link #classify} this does not
     * read the configurable day bands; the window is the authority's, and is
     * counted in calendar months.
     *
     * <ul>
     *   <li>more than three months before the due date: Normal (green)</li>
     *   <li>within the three months before it: Approaching (yellow)</li>
     *   <li>from the due date to three months after: Grace period (orange)</li>
     *   <li>after that: Overdue (red)</li>
     * </ul>
     *
     * <p>The dashboard queries count with the same two dates,
     * {@link #annualGraceEnds} and {@link #annualWindowOpens}, so a count and a
     * badge cannot disagree at a month end.
     */
    static DueStatus classifyAnnual(LocalDate dueDate, LocalDate asOf) {
        if (dueDate.isBefore(annualGraceEnds(asOf))) return DueStatus.OVERDUE;
        if (!dueDate.isAfter(asOf)) return DueStatus.GRACE;
        if (!dueDate.isAfter(annualWindowOpens(asOf))) return DueStatus.APPROACHING;
        return DueStatus.NORMAL;
    }

    /** A survey due before this date is past its grace period on {@code asOf}. */
    static LocalDate annualGraceEnds(LocalDate asOf) {
        return asOf.minusMonths(ANNUAL_WINDOW_MONTHS);
    }

    /** A survey due on or before this date is inside its yellow window on {@code asOf}. */
    static LocalDate annualWindowOpens(LocalDate asOf) {
        return asOf.plusMonths(ANNUAL_WINDOW_MONTHS);
    }
}
