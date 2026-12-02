package com.village.assetmapping;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:village-assets-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class VillageAssetMappingApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AssetRepository assets;

    @Autowired
    private IssueReportRepository reports;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearDatabase() {
        reports.deleteAll();
        assets.deleteAll();
    }

    @Test
    void creatingAssetUpdatesDashboardCounts() throws Exception {
        mockMvc.perform(post("/api/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Community water tank",
                                  "category": "WATER_RESOURCE",
                                  "description": "North side",
                                  "latitude": 13.02,
                                  "longitude": 77.61,
                                  "condition": "GOOD"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Community water tank"));

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssets").value(1))
                .andExpect(jsonPath("$.goodConditionAssets").value(1));
    }

    @Test
    void issueReportsCanMoveThroughMaintenanceStatus() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/reports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Streetlight is out",
                                  "details": "The light near the junction is not working.",
                                  "severity": "HIGH",
                                  "maintenanceDate": "2099-12-31"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.maintenanceDate").value("2099-12-31"))
                .andReturn();
        JsonNode report = objectMapper.readTree(created.getResponse().getContentAsString());

        mockMvc.perform(patch("/api/reports/" + report.get("id").asLong() + "/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"maintenanceDate\":\"2099-12-30\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maintenanceDate").value("2099-12-30"));

        mockMvc.perform(patch("/api/reports/" + report.get("id").asLong() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openReports").value(0))
                .andExpect(jsonPath("$.inProgressReports").value(1));
    }

    @Test
    void deletingAssetUnlinksRatherThanDeletesItsIssueReports() throws Exception {
        Asset asset = assets.save(new Asset("Bridge", AssetCategory.ROAD_BRIDGE, null,
                13.02, 77.61, AssetCondition.NEEDS_REPAIR));
        IssueReport report = reports.save(new IssueReport("Bridge surface damaged",
                "A section needs maintenance.", ReportSeverity.MEDIUM, asset.getId(), null));

        mockMvc.perform(delete("/api/assets/" + asset.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(report.getId()))
                .andExpect(jsonPath("$[0].assetId").doesNotExist());
    }

    @Test
    void rejectsCoordinatesOutsideLatitudeRange() throws Exception {
        mockMvc.perform(post("/api/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Out of range",
                                  "category": "WATER_RESOURCE",
                                  "latitude": 91,
                                  "longitude": 77.61,
                                  "condition": "GOOD"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.latitude").exists());
    }
}
