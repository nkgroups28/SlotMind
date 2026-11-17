# SlotMind – AI Re-Scheduling Engine

SlotMind is an AI-assisted appointment rescheduling system built for clinics.

When a provider becomes unavailable or a slot is cancelled, SlotMind identifies affected appointments, generates alternative scheduling recommendations, and presents them for front-desk approval.

## Key Features

- Appointment and provider management
- Slot availability and cancellation management
- AI-assisted rescheduling recommendations using Gemini
- Rule-based fallback scheduling
- Automatic rescheduling workflow on provider unavailability
- Human approval before applying a recommendation
- Transactional booking updates to prevent double booking
- Dashboard for appointments, providers, slots, and suggestions

## Technology Stack

**Backend**
- Java
- Spring Boot
- Spring Data JPA
- PostgreSQL
- Gemini API

**Frontend**
- Angular
- TypeScript
- HTML and CSS

## Project Structure

- `backend/` – Spring Boot REST API
- `frontend/` – Angular application

## Local Setup

### Backend

1. Configure PostgreSQL and create the `hackathon` database.
2. Set the environment variables `DB_PASSWORD` and `GEMINI_API_KEY`.
3. Open the backend folder and run:

   `./mvnw spring-boot:run`

   On Windows:

   `.\mvnw.cmd spring-boot:run`

Backend runs on `http://localhost:8081`.

### Frontend

1. Open the frontend folder.
2. Install dependencies:

   `npm install`

3. Start Angular:

   `npm start`

Frontend runs on `http://localhost:4200`.

## Important

Never commit API keys, database passwords, or other credentials.
