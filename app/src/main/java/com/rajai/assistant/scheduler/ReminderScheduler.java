package com.rajai.assistant.scheduler;

import android.content.Context;

import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.rajai.assistant.data.local.RajAiDatabase;
import com.rajai.assistant.data.local.TaskEntity;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ReminderScheduler {

    public static void scheduleReminder(Context context, String title, long delayMinutes) {
        long safeDelay = Math.max(1L, delayMinutes);
        long triggerAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(safeDelay);

        Executors.newSingleThreadExecutor().execute(() ->
                RajAiDatabase.getInstance(context).dao().insertTask(
                        new TaskEntity(title, triggerAt, false)
                )
        );

        Data input = new Data.Builder()
                .putString(ReminderWorker.KEY_TITLE, title)
                .build();

        OneTimeWorkRequest work = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(safeDelay, TimeUnit.MINUTES)
                .setInputData(input)
                .build();

        WorkManager.getInstance(context.getApplicationContext()).enqueue(work);
    }
}