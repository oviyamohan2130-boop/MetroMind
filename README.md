# Metro Intelligence — Smart Metro Simulation & Predictive Optimization Platform

> **Status:** Hour 0–2 Setup & Contract Blueprint (24-Hour National Hackathon).
> **Data Disclaimer:** Uses **simulated demo data only**. Not connected to real Chennai Metro or any live railway infrastructure.

## Repository Structure

```text
metro-intelligence/
├── frontend/       # React 19 + Vite + Tailwind CSS + Axios + Recharts + Lucide + Custom SVG
├── backend/        # Java 21 + Spring Boot (Web, JPA, Validation, RestClient) + MySQL 8
├── ai-service/     # Python 3.11+ + FastAPI + Scikit-learn + Pandas + NumPy + Joblib
├── docs/           # Architecture, DB schema, API, JSON, ML, optimization, roadmap
├── .env.example
└── README.md
```

## Documentation Index

1. [System Architecture](docs/SYSTEM_ARCHITECTURE.md)
2. [Database Schema (MySQL 8)](docs/DATABASE_SCHEMA.md)
3. [REST API Contracts](docs/API_CONTRACTS.md)
4. [Shared JSON Data Contracts](docs/JSON_DATA_CONTRACTS.md)
5. [AI/ML Integration Contract](docs/ML_INTEGRATION.md)
6. [Optimization Engine Design](docs/OPTIMIZATION_DESIGN.md)
7. [24-Hour Implementation Roadmap](docs/IMPLEMENTATION_ROADMAP.md)

## Local Ports

| Service | URL |
|---|---|
| Frontend (Vite) | `http://localhost:5173` |
| Backend (Spring Boot) | `http://localhost:8080/api` |
| Database (MySQL 8) | `localhost:3306/metro_intelligence` |
| AI/ML Service (FastAPI) | `http://localhost:8000` |

## Environment Note (Local Windows Setup)

JDK 21 is installed at `C:\Program Files\Java\jdk-21`, and Maven 3.9.11 is at `C:\Maven\apache-maven-3.9.11\bin\mvn`. If `java -version` prints Java 17, set `JAVA_HOME=C:\Program Files\Java\jdk-21` before building `backend/`.

## Quickstart Templates (To Be Activated in Hour 2–6)

1. Copy `.env.example` to `.env` and fill in your local MySQL credentials.
2. Create the MySQL database `metro_intelligence` (reference DDL: `backend/src/main/resources/schema-reference.sql`).
3. Start backend: `cd backend && mvn spring-boot:run`
4. Start AI service: `cd ai-service && uvicorn app:app --reload --port 8000`
5. Start frontend: `cd frontend && npm install && npm run dev`
