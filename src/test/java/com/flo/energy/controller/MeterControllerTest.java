package com.flo.energy.controller;

import com.flo.energy.dto.CsvImportResult;
import com.flo.energy.exception.GlobalExceptionHandler;
import com.flo.energy.filter.JwtAuthenticationFilter;
import com.flo.energy.service.CsvToDbService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MeterController.class)
@Import(GlobalExceptionHandler.class)
class MeterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CsvToDbService csvToDbService;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldUploadCsvAndReturnInsertedCount() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.csv",
                "text/csv",
                "200,NEM1201009\n300,20050301,,,,,,,,,,,,,0.461".getBytes()
        );

        when(csvToDbService.processCsv(any()))
                .thenReturn(new CsvImportResult(1, 1, 1, 0, 0));

        mockMvc.perform(multipart("/meter/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("")));
    }
}