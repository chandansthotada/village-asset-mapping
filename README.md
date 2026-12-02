# Village Asset Mapping System

A Java full-stack application for mapping village infrastructure, tracking asset condition, and coordinating maintenance issues.

## What is included

- **Frontend:** Responsive HTML, CSS, and JavaScript dashboard, inventory, map, and reporting forms.
- **Backend:** Java 17 and Spring Boot REST API with validation.
- **Database:** Spring Data JPA and file-backed H2 database. The application creates the database tables automatically; no separate database server or setup is required.
- **Map:** Leaflet with OpenStreetMap tiles.

## Requirements

Install:

1. **Java JDK 17 or newer.** Verify in PowerShell or a VS Code terminal:
   ```powershell
   java -version
   ```
2. **Apache Maven 3.8 or newer.** Verify:
   ```powershell
   mvn -version
   ```

If either command is not recognized, install the missing software and restart VS Code so it can find the updated PATH.

## Run on Windows

1. Open this project folder in VS Code:
   `C:\Users\Chandan  s thotada\OneDrive\Desktop\Village_map`
2. Open **Terminal → New Terminal**.
3. Start the application:
   ```powershell
   mvn spring-boot:run
   ```
   When Spring Boot is ready, the app opens **http://localhost:8080** in your default browser. If it does not, open that address manually.
4. Leave this terminal open while using the app.
5. To stop the application, focus the terminal and press **Ctrl+C**.

The first run downloads Java dependencies and can take a few minutes. Later starts are faster.

## Use the application

- Click **Add asset** to create an asset. Choose a category and condition, then enter coordinates or click a location on the map.
- Use the inventory search and category filter to find records. Choose **Edit** or **Delete** on a row to manage an asset.
- Click **Report issue** to submit an issue, set its priority, link it to an asset, and optionally choose a planned maintenance date.
- Use the report status menu to move an issue through **Open**, **In progress**, and **Resolved**. Its planned date can be changed or cleared in the date field.
- The dashboard counts and map update when records change.

The map library and OpenStreetMap tiles are loaded online, so the map needs an internet connection. Asset records and the rest of the application work locally.

## Database and saved data

The database file is `village-assets.mv.db` in the folder from which you start the application. H2 runs inside the Java application, so you do not need to install or start MySQL. JPA creates and updates the `VILLAGE_ASSETS` and `ISSUE_REPORTS` tables on startup.

Records persist when you stop and restart the app. To reset all local data, first stop the app, then delete only `village-assets.mv.db` from the project folder. The app will create a fresh database next time it starts.

## Run tests

In the project terminal:

```powershell
mvn test
```

The tests use a temporary in-memory database and do not change your saved application data.

## Project structure

```text
pom.xml                                      Maven dependencies and build
src/main/java/com/village/assetmapping/     Spring Boot backend and REST API
src/main/resources/application.properties   Database and server configuration
src/main/resources/static/                  Frontend: index.html, styles.css, app.js
src/test/java/com/village/assetmapping/     API tests
```

## REST API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/dashboard` | Dashboard counts |
| `GET` | `/api/assets` | List assets |
| `POST` | `/api/assets` | Create an asset |
| `PUT` | `/api/assets/{id}` | Update an asset |
| `DELETE` | `/api/assets/{id}` | Delete an asset |
| `GET` | `/api/reports` | List issue reports |
| `POST` | `/api/reports` | Submit an issue report |
| `PATCH` | `/api/reports/{id}/status` | Update report status |
| `PATCH` | `/api/reports/{id}/schedule` | Set or clear a maintenance date |



Asset categories: `WATER_RESOURCE`, `ROAD_BRIDGE`, `SCHOOL_HEALTH`, `AGRICULTURE`, `PUBLIC_BUILDING`, `STREETLIGHT`, `DRAINAGE`.

Asset conditions: `GOOD`, `NEEDS_REPAIR`, `DAMAGED`.

Report priorities: `LOW`, `MEDIUM`, `HIGH`. Report statuses: `OPEN`, `IN_PROGRESS`, `RESOLVED`.


Author

Chandan T S GitHub · LinkedIn · Portfolio
