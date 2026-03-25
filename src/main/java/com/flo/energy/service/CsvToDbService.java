package com.flo.energy.service;

import com.flo.energy.dto.CsvImportResult;
import com.flo.energy.entity.MeterData;
import com.flo.energy.repository.MeterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CsvToDbService {

    private static final Logger log = LoggerFactory.getLogger(CsvToDbService.class);
    private static final DateTimeFormatter NEM12_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int BATCH_SIZE = 500;
    private static final int CONSUMPTION_COLUMN_INDEX = 14;

    private final MeterRepository repository;

    public CsvToDbService(MeterRepository repository) {
        this.repository = repository;
    }

    public CsvImportResult processCsv(MultipartFile file) {
        int totalRows = 0;
        int validRows = 0;
        int insertedRows = 0;
        int skippedRows = 0;
        int failedRows = 0;

        List<MeterData> batch = new ArrayList<>(BATCH_SIZE);
        String currentNmi = null;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line = reader.readLine();
            while (line != null) {

                line = line.trim();
                if (!line.isEmpty()) {

                    totalRows++;
                    String[] cols = line.split(",", -1);
                    String recordType = cols[0].trim();

                    if ("200".equals(recordType)) {
                        currentNmi = cols.length > 1 ? cols[1].trim() : null;
                    } else if ("300".equals(recordType)) {

                        if (currentNmi == null) {
                            skippedRows++;
                            log.warn("Skipping row {} because NMI header record (200) was not found first. Raw line={}",
                                    totalRows, line);
                        } else {
                            try {
                                MeterData data = buildMeterData(currentNmi, cols);
                                batch.add(data);
                                validRows++;

                                if (batch.size() >= BATCH_SIZE) {
                                    ImportCounters counters = persistBatch(batch);
                                    insertedRows += counters.insertedRows();
                                    skippedRows += counters.skippedRows();
                                    failedRows += counters.failedRows();
                                    batch.clear();
                                }
                            } catch (IllegalArgumentException ex) {
                                skippedRows++;
                                log.warn("Skipping invalid CSV row {}. Reason={}. Raw line={}", totalRows,
                                        ex.getMessage(), line);
                            } catch (Exception ex) {
                                failedRows++;
                                log.error("Unexpected error while preparing row {}. Raw line={}", totalRows, line, ex);
                            }
                        }
                    }
                }

                line = reader.readLine(); // move read to end
            }

            if (!batch.isEmpty()) {
                ImportCounters counters = persistBatch(batch);
                insertedRows += counters.insertedRows();
                skippedRows += counters.skippedRows();
                failedRows += counters.failedRows();
            }

            log.info("CSV import completed. totalRows={}, validRows={}, insertedRows={}, skippedRows={}, failedRows={}",
                    totalRows, validRows, insertedRows, skippedRows, failedRows);

            return new CsvImportResult(totalRows, validRows, insertedRows, skippedRows, failedRows);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read uploaded CSV file", ex);
        }
    }

    private MeterData buildMeterData(String currentNmi, String[] cols) {
        if (cols.length <= CONSUMPTION_COLUMN_INDEX) {
            throw new IllegalArgumentException("missing consumption column at index " + CONSUMPTION_COLUMN_INDEX);
        }
        if (cols.length <= 1 || cols[1].isBlank()) {
            throw new IllegalArgumentException("missing reading date");
        }

        LocalDate readingDate;
        try {
            readingDate = LocalDate.parse(cols[1].trim(), NEM12_DATE_FORMATTER);
        } catch (Exception ex) {
            throw new IllegalArgumentException("invalid reading date: " + cols[1], ex);
        }

        double consumption;
        try {
            consumption = Double.parseDouble(cols[CONSUMPTION_COLUMN_INDEX].trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("invalid consumption: " + cols[CONSUMPTION_COLUMN_INDEX], ex);
        }

        MeterData data = new MeterData();
        data.setId(UUID.randomUUID());
        data.setNmi(currentNmi);
        data.setTimestamp(readingDate.atStartOfDay());
        data.setConsumption(consumption);
        return data;
    }

    private ImportCounters persistBatch(List<MeterData> batch) {
        try {
            repository.saveAllAndFlush(batch);
            log.info("Inserted batch successfully. batchSize={}", batch.size());
            return new ImportCounters(batch.size(), 0, 0);
        } catch (DataIntegrityViolationException ex) {
            log.warn(
                    "Batch insert hit a constraint violation. Falling back to row-by-row processing. batchSize={}, message={}",
                    batch.size(),
                    ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage());
            return persistIndividually(batch);
        } catch (Exception ex) {
            log.error("Batch insert failed unexpectedly. Falling back to row-by-row processing. batchSize={}",
                    batch.size(), ex);
            return persistIndividually(batch);
        }
    }

    private ImportCounters persistIndividually(List<MeterData> batch) {
        int insertedRows = 0;
        int skippedRows = 0;
        int failedRows = 0;

        for (MeterData data : batch) {
            try {
                repository.saveAndFlush(data);
                insertedRows++;
                log.info(
                        "INSERT INTO meter_readings (uuid, nmi, timestamp, consumption) VALUES ('{}', '{}', '{}', {});",
                        data.getId(), data.getNmi(), data.getTimestamp(), data.getConsumption());
            } catch (DataIntegrityViolationException ex) {
                skippedRows++;
                log.warn(
                        "Skipping duplicate/constraint-violating row. uuid={}, nmi={}, timestamp={}, consumption={}, reason={}",
                        data.getId(), data.getNmi(), data.getTimestamp(), data.getConsumption(),
                        ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage());
            } catch (Exception ex) {
                failedRows++;
                log.error(
                        "Skipping row due to unexpected persistence error. uuid={}, nmi={}, timestamp={}, consumption={}",
                        data.getId(), data.getNmi(), data.getTimestamp(), data.getConsumption(), ex);
            }
        }

        return new ImportCounters(insertedRows, skippedRows, failedRows);
    }

    private record ImportCounters(int insertedRows, int skippedRows, int failedRows) {
    }
}
