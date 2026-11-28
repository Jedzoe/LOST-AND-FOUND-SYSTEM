package com.scc.model;

// userId is null for failed logins with an unknown username.
public record ActivityLog(int logId, Integer userId, String actionType, String description, String timestamp) {
}