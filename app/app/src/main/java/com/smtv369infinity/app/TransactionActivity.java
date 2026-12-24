package com.smtv369infinity.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class TransactionActivity extends AppCompatActivity {

    private EditText etUpiId;
    private EditText etAmount;

    // Elements for controlling layouts and timer
    private LinearLayout layoutForm;
    private LinearLayout layoutDispensing;
    private TextView tvCountdown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction);

        etUpiId = findViewById(R.id.et_upi_id);
        etAmount = findViewById(R.id.et_amount);
        Button btnPayNow = findViewById(R.id.btn_pay_now);
        Button btnSimulateSuccess = findViewById(R.id.btn_simulate_success);

        // Find our new simulation layouts
        layoutForm = findViewById(R.id.layout_form);
        layoutDispensing = findViewById(R.id.layout_dispensing);
        tvCountdown = findViewById(R.id.tv_countdown);

        btnPayNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String upiId = etUpiId.getText().toString().trim();
                String amount = etAmount.getText().toString().trim();

                if (upiId.isEmpty() || amount.isEmpty()) {
                    Toast.makeText(TransactionActivity.this, "Please enter a valid UPI ID and Amount", Toast.LENGTH_SHORT).show();
                } else {
                    startUpiTransaction(upiId, amount);
                }
            }
        });

        btnSimulateSuccess.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String amount = etAmount.getText().toString().trim();
                if (amount.isEmpty()) {
                    amount = "10";
                }
                onPaymentSuccess(amount);
            }
        });
    }

    private void startUpiTransaction(String dynamicUpiId, String dynamicAmount) {
        String payeeName = "Shambhu Mobility and Tech Ventures";
        String transactionNote = "SMTV ATM Simulation";
        String uniqueTransactionRef = "SMTV" + System.currentTimeMillis();

        String upiUriString = "upi://pay?pa=" + dynamicUpiId +
                "&pn=" + payeeName +
                "&tr=" + uniqueTransactionRef +
                "&am=" + dynamicAmount +
                "&cu=INR" +
                "&tn=" + transactionNote;

        Uri uri = Uri.parse(upiUriString);
        Intent upiIntent = new Intent(Intent.ACTION_VIEW);
        upiIntent.setData(uri);

        Intent chooser = Intent.createChooser(upiIntent, "Select Payment App");

        try {
            startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(this, "No UPI app found on this device.", Toast.LENGTH_LONG).show();
        }
    }

    private void onPaymentSuccess(String amountPaid) {
        Toast.makeText(this, "Payment Verified! Starting Dispenser.", Toast.LENGTH_SHORT).show();

        // Hide input fields and show countdown dashboard
        layoutForm.setVisibility(View.GONE);
        layoutDispensing.setVisibility(View.VISIBLE);

        // Start a 5-second countdown timer (5000 milliseconds total, updates every 1000ms)
        new CountDownTimer(5000, 1000) {

            @Override
            public void onTick(long millisUntilFinished) {
                // Calculate remaining liters based on seconds left
                long secondsRemaining = millisUntilFinished / 1000;
                tvCountdown.setText(secondsRemaining + "L Remaining");
            }

            @Override
            public void onFinish() {
                tvCountdown.setText("0L - Done!");
                Toast.makeText(TransactionActivity.this, "Dispensing Complete! Thank you.", Toast.LENGTH_LONG).show();

                // Optional: Automatically go back to the main layout form after 2 seconds
                tvCountdown.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        layoutDispensing.setVisibility(View.GONE);
                        layoutForm.setVisibility(View.VISIBLE);
                    }
                }, 2000);
            }
        }.start();
    }
}