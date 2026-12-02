const CATEGORY_LABELS = {
    WATER_RESOURCE: "Water resources",
    ROAD_BRIDGE: "Roads & bridges",
    SCHOOL_HEALTH: "Schools & health",
    AGRICULTURE: "Agriculture",
    PUBLIC_BUILDING: "Public buildings",
    STREETLIGHT: "Streetlights",
    DRAINAGE: "Drainage"
};
const CATEGORY_ICONS = {
    WATER_RESOURCE: "◉",
    ROAD_BRIDGE: "↗",
    SCHOOL_HEALTH: "⌂",
    AGRICULTURE: "♧",
    PUBLIC_BUILDING: "▤",
    STREETLIGHT: "☼",
    DRAINAGE: "≋"
};
const CONDITION_LABELS = { GOOD: "Good", NEEDS_REPAIR: "Needs repair", DAMAGED: "Damaged" };
const CONDITION_CLASSES = { GOOD: "condition-good", NEEDS_REPAIR: "condition-repair", DAMAGED: "condition-damaged" };
const STATUS_LABELS = { OPEN: "Open", IN_PROGRESS: "In progress", RESOLVED: "Resolved" };
const STATUS_CLASSES = { OPEN: "badge-open", IN_PROGRESS: "badge-progress", RESOLVED: "badge-resolved" };

const state = { assets: [], reports: [], map: null, markers: null, toastTimer: null, showAllReports: false };
const categoryFilter = document.getElementById("category-filter");
const assetCategory = document.getElementById("asset-category");

Object.entries(CATEGORY_LABELS).forEach(([value, label]) => {
    categoryFilter.add(new Option(label, value));
    assetCategory.add(new Option(label, value));
});

document.getElementById("today-label").textContent = new Intl.DateTimeFormat(undefined, {
    weekday: "short", month: "short", day: "numeric"
}).format(new Date());

function showToast(message, isError = false) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.classList.toggle("error", isError);
    toast.classList.add("visible");
    window.clearTimeout(state.toastTimer);
    state.toastTimer = window.setTimeout(() => toast.classList.remove("visible"), 3200);
}

async function api(path, options = {}) {
    const response = await fetch(path, {
        ...options,
        headers: { "Content-Type": "application/json", ...(options.headers || {}) }
    });
    if (!response.ok) {
        let message = `Request failed (${response.status})`;
        try {
            const body = await response.json();
            message = body.message || body.error || message;
            if (body.errors) message = Object.values(body.errors).join(" ");
        } catch {
            // Keep the HTTP status message when the server does not return JSON.
        }
        throw new Error(message);
    }
    if (response.status === 204) return null;
    return response.json();
}

function initMap() {
    if (!window.L) {
        document.getElementById("map").innerHTML =
            '<div class="empty-state">Map library could not be loaded. Check your internet connection.</div>';
        return;
    }
    state.map = L.map("map", { scrollWheelZoom: false }).setView([20.5937, 78.9629], 5);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(state.map);
    state.markers = L.featureGroup().addTo(state.map);
    state.map.on("click", event => {
        document.getElementById("asset-latitude").value = event.latlng.lat.toFixed(6);
        document.getElementById("asset-longitude").value = event.latlng.lng.toFixed(6);
        document.getElementById("asset-dialog").showModal();
        document.getElementById("asset-name").focus();
    });
}

function conditionColor(condition) {
    return { GOOD: "#5b9b70", NEEDS_REPAIR: "#d19b4f", DAMAGED: "#c66556" }[condition] || "#5b9b70";
}

function renderMap() {
    if (!state.markers || !state.map) return;
    state.markers.clearLayers();
    state.assets.forEach(asset => {
        const icon = L.divIcon({
            className: "",
            html: `<div class="map-marker" style="background:${conditionColor(asset.condition)}"></div>`,
            iconSize: [15, 15],
            iconAnchor: [7, 7]
        });
        const marker = L.marker([asset.latitude, asset.longitude], { icon });
        marker.bindPopup(`<div class="map-popup"><strong>${escapeHtml(asset.name)}</strong><span>${escapeHtml(CATEGORY_LABELS[asset.category] || asset.category)} · ${escapeHtml(CONDITION_LABELS[asset.condition] || asset.condition)}</span></div>`);
        marker.addTo(state.markers);
    });
    if (state.assets.length) {
        state.map.fitBounds(state.markers.getBounds().pad(0.18), { maxZoom: 15 });
    }
}

function escapeHtml(value = "") {
    return String(value).replace(/[&<>"']/g, character => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}

function renderSummary(summary) {
    document.getElementById("total-assets").textContent = summary.totalAssets;
    document.getElementById("good-assets").textContent = summary.goodConditionAssets;
    document.getElementById("attention-assets").textContent = summary.needsRepairAssets + summary.damagedAssets;
    document.getElementById("damaged-assets").textContent = summary.damagedAssets;
    document.getElementById("repair-assets").textContent = summary.needsRepairAssets;
    document.getElementById("open-reports").textContent = summary.openReports;
    document.getElementById("progress-reports").textContent = summary.inProgressReports;
    document.getElementById("nav-open-count").textContent = summary.openReports;
    document.getElementById("good-percent").textContent = summary.totalAssets
        ? `${Math.round(summary.goodConditionAssets * 100 / summary.totalAssets)}%`
        : "0%";
    document.getElementById("mapped-count").textContent = summary.totalAssets;
}

function formatDate(value) {
    if (!value) return "—";
    return new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric", year: "numeric" })
        .format(new Date(value));
}

function formatRelativeDate(value) {
    if (!value) return "";
    const elapsed = Math.max(0, Date.now() - new Date(value).getTime());
    const minutes = Math.floor(elapsed / 60000);
    if (minutes < 1) return "Just now";
    if (minutes < 60) return `${minutes}m ago`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours}h ago`;
    const days = Math.floor(hours / 24);
    return days < 7 ? `${days}d ago` : formatDate(value);
}

function formatShortDate(value) {
    if (!value) return "";
    return new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric" })
        .format(new Date(`${value}T00:00:00`));
}

function renderAssets() {
    const query = document.getElementById("asset-search").value.trim().toLowerCase();
    const category = categoryFilter.value;
    const filtered = state.assets.filter(asset =>
        (!category || asset.category === category) &&
        (!query || `${asset.name} ${asset.description || ""} ${CATEGORY_LABELS[asset.category] || ""}`.toLowerCase().includes(query))
    );
    document.getElementById("inventory-total").textContent = state.assets.length;
    document.getElementById("table-count").textContent =
        `Showing ${filtered.length}${filtered.length === state.assets.length ? "" : ` of ${state.assets.length}`} assets`;
    const tbody = document.getElementById("asset-table");
    if (!filtered.length) {
        tbody.innerHTML = `<tr><td colspan="6" class="empty-state">${state.assets.length ? "No assets match your search." : "No assets yet. Add the first asset to start your village map."}</td></tr>`;
        return;
    }
    tbody.innerHTML = filtered.map(asset => `
        <tr>
            <td><div class="asset-name-cell"><span class="asset-icon">${CATEGORY_ICONS[asset.category] || "⌖"}</span><span>${escapeHtml(asset.name)}${asset.description ? `<small class="asset-description">${escapeHtml(asset.description)}</small>` : ""}</span></div></td>
            <td class="category-cell">${escapeHtml(CATEGORY_LABELS[asset.category] || asset.category)}</td>
            <td><span class="condition-badge ${CONDITION_CLASSES[asset.condition] || ""}">${escapeHtml(CONDITION_LABELS[asset.condition] || asset.condition)}</span></td>
            <td>${Number(asset.latitude).toFixed(4)}, ${Number(asset.longitude).toFixed(4)}</td>
            <td>${formatDate(asset.createdAt)}</td>
            <td class="action-cell"><button class="row-action" data-edit="${asset.id}" aria-label="Edit ${escapeHtml(asset.name)}">Edit</button><button class="row-action delete" data-delete="${asset.id}" aria-label="Delete ${escapeHtml(asset.name)}">Delete</button></td>
        </tr>`).join("");
}

function renderReports() {
    const container = document.getElementById("report-list");
    const allReports = [...state.reports].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    const reports = state.showAllReports ? allReports : allReports.slice(0, 4);
    if (!reports.length) {
        container.innerHTML = '<div class="empty-state">No issue reports yet. Community-reported issues will appear here.</div>';
    } else {
        container.innerHTML = reports.map(report => {
            const asset = state.assets.find(item => item.id === report.assetId);
            return `<div class="report-item">
                <span class="report-symbol ${report.severity === "HIGH" ? "severity-high" : ""}">!</span>
                <div class="report-copy"><strong title="${escapeHtml(report.title)}">${escapeHtml(report.title)}</strong><small>${asset ? escapeHtml(asset.name) : "Village-wide"} · ${escapeHtml(report.severity.toLowerCase())} priority${report.maintenanceDate ? ` · Due ${formatShortDate(report.maintenanceDate)}` : ""}</small></div>
                <div class="report-meta"><span class="report-time">${formatRelativeDate(report.createdAt)}</span><select class="status-badge ${STATUS_CLASSES[report.status] || ""}" data-report-status="${report.id}" aria-label="Update status for ${escapeHtml(report.title)}">${Object.entries(STATUS_LABELS).map(([value, label]) => `<option value="${value}" ${report.status === value ? "selected" : ""}>${label}</option>`).join("")}</select><input class="report-date-input" type="date" value="${report.maintenanceDate || ""}" data-report-schedule="${report.id}" aria-label="Set maintenance date for ${escapeHtml(report.title)}"></div>
            </div>`;
        }).join("");
    }
    const reportButton = document.getElementById("view-all-reports");
    reportButton.textContent = state.showAllReports
        ? "Show recent reports ←"
        : state.reports.length > 4 ? `View all ${state.reports.length} reports →` : "View issue reports →";
}

function refreshReportAssetOptions(selectedId = "") {
    const select = document.getElementById("report-asset");
    select.innerHTML = '<option value="">Not linked to an asset</option>' +
        state.assets.map(asset => `<option value="${asset.id}" ${String(asset.id) === String(selectedId) ? "selected" : ""}>${escapeHtml(asset.name)}</option>`).join("");
}

async function loadData() {
    try {
        const [assets, reports, summary] = await Promise.all([
            api("/api/assets"), api("/api/reports"), api("/api/dashboard")
        ]);
        state.assets = assets;
        state.reports = reports;
        renderSummary(summary);
        renderAssets();
        renderReports();
        renderMap();
        refreshReportAssetOptions();
    } catch (error) {
        showToast(error.message || "Could not load village data.", true);
        document.getElementById("asset-table").innerHTML =
            '<tr><td colspan="6" class="empty-state">Could not load assets. Refresh the page to try again.</td></tr>';
    }
}

function openAssetDialog(asset) {
    const form = document.getElementById("asset-form");
    form.reset();
    document.getElementById("asset-id").value = asset ? asset.id : "";
    document.getElementById("asset-dialog-title").textContent = asset ? "Edit village asset" : "Add a village asset";
    document.getElementById("save-asset-button").textContent = asset ? "Save changes" : "Save asset";
    if (asset) {
        document.getElementById("asset-name").value = asset.name;
        document.getElementById("asset-category").value = asset.category;
        document.getElementById("asset-condition").value = asset.condition;
        document.getElementById("asset-description").value = asset.description || "";
        document.getElementById("asset-latitude").value = asset.latitude;
        document.getElementById("asset-longitude").value = asset.longitude;
    }
    document.getElementById("asset-dialog").showModal();
}

document.getElementById("add-asset-top").addEventListener("click", () => openAssetDialog());
document.getElementById("add-asset-bottom").addEventListener("click", () => openAssetDialog());
document.getElementById("report-issue-button").addEventListener("click", () => {
    document.getElementById("report-form").reset();
    refreshReportAssetOptions();
    document.getElementById("report-dialog").showModal();
});
document.querySelectorAll("[data-close]").forEach(button => button.addEventListener("click", () => {
    document.getElementById(button.dataset.close).close();
}));

document.getElementById("asset-form").addEventListener("submit", async event => {
    event.preventDefault();
    const id = document.getElementById("asset-id").value;
    const payload = {
        name: document.getElementById("asset-name").value.trim(),
        category: document.getElementById("asset-category").value,
        condition: document.getElementById("asset-condition").value,
        description: document.getElementById("asset-description").value.trim(),
        latitude: Number(document.getElementById("asset-latitude").value),
        longitude: Number(document.getElementById("asset-longitude").value)
    };
    const submit = document.getElementById("save-asset-button");
    submit.disabled = true;
    try {
        await api(id ? `/api/assets/${id}` : "/api/assets", {
            method: id ? "PUT" : "POST", body: JSON.stringify(payload)
        });
        document.getElementById("asset-dialog").close();
        await loadData();
        showToast(id ? "Asset updated." : "Asset added to your village map.");
    } catch (error) {
        showToast(error.message || "Could not save this asset.", true);
    } finally {
        submit.disabled = false;
    }
});

document.getElementById("report-form").addEventListener("submit", async event => {
    event.preventDefault();
    const assetId = document.getElementById("report-asset").value;
    const payload = {
        title: document.getElementById("report-title").value.trim(),
        details: document.getElementById("report-details").value.trim(),
        severity: document.getElementById("report-severity").value,
        assetId: assetId ? Number(assetId) : null,
        maintenanceDate: document.getElementById("report-maintenance-date").value || null
    };
    const submit = document.getElementById("save-report-button");
    submit.disabled = true;
    try {
        await api("/api/reports", { method: "POST", body: JSON.stringify(payload) });
        document.getElementById("report-dialog").close();
        await loadData();
        showToast("Issue report submitted.");
    } catch (error) {
        showToast(error.message || "Could not submit the report.", true);
    } finally {
        submit.disabled = false;
    }
});

document.getElementById("asset-search").addEventListener("input", renderAssets);
categoryFilter.addEventListener("change", renderAssets);
document.getElementById("asset-table").addEventListener("click", async event => {
    const editButton = event.target.closest("[data-edit]");
    const deleteButton = event.target.closest("[data-delete]");
    if (editButton) {
        const asset = state.assets.find(item => item.id === Number(editButton.dataset.edit));
        if (asset) openAssetDialog(asset);
    }
    if (deleteButton) {
        const asset = state.assets.find(item => item.id === Number(deleteButton.dataset.delete));
        if (!asset || !window.confirm(`Delete "${asset.name}" from the asset inventory?`)) return;
        try {
            await api(`/api/assets/${asset.id}`, { method: "DELETE" });
            await loadData();
            showToast("Asset deleted.");
        } catch (error) {
            showToast(error.message || "Could not delete this asset.", true);
        }
    }
});

document.getElementById("report-list").addEventListener("change", async event => {
    const select = event.target.closest("[data-report-status]");
    if (select) {
        const report = state.reports.find(item => item.id === Number(select.dataset.reportStatus));
        const previousStatus = report?.status;
        try {
            await api(`/api/reports/${select.dataset.reportStatus}/status`, {
                method: "PATCH", body: JSON.stringify({ status: select.value })
            });
            await loadData();
            showToast("Report status updated.");
        } catch (error) {
            if (previousStatus) select.value = previousStatus;
            showToast(error.message || "Could not update report status.", true);
        }
        return;
    }
    const dateInput = event.target.closest("[data-report-schedule]");
    if (!dateInput) return;
    const report = state.reports.find(item => item.id === Number(dateInput.dataset.reportSchedule));
    const previousDate = report?.maintenanceDate || "";
    try {
        await api(`/api/reports/${dateInput.dataset.reportSchedule}/schedule`, {
            method: "PATCH",
            body: JSON.stringify({ maintenanceDate: dateInput.value || null })
        });
        await loadData();
        showToast(dateInput.value ? "Maintenance date saved." : "Maintenance date cleared.");
    } catch (error) {
        dateInput.value = previousDate;
        showToast(error.message || "Could not update the maintenance date.", true);
    }
});

document.getElementById("view-all-reports").addEventListener("click", () => {
    state.showAllReports = !state.showAllReports;
    renderReports();
});

initMap();
loadData();
