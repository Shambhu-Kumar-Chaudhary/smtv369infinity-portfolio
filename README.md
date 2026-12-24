# SMTV369Infinity — Commercial ERP & E-Commerce System

Project workspace for *Shambhu Mobility & Tech Ventures* (SMTV369Infinity).

## Structure
- app/ — Android client (com.smtv369infinity.app)
- server/ — Rust (Axum + SQLx) backend service and /dashboard view
- commercial_labs/ — Ledger, orders, and GST calculation modules
- docs/ — Architecture notes and API documentation
- tests/ — Verification scripts and test notes

## Quick Commands (Windows CMD)
- Start server: cd /d "C:\Users\USER\smtv369infinity\server" && cargo run
- Build Android debug APK: cd /d "C:\Users\USER\smtv369infinity\app" && gradlew.bat assembleDebug --warning-mode=none
-