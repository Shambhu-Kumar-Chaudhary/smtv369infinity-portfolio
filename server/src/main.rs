use axum::{
    extract::State,
    http::StatusCode,
    response::{Html, IntoResponse},
    routing::{get, post},
    Json, Router,
};
use serde::Deserialize;
use serde_json::{json, Value};
use sqlx::{postgres::PgPoolOptions, PgPool, Row};
use std::{env, process::Command};

#[derive(Deserialize)]
struct CreateOrderRequest {
    sku: String,
    qty: i64,
    customer: Option<String>,
}

#[tokio::main]
async fn main() {
    dotenvy::dotenv().ok();
    let db_url = env::var("DATABASE_URL").expect("DATABASE_URL must be set in .env file");

    println!("Connecting to PostgreSQL database...");
    let pool = PgPoolOptions::new()
        .max_connections(5)
        .connect(&db_url)
        .await
        .expect("Failed to connect to the database.");

    sqlx::query(
        "CREATE TABLE IF NOT EXISTS commercial_orders (
            id SERIAL PRIMARY KEY,
            sku TEXT NOT NULL,
            qty BIGINT NOT NULL,
            customer TEXT NOT NULL,
            subtotal_rs DOUBLE PRECISION NOT NULL,
            gst_18_rs DOUBLE PRECISION NOT NULL,
            total_rs DOUBLE PRECISION NOT NULL,
            status TEXT NOT NULL,
            created_at TIMESTAMPTZ DEFAULT NOW()
        )"
    )
    .execute(&pool)
    .await
    .expect("Failed to initialize commercial_orders table.");

    println!("Database connected and commercial_orders table ready!");

    let app = Router::new()
        .route("/api/health", get(health_check))
        .route("/api/add_founder", get(add_founder))
        .route("/api/labs/ledger", get(api_labs_ledger))
        .route("/api/labs/orders", get(api_labs_orders))
        .route("/api/labs/orders/create", post(api_labs_create_order))
        .route("/api/labs/orders/history", get(api_labs_orders_history))
        .route("/api/labs/gst", get(api_labs_gst))
        .route("/api/labs/fullstack_billing", get(api_labs_fullstack_billing))
        .route("/dashboard", get(dashboard_view))
        .with_state(pool);

    let listener = tokio::net::TcpListener::bind("127.0.0.1:3000").await.unwrap();
    println!("SMTV369Infinity Engine is LIVE on http://127.0.0.1:3000");

    axum::serve(listener, app).await.unwrap();
}

async fn health_check() -> &'static str {
    "Welcome to the SMTV369Infinity API! All systems are online."
}

async fn add_founder(State(pool): State<PgPool>) -> &'static str {
    let result = sqlx::query("INSERT INTO users (full_name, profession) VALUES ($1, $2)")
        .bind("Shambhu Kumar Chaudhary")
        .bind("Founder, Shambhu Mobility and Tech Ventures")
        .execute(&pool)
        .await;

    match result {
        Ok(_) => "Success! Your profile has been permanently saved to the PostgreSQL database.",
        Err(_) => "Error: Could not save to database.",
    }
}

fn run_lab_script(script_path: &str) -> Value {
    let out = Command::new("python").arg(script_path).output();
    match out {
        Ok(res) if res.status.success() => {
            let text = String::from_utf8_lossy(&res.stdout).trim().to_string();
            serde_json::from_str::<Value>(&text).unwrap_or_else(|_| json!({
                "status": "ok",
                "output": text
            }))
        }
        Ok(res) => json!({
            "status": "error",
            "stderr": String::from_utf8_lossy(&res.stderr).trim().to_string()
        }),
        Err(err) => json!({
            "status": "error",
            "message": err.to_string()
        }),
    }
}

async fn api_labs_ledger() -> impl IntoResponse {
    Json(run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\double_entry_ledger\ledger.py"))
}

async fn api_labs_orders() -> impl IntoResponse {
    Json(run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\ecommerce_orders\orders.py"))
}

async fn api_labs_create_order(
    State(pool): State<PgPool>,
    Json(payload): Json<CreateOrderRequest>,
) -> impl IntoResponse {
    if payload.qty <= 0 || payload.qty > 1000 {
        return (
            StatusCode::BAD_REQUEST,
            Json(json!({
                "status": "rejected",
                "reason": "Quantity must be between 1 and 1000"
            })),
        );
    }

    let unit_price_rs: f64 = match payload.sku.as_str() {
        "SKU-1" => 999.0,
        "SKU-2" => 1499.0,
        _ => 499.0,
    };
    let subtotal_rs = unit_price_rs * (payload.qty as f64);
    let gst_rs = (subtotal_rs * 0.18 * 100.0).round() / 100.0;
    let total_rs = ((subtotal_rs + gst_rs) * 100.0).round() / 100.0;
    let customer = payload.customer.unwrap_or_else(|| "Walk-in / App Order".to_string());

    let insert_res = sqlx::query(
        "INSERT INTO commercial_orders (sku, qty, customer, subtotal_rs, gst_18_rs, total_rs, status)
         VALUES ($1, $2, $3, $4, $5, $6, $7)
         RETURNING id"
    )
    .bind(&payload.sku)
    .bind(payload.qty)
    .bind(&customer)
    .bind(subtotal_rs)
    .bind(gst_rs)
    .bind(total_rs)
    .bind("CONFIRMED")
    .fetch_one(&pool)
    .await;

    let order_id: i32 = match insert_res {
        Ok(row) => row.try_get("id").unwrap_or(0),
        Err(e) => {
            return (
                StatusCode::INTERNAL_SERVER_ERROR,
                Json(json!({
                    "status": "error",
                    "reason": format!("Database insert failed: {}", e)
                })),
            );
        }
    };

    (
        StatusCode::CREATED,
        Json(json!({
            "status": "CONFIRMED",
            "order_id": order_id,
            "persisted": "postgresql",
            "brand": "SMTV369Infinity",
            "entity": "Shambhu Mobility & Tech Ventures",
            "sku": payload.sku,
            "qty": payload.qty,
            "customer": customer,
            "subtotal_rs": subtotal_rs,
            "gst_18_rs": gst_rs,
            "total_rs": total_rs
        })),
    )
}

async fn api_labs_orders_history(State(pool): State<PgPool>) -> impl IntoResponse {
    let rows = sqlx::query(
        "SELECT id, sku, qty, customer, subtotal_rs, gst_18_rs, total_rs, status
         FROM commercial_orders
         ORDER BY id DESC
         LIMIT 20"
    )
    .fetch_all(&pool)
    .await;

    match rows {
        Ok(list) => {
            let orders: Vec<Value> = list
                .into_iter()
                .map(|r| {
                    json!({
                        "id": r.try_get::<i32, _>("id").unwrap_or(0),
                        "sku": r.try_get::<String, _>("sku").unwrap_or_default(),
                        "qty": r.try_get::<i64, _>("qty").unwrap_or(0),
                        "customer": r.try_get::<String, _>("customer").unwrap_or_default(),
                        "subtotal_rs": r.try_get::<f64, _>("subtotal_rs").unwrap_or(0.0),
                        "gst_18_rs": r.try_get::<f64, _>("gst_18_rs").unwrap_or(0.0),
                        "total_rs": r.try_get::<f64, _>("total_rs").unwrap_or(0.0),
                        "status": r.try_get::<String, _>("status").unwrap_or_default()
                    })
                })
                .collect();
            Json(json!({ "status": "ok", "count": orders.len(), "orders": orders }))
        }
        Err(e) => Json(json!({ "status": "error", "message": e.to_string() })),
    }
}

async fn api_labs_gst() -> impl IntoResponse {
    Json(run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\gst_billing\invoice.py"))
}

async fn api_labs_fullstack_billing() -> impl IntoResponse {
    Json(json!({
        "status": "ok",
        "brand": "SMTV369Infinity",
        "entity": "Shambhu Mobility & Tech Ventures",
        "module": "fullstack_billing_app",
        "ledger": run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\double_entry_ledger\ledger.py"),
        "orders": run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\ecommerce_orders\orders.py"),
        "gst_billing": run_lab_script(r"C:\Users\USER\smtv369infinity\commercial_labs\gst_billing\invoice.py")
    }))
}

async fn dashboard_view() -> Html<&'static str> {
    Html(r#"<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>SMTV369Infinity Commercial Ops Dashboard</title>
  <style>
    body { font-family: Arial, sans-serif; margin: 24px; background: #0f172a; color: #f8fafc; }
    .card { background: #1e293b; border: 1px solid #334155; border-radius: 10px; padding: 16px; margin-bottom: 16px; }
    h1 { margin: 0 0 6px 0; color: #22c55e; }
    pre { background: #020617; padding: 12px; border-radius: 8px; overflow-x: auto; color: #e2e8f0; }
    button { background: #16a34a; color: #fff; border: none; padding: 10px 16px; border-radius: 6px; cursor: pointer; margin-right: 8px; }
  </style>
</head>
<body>
  <h1>SMTV369&#8734; Commercial Operations Console</h1>
  <p>Shambhu Mobility &amp; Tech Ventures — Mobile, Desktop, Projector &amp; macOS Unified Backend</p>
  <div class="card">
    <button onclick="loadData('/api/labs/fullstack_billing', 'out')">Full Stack Billing</button>
    <button onclick="loadData('/api/labs/orders/history', 'out')">PostgreSQL Orders</button>
    <button onclick="loadData('/api/labs/ledger', 'out')">Double Entry Ledger</button>
    <pre id="out">Click a button to load live commercial telemetry...</pre>
  </div>
  <script>
    async function loadData(url, targetId) {
      const res = await fetch(url);
      const data = await res.json();
      document.getElementById(targetId).textContent = JSON.stringify(data, null, 2);
    }
    loadData('/api/labs/fullstack_billing', 'out');
  </script>
</body>
</html>"#)
}