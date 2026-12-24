package com.iscapstone.backend.controller;

import com.iscapstone.backend.dto.ApiResponse;
import com.iscapstone.backend.dto.manager.DeliveryOrderResponse;
import com.iscapstone.backend.dto.manager.ImportDtos.ConfirmImportRequest;
import com.iscapstone.backend.dto.manager.ImportDtos.ImportPreviewRequest;
import com.iscapstone.backend.dto.manager.ImportDtos.ImportPreviewResponse;
import com.iscapstone.backend.entity.OrderSource;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.service.ManagerOperationsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/manager/import")
@RequiredArgsConstructor
@Tag(name = "Manager Dataset Import", description = "Validate and import H1 benchmark instances or CSV files")
public class ManagerImportController {

    private final ManagerOperationsService managerService;

    @PostMapping("/preview")
    @Operation(summary = "Validate raw CSV/H1 text and return per-row validation preview")
    public ResponseEntity<ApiResponse<ImportPreviewResponse>> previewText(
            @Valid @RequestBody ImportPreviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                managerService.previewCsvImport(request.source(), request.csvContent())));
    }

    @PostMapping(value = "/preview-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a CSV/H1 file for validation preview")
    public ResponseEntity<ApiResponse<ImportPreviewResponse>> previewFile(
            @RequestParam(defaultValue = "BENCHMARK_H1") OrderSource source,
            @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file is empty");
        }
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return ResponseEntity.ok(ApiResponse.ok(managerService.previewCsvImport(source, content)));
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILE_READ_ERROR", "Could not read uploaded file");
        }
    }

    @PostMapping("/confirm")
    @Operation(summary = "Save validated rows into delivery orders")
    public ResponseEntity<ApiResponse<List<DeliveryOrderResponse>>> confirmImport(
            @Valid @RequestBody ConfirmImportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Dataset imported", managerService.confirmCsvImport(request)));
    }
}
