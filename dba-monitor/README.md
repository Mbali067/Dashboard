# DBA Monitor

Reconstructed React + Spring Boot SQL Server monitoring dashboard.

## Requirements
- Java 21 and Maven 3.9+
- Node.js 20+ and npm
- SQL Server reachable over TCP/IP

## Run backend
```powershell
cd backend
mvn spring-boot:run
```
API: http://localhost:8080

## Run frontend
```powershell
cd frontend
npm install
npm run dev
```
Open http://localhost:5173.

Connect using your SQL Server host, TCP port (usually 1433), database (usually master), SQL login and password. Credentials are sent to the local backend per request and are not stored by this app. Never commit real credentials.

## API endpoints
POST `/api/connections/test`
POST `/api/monitoring/overview`
POST `/api/monitoring/hardware-memory`
POST `/api/monitoring/long-running-queries`
POST `/api/monitoring/active-sessions`
POST `/api/monitoring/sql-agent-jobs`
POST `/api/monitoring/database-metrics`
POST `/api/monitoring/missing-indexes`
POST `/api/monitoring/wait-stats`
POST `/api/monitoring/blocking-sessions`
POST `/api/monitoring/top-queries`
POST `/api/monitoring/database-io`
POST `/api/monitoring/backup-status`

All monitoring requests use JSON:
```json
{"server":"localhost","port":1433,"database":"master","username":"YOUR_SQL_USERNAME","password":"YOUR_SQL_PASSWORD"}
```

## Notes
This is a reconstruction from the project details retained in chat, not an exact recovery of every original file. Test the SQL queries on your own SQL Server. Some endpoints need `VIEW SERVER STATE` or (on newer versions) `VIEW SERVER PERFORMANCE STATE`; SQL Agent and backup endpoints also need suitable `msdb` access. Empty results may be normal. SQL Server Express does not include SQL Server Agent.

The API is configured for local development: CORS allows `http://localhost:5173`, and `/api/**` is permitted without authentication. Before production, add authentication, HTTPS, secure credential handling, strict CORS, authorization and audit logging. Queries are diagnostic/read-only.
