package com.scc.model;

import java.util.Map;

public record SummaryReport(String month, int total, int lost, int found, int claimed,
                            int unclaimed, double recoveryRate, Map<String, Integer> perCategory) {
}