-- ============================================================================
--  maintenance: the annual survey's grace period
--
--  The annual survey (the calendar rule) is now coloured by the issuing
--  authority's window: yellow for the three months before it falls due,
--  orange for the three months of grace after, red once the grace is over
--  (client request, Dec 2026). Orange is a status of its own, GRACE, so the
--  last-seen status kept for alerts must be allowed to hold it.
-- ============================================================================

ALTER TABLE spare_due_state DROP CONSTRAINT ck_due_state_status;
ALTER TABLE spare_due_state ADD CONSTRAINT ck_due_state_status CHECK (
    status IN ('NORMAL', 'APPROACHING', 'URGENT', 'DUE', 'GRACE', 'OVERDUE', 'NOT_TRACKED')
);
