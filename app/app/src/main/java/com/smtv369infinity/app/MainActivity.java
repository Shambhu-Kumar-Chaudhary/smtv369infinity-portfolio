package com.smtv369infinity.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextView tvLabOutput;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String selectedSku = "SKU-1";
    private int orderQty = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvLabOutput = findViewById(R.id.tv_lab_output);

        Button btnSecurity = findViewById(R.id.btn_security);
        Button btnTransactions = findViewById(R.id.btn_transactions);
        Button btnEarn = findViewById(R.id.btn_earn);
        Button btnLedger = findViewById(R.id.btn_ledger);
        Button btnOrders = findViewById(R.id.btn_orders);
        Button btnGst = findViewById(R.id.btn_gst);
        Button btnFullstackBilling = findViewById(R.id.btn_fullstack_billing);

        btnSecurity.setOnClickListener(v ->
            sendRequest("GET", "http://127.0.0.1:3000/api/labs/orders/history", null, "1. PostgreSQL Order History")
        );

        btnTransactions.setOnClickListener(v -> {
            try {
                startActivity(new Intent(MainActivity.this, TransactionActivity.class));
            } catch (Exception e) {
                sendRequest("GET", "http://127.0.0.1:3000/api/health", null, "2. Transaction API Center");
            }
        });

        btnEarn.setOnClickListener(v -> {
            selectedSku = selectedSku.equals("SKU-1") ? "SKU-2" : "SKU-1";
            orderQty = (orderQty % 5) + 1;
            tvLabOutput.setText(
                "3. Earn & Referral Links / Order Config\n" +
                "- Brand: SMTV369Infinity\n" +
                "- Entity: Shambhu Mobility & Tech Ventures\n" +
                "- Updated SKU: " + selectedSku + " | Qty: " + orderQty + "\n" +
                "- Tap [5. E-commerce Orders] to submit this order."
            );
        });

        btnLedger.setOnClickListener(v ->
            sendRequest("GET", "http://127.0.0.1:3000/api/labs/ledger", null, "4. Double Entry Ledger")
        );

        btnOrders.setOnClickListener(v -> {
            String body = "{\"sku\":\"" + selectedSku + "\",\"qty\":" + orderQty + ",\"customer\":\"SMTV369 Commercial Client\"}";
            sendRequest("POST", "http://127.0.0.1:3000/api/labs/orders/create", body, "5. E-commerce Orders");
        });

        btnGst.setOnClickListener(v ->
            sendRequest("GET", "http://127.0.0.1:3000/api/labs/gst", null, "6. GST Billings")
        );

        btnFullstackBilling.setOnClickListener(v ->
            sendRequest("GET", "http://127.0.0.1:3000/api/labs/fullstack_billing", null, "7. Full Stack Billing App")
        );
    }

    private void sendRequest(String method, String endpointUrl, String jsonBody, String title) {
        tvLabOutput.setText("[" + title + "] Running " + method + "...");
        executor.execute(() -> {
            String result;
            HttpURLConnection conn = null;
            try {
                URL url = new URL(endpointUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/json");

                if (jsonBody != null) {
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    byte[] raw = jsonBody.getBytes(StandardCharsets.UTF_8);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(raw);
                    }
                }

                int code = conn.getResponseCode();
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                        code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(),
                        StandardCharsets.UTF_8
                    )
                );
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                reader.close();
                result = "[" + title + " | HTTP " + code + "]\n" + prettyJson(sb.toString().trim());
            } catch (Exception e) {
                result = "[" + title + " | Connection Notice]\n" +
                         "Check Rust server (:3000) & adb reverse.\n" +
                         "Detail: " + e.getMessage();
            } finally {
                if (conn != null) conn.disconnect();
            }
            final String finalText = result;
            runOnUiThread(() -> tvLabOutput.setText(finalText));
        });
    }

    private String prettyJson(String raw) {
        StringBuilder out = new StringBuilder();
        int indent = 0;
        boolean inQuotes = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '"' && (i == 0 || raw.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
                out.append(c);
            } else if (!inQuotes) {
                if (c == '{' || c == '[') {
                    out.append(c).append('\n');
                    indent++;
                    appendIndent(out, indent);
                } else if (c == '}' || c == ']') {
                    out.append('\n');
                    indent = Math.max(0, indent - 1);
                    appendIndent(out, indent);
                    out.append(c);
                } else if (c == ',') {
                    out.append(c).append('\n');
                    appendIndent(out, indent);
                } else if (c == ':') {
                    out.append(": ");
                } else if (!Character.isWhitespace(c)) {
                    out.append(c);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private void appendIndent(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) {
            sb.append("  ");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}