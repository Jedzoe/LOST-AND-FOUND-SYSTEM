package com.scc.model;

public record ClaimRecord(int claimId, int itemId, String itemName, int claimantId, String claimantName,
                          String idPresented, int releasedBy, String staffName, String dateReleased) {
}