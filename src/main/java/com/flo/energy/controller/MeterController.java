package com.flo.energy.controller;

import com.flo.energy.dto.CsvImportResult;
import com.flo.energy.service.CsvToDbService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/energy")
public class MeterController {

    private final CsvToDbService csvToDbService;

    public MeterController(CsvToDbService csvToDbService) {
        this.csvToDbService = csvToDbService;
    }

    @PostMapping("/upload")
    public ResponseEntity<CsvImportResult> upload(@RequestParam("file") MultipartFile file) {
        CsvImportResult result = csvToDbService.processCsv(file);
        return ResponseEntity.ok(result);
    }
}
