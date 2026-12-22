package com.example.pocketflow.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pocketflow.R;

public class DashboardActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_dashboard);
        Button add = findViewById(R.id.addButton);
        add.setOnClickListener(v -> startActivity(new Intent(this, AddEditTransactionActivity.class)));
    }
}
