package com.village.assetmapping;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueReportRepository extends JpaRepository<IssueReport, Long> {
    long countByStatus(ReportStatus status);

    List<IssueReport> findByAssetId(Long assetId);
}
