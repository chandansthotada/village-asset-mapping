package com.village.assetmapping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "issue_reports")
public class IssueReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String title;

    @NotBlank
    @Size(max = 1500)
    @Column(nullable = false, length = 1500)
    private String details;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReportSeverity severity;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReportStatus status;

    private Long assetId;

    private LocalDate maintenanceDate;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected IssueReport() {
    }

    public IssueReport(String title, String details, ReportSeverity severity, Long assetId,
                       LocalDate maintenanceDate) {
        this.title = title;
        this.details = details;
        this.severity = severity;
        this.assetId = assetId;
        this.maintenanceDate = maintenanceDate;
        this.status = ReportStatus.OPEN;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }

    public ReportSeverity getSeverity() {
        return severity;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public Long getAssetId() {
        return assetId;
    }

    public LocalDate getMaintenanceDate() {
        return maintenanceDate;
    }

    public void setAssetId(Long assetId) {
        this.assetId = assetId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public void setMaintenanceDate(LocalDate maintenanceDate) {
        this.maintenanceDate = maintenanceDate;
    }
}
