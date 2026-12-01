# SmartSeat — AI-Powered College Exam Seat Allocation System

SmartSeat is a responsive React + Vite web application for university examination seat allocation, featuring dedicated **Student** and **Teacher / Exam Cell** portals, an automated checkerboard seat allocation engine, constraint validation, emergency room cancellation & reallocation, PDF/CSV exports, and a grounded Student AI Assistant.

## Tech Stack

- React 18 + Vite
- JavaScript
- React Router DOM
- Plain CSS (no Tailwind CSS)
- Lucide React Icons
- Recharts
- Axios
- jsPDF & SheetJS (`xlsx`)

## Setup & Run Instructions

1. **Install dependencies**
   ```bash
   npm install
   ```

2. **Configure environment (optional)**
   Copy `.env.example` to `.env` if connecting to a FastAPI or Spring Boot backend:
   ```env
   VITE_API_BASE_URL=http://localhost:8000/api
   ```

3. **Start the development server**
   ```bash
   npm run dev
   ```

4. **Build for production**
   ```bash
   npm run build
   ```

## Demo Credentials (Local Demo Only)

> **Note:** These are hardcoded demo-only application login accounts for local demonstration and `DataSeeder` (`SEED_ENABLED=true`). They are not real database or production credentials and cannot be used to access a real database or production system (set `SEED_ENABLED=false` in production).

- **Student Portal**
  - Roll Number: `2400080261`
  - Password: `student123`
- **Teacher / Exam Cell Portal**
  - Email: `examcell@college.edu`
  - Password: `teacher123`

When the backend at `VITE_API_BASE_URL` is offline, SmartSeat automatically operates in **Demo Mode** using realistic local data (760 students, 8 rooms / 628 seats, 6 exams across 3 time slots) without crashing.
