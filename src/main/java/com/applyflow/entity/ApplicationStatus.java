package com.applyflow.entity;

/**
 * Application lifecycle statuses. Stored in the database as their
 * names (VARCHAR) so the values stay readable in SQL.
 */
public enum ApplicationStatus {
    SAVED,
    APPLIED,
    ASSESSMENT,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN
}
