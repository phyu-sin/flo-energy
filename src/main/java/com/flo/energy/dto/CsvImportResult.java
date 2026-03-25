package com.flo.energy.dto;

public record CsvImportResult(
        int totalRows,
        int validRows,
        int insertedRows,
        int skippedRows,
        int failedRows
) {}