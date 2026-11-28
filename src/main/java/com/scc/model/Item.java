package com.scc.model;

public record Item(int id, String name, String description, int categoryId, String categoryName,
                   String location, String dateReported, String status,
                   int reportedBy, String reporterName, String reporterContact) {
}