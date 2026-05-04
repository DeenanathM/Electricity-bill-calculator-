package com.example.electricitybill;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.cardview.widget.CardView;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends AppCompatActivity {

    // UI Elements
    EditText etName, etMobile, etUnits;
    Button btnCalculate, btnSendSMS;
    TextView tvResult;
    CardView cardResult;

    // Permission Request Code
    private static final int SMS_PERMISSION_CODE = 101;

    // Bill details stored for SMS use
    String billMessage = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Views
        etName      = findViewById(R.id.etName);
        etMobile    = findViewById(R.id.etMobile);
        etUnits     = findViewById(R.id.etUnits);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnSendSMS  = findViewById(R.id.btnSendSMS);
        tvResult    = findViewById(R.id.tvResult);
        cardResult  = findViewById(R.id.cardResult);

        // ─── CALCULATE BUTTON ───────────────────────────────────────────────
        btnCalculate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                calculateBill();
            }
        });

        // ─── SEND SMS BUTTON ─────────────────────────────────────────────────
        btnSendSMS.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Check SMS permission before sending
                if (ContextCompat.checkSelfPermission(MainActivity.this,
                        Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                    sendSMS();
                } else {
                    ActivityCompat.requestPermissions(
                            MainActivity.this,
                            new String[]{Manifest.permission.SEND_SMS},
                            SMS_PERMISSION_CODE
                    );
                }
            }
        });
    }

    // ─── ELECTRICITY BILL CALCULATION LOGIC ──────────────────────────────────
    private void calculateBill() {
        String name   = etName.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();
        String unitsStr = etUnits.getText().toString().trim();

        // Input Validation
        if (name.isEmpty()) {
            etName.setError("Please enter customer name");
            return;
        }
        if (mobile.isEmpty() || mobile.length() < 10) {
            etMobile.setError("Please enter a valid mobile number");
            return;
        }
        if (unitsStr.isEmpty()) {
            etUnits.setError("Please enter units consumed");
            return;
        }

        double units = Double.parseDouble(unitsStr);

        // ── TARIFF SLAB CALCULATION ──────────────────────────────────────────
        // Slab 1: 0 – 100 units  → ₹1.50 per unit
        // Slab 2: 101 – 200 units → ₹2.50 per unit
        // Slab 3: 201 – 500 units → ₹4.00 per unit
        // Slab 4: Above 500 units → ₹6.00 per unit
        double energyCharge = 0;

        if (units <= 100) {
            energyCharge = units * 1.50;
        } else if (units <= 200) {
            energyCharge = (100 * 1.50) + ((units - 100) * 2.50);
        } else if (units <= 500) {
            energyCharge = (100 * 1.50) + (100 * 2.50) + ((units - 200) * 4.00);
        } else {
            energyCharge = (100 * 1.50) + (100 * 2.50) + (300 * 4.00) + ((units - 500) * 6.00);
        }

        // Fixed Charges
        double fixedCharge = 50.00;   // Monthly fixed charge
        double meterRent   = 20.00;   // Meter rent

        // Taxes
        double subtotal = energyCharge + fixedCharge + meterRent;
        double electricityDuty = subtotal * 0.05;   // 5% Electricity Duty
        double gst = subtotal * 0.18;               // 18% GST

        double totalBill = subtotal + electricityDuty + gst;

        // ── FORMAT RESULT ─────────────────────────────────────────────────────
        String result = "Customer   : " + name + "\n" +
                        "Mobile     : " + mobile + "\n" +
                        "Units Used : " + units + " kWh\n" +
                        "─────────────────────────\n" +
                        "Energy Charge : ₹" + String.format("%.2f", energyCharge) + "\n" +
                        "Fixed Charge  : ₹" + String.format("%.2f", fixedCharge) + "\n" +
                        "Meter Rent    : ₹" + String.format("%.2f", meterRent) + "\n" +
                        "Elec. Duty(5%): ₹" + String.format("%.2f", electricityDuty) + "\n" +
                        "GST (18%)     : ₹" + String.format("%.2f", gst) + "\n" +
                        "─────────────────────────\n" +
                        "TOTAL BILL    : ₹" + String.format("%.2f", totalBill);

        // Store for SMS
        billMessage = "⚡ Electricity Bill\n" +
                      "Customer: " + name + "\n" +
                      "Units: " + units + " kWh\n" +
                      "Energy: Rs." + String.format("%.2f", energyCharge) + "\n" +
                      "Fixed: Rs." + String.format("%.2f", fixedCharge) + "\n" +
                      "Tax: Rs." + String.format("%.2f", electricityDuty + gst) + "\n" +
                      "TOTAL: Rs." + String.format("%.2f", totalBill) + "\n" +
                      "Please pay before due date. -EB Dept";

        // Show Result Card
        tvResult.setText(result);
        cardResult.setVisibility(View.VISIBLE);
        btnSendSMS.setVisibility(View.VISIBLE);

        Toast.makeText(this, "Bill Calculated Successfully!", Toast.LENGTH_SHORT).show();
    }

    // ─── SEND SMS ─────────────────────────────────────────────────────────────
    private void sendSMS() {
        String mobile = etMobile.getText().toString().trim();

        if (mobile.isEmpty()) {
            Toast.makeText(this, "Mobile number is missing!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (billMessage.isEmpty()) {
            Toast.makeText(this, "Please calculate bill first!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SmsManager smsManager = SmsManager.getDefault();
            // splitMessage handles messages > 160 chars automatically
            smsManager.sendTextMessage(mobile, null, billMessage, null, null);
            Toast.makeText(this, "✅ Bill SMS sent to " + mobile, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "❌ SMS Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ─── PERMISSION RESULT ────────────────────────────────────────────────────
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendSMS();
            } else {
                Toast.makeText(this, "SMS Permission Denied!", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
