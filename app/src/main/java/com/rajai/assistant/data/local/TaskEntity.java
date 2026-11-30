package com.rajai.assistant.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class TaskEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public long triggerAtMillis;
    public boolean completed;

    public TaskEntity(String title, long triggerAtMillis, boolean completed) {
        this.title = title;
        this.triggerAtMillis = triggerAtMillis;
        this.completed = completed;
    }
}