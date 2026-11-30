package com.rajai.assistant.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {MemoryEntity.class, TaskEntity.class}, version = 1, exportSchema = false)
public abstract class RajAiDatabase extends RoomDatabase {
    private static volatile RajAiDatabase INSTANCE;

    public abstract RajAiDao dao();

    public static RajAiDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (RajAiDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            RajAiDatabase.class,
                            "raj_ai_db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}