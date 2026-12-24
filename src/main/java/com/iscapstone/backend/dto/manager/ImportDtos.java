package com.iscapstone.backend.dto.manager;

import com.iscapstone.backend.entity.OrderSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public final class ImportDtos {
    private ImportDtos() {}

    public record ImportPreviewRequest(
            @NotNull OrderSource source,
            @NotBlank(message = "CSV content is required") String csvContent
    ) {}

    public record ImportRowDto(
            int rowNumber,
            String recipientName,
            String deliveryAddress,
            double coordX,
            double coordY,
            double weightKg,
            String timeWindowStart,
            String timeWindowEnd,
            List<String> errors,
            boolean valid
    ) {}

    public record ImportPreviewResponse(
            OrderSource source,
            int totalRows,
            int validCount,
            int invalidCount,
            List<ImportRowDto> rows
    ) {}

    public record ConfirmImportRequest(
            @NotNull OrderSource source,
            @NotEmpty(message = "At least one valid row is required") List<ImportRowDto> validRows
    ) {}
}
