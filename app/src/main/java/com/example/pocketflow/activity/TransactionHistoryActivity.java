package com.example.pocketflow.activity;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pocketflow.R;

/** Initial screen shell; transaction history behavior is implemented in its story phase. */
public class TransactionHistoryActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);
    }
}
