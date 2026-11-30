package com.rajai.assistant.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "memories")
public class MemoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String memoryKey;
    public String memoryValue;
    public String emotionTag;
    public long timestamp;

    public MemoryEntity(String memoryKey, String memoryValue, String emotionTag, long timestamp) {
        this.memoryKey = memoryKey;
        this.memoryValue = memoryValue;
        this.emotionTag = emotionTag;
        this.timestamp = timestamp;
    }
}