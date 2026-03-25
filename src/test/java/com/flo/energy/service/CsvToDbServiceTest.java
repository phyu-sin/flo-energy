package com.flo.energy.service;

import com.flo.energy.dto.CsvImportResult;
import com.flo.energy.entity.MeterData;
import com.flo.energy.repository.MeterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CsvToDbServiceTest {

    @Mock
    private MeterRepository repository;

    @InjectMocks
    private CsvToDbService service;

    @Test
    void shouldProcessValidCsvAndPersistRows() {
        String content = String.join("\n",
                "100,NEM12,200506081149,UNITEDDP,NEMMCO",
                "200,NEM1201009,E1E2,1,E1,N1,01009,kWh,30,20050610",
                "300,20050301,0,0,0,0,0,0,0,0,0,0,0,0,0.461,0.810,0.568,1.234,1.353,1.507,1.344,1.773,0.848,1.271,0.895,1.327,1.013,1.793,0.988,0.985,0.876,0.555,0.760,0.938,0.566,0.512,0.970,0.760,0.731,0.615,0.886,0.531,0.774,0.712,0.598,0.670,0.587,0.657,0.345,0.231,A,,,20050310121004,20050310182204\r\n");

        MockMultipartFile file = new MockMultipartFile("file", "nem12.csv", "text/csv", content.getBytes());

        CsvImportResult result = service.processCsv(file);

        ArgumentCaptor<List<MeterData>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository, times(1)).saveAllAndFlush(captor.capture());
        assertThat(result.insertedRows()).isEqualTo(1);
        assertThat(result.validRows()).isEqualTo(1);
        assertThat(result.skippedRows()).isZero();
        assertThat(captor.getValue()).hasSize(1);

        MeterData saved = captor.getValue().get(0);
        assertThat(saved.getNmi()).isEqualTo("NEM1201009");
        assertThat(saved.getConsumption()).isEqualTo(0.461d);
        assertThat(saved.getTimestamp()).isEqualTo(LocalDateTime.of(2005, 3, 1, 0, 0));
        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void shouldReturnZeroCountsForEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);

        CsvImportResult result = service.processCsv(file);

        assertThat(result.totalRows()).isZero();
        assertThat(result.validRows()).isZero();
        assertThat(result.insertedRows()).isZero();
        assertThat(result.skippedRows()).isZero();
        assertThat(result.failedRows()).isZero();
        verifyNoInteractions(repository);
    }

    @Test
    void shouldSkipInvalid300RecordAndContinue() {
        String content = String.join("\n",
                "200,NEM1201009,E1E2,1,E1,N1,01009,kWh,30,20050610",
                "300,20050301,0,0",
                "300,20050302,0,0,0,0,0,0,0,0,0,0,0,0,0.500");
        MockMultipartFile file = new MockMultipartFile("file", "bad.csv", "text/csv", content.getBytes());

        CsvImportResult result = service.processCsv(file);

        ArgumentCaptor<List<MeterData>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository, times(1)).saveAllAndFlush(captor.capture());
        assertThat(result.totalRows()).isEqualTo(3);
        assertThat(result.validRows()).isEqualTo(1);
        assertThat(result.insertedRows()).isEqualTo(1);
        assertThat(result.skippedRows()).isEqualTo(1);
        assertThat(result.failedRows()).isZero();
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).getTimestamp()).isEqualTo(LocalDateTime.of(2005, 3, 2, 0, 0));
    }
}
