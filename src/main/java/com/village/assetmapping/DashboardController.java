package com.village.assetmapping;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final AssetRepository assets;
    private final IssueReportRepository reports;

    public DashboardController(AssetRepository assets, IssueReportRepository reports) {
        this.assets = assets;
        this.reports = reports;
    }

    @GetMapping
    public DashboardSummary summary() {
        return new DashboardSummary(
                assets.count(),
                assets.countByCondition(AssetCondition.GOOD),
                assets.countByCondition(AssetCondition.NEEDS_REPAIR),
                assets.countByCondition(AssetCondition.DAMAGED),
                reports.countByStatus(ReportStatus.OPEN),
                reports.countByStatus(ReportStatus.IN_PROGRESS),
                reports.countByStatus(ReportStatus.RESOLVED));
    }

    public record DashboardSummary(long totalAssets, long goodConditionAssets, long needsRepairAssets,
                                   long damagedAssets, long openReports, long inProgressReports,
                                   long resolvedReports) {
    }
}
