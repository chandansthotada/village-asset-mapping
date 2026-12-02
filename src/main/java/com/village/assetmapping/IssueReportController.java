package com.village.assetmapping;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class IssueReportController {

    private final IssueReportRepository reports;
    private final AssetRepository assets;

    public IssueReportController(IssueReportRepository reports, AssetRepository assets) {
        this.reports = reports;
        this.assets = assets;
    }

    @GetMapping
    public List<ReportResponse> list() {
        return reports.findAll().stream()
                .sorted(Comparator.comparing(IssueReport::getCreatedAt).reversed())
                .map(ReportResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse create(@Valid @RequestBody ReportRequest request) {
        if (request.assetId() != null && !assets.existsById(request.assetId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected asset does not exist");
        }
        IssueReport saved = reports.save(new IssueReport(request.title(), request.details(),
                request.severity(), request.assetId(), request.maintenanceDate()));
        return ReportResponse.from(saved);
    }

    @PatchMapping("/{id}/status")
    public ReportResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        IssueReport report = reports.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
        report.setStatus(request.status());
        return ReportResponse.from(reports.save(report));
    }

    @PatchMapping("/{id}/schedule")
    public ReportResponse updateSchedule(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        IssueReport report = reports.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
        report.setMaintenanceDate(request.maintenanceDate());
        return ReportResponse.from(reports.save(report));
    }

    public record ReportRequest(@NotBlank @Size(max = 120) String title,
                                @NotBlank @Size(max = 1500) String details,
                                @NotNull ReportSeverity severity,
                                Long assetId,
                                @FutureOrPresent LocalDate maintenanceDate) {
    }

    public record StatusRequest(@NotNull ReportStatus status) {
    }

    public record ScheduleRequest(@FutureOrPresent LocalDate maintenanceDate) {
    }

    public record ReportResponse(Long id, String title, String details, ReportSeverity severity,
                                 ReportStatus status, Long assetId, LocalDate maintenanceDate,
                                 LocalDateTime createdAt) {
        static ReportResponse from(IssueReport report) {
            return new ReportResponse(report.getId(), report.getTitle(), report.getDetails(),
                    report.getSeverity(), report.getStatus(), report.getAssetId(),
                    report.getMaintenanceDate(), report.getCreatedAt());
        }
    }
}
