package com.example.pocketflow.business;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class RecurringReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !intent.hasExtra("schedule_id")) return;
        ReminderScheduler.show(context, intent.getLongExtra("schedule_id", 0), intent.getStringExtra("description"));
    }
}
