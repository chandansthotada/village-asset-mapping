package com.village.assetmapping;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/assets")
@Validated
public class AssetController {

    private final AssetRepository assets;
    private final IssueReportRepository reports;

    public AssetController(AssetRepository assets, IssueReportRepository reports) {
        this.assets = assets;
        this.reports = reports;
    }

    @GetMapping
    public List<AssetResponse> list() {
        return assets.findAll().stream().map(AssetResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssetResponse create(@Valid @RequestBody AssetRequest request) {
        Asset saved = assets.save(new Asset(request.name(), request.category(), request.description(),
                request.latitude(), request.longitude(), request.condition()));
        return AssetResponse.from(saved);
    }

    @PutMapping("/{id}")
    public AssetResponse update(@PathVariable Long id, @Valid @RequestBody AssetRequest request) {
        Asset asset = assets.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found"));
        asset.update(request.name(), request.category(), request.description(), request.latitude(),
                request.longitude(), request.condition());
        return AssetResponse.from(assets.save(asset));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        if (!assets.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found");
        }
        reports.findByAssetId(id).forEach(report -> report.setAssetId(null));
        assets.deleteById(id);
    }

    public record AssetRequest(
            @NotBlank @Size(max = 120) String name,
            @NotNull AssetCategory category,
            @Size(max = 1000) String description,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @NotNull AssetCondition condition) {
    }

    public record AssetResponse(Long id, String name, AssetCategory category, String description,
                                Double latitude, Double longitude, AssetCondition condition,
                                LocalDateTime createdAt) {
        static AssetResponse from(Asset asset) {
            return new AssetResponse(asset.getId(), asset.getName(), asset.getCategory(),
                    asset.getDescription(), asset.getLatitude(), asset.getLongitude(),
                    asset.getCondition(), asset.getCreatedAt());
        }
    }
}
