package com.rajai.assistant.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RajAiDao {
    @Insert
    long insertMemory(MemoryEntity memory);

    @Query("SELECT * FROM memories ORDER BY timestamp DESC LIMIT 20")
    List<MemoryEntity> getRecentMemories();

    @Query("SELECT * FROM memories WHERE memoryKey = :key ORDER BY timestamp DESC LIMIT 1")
    MemoryEntity findLatestByKey(String key);

    @Query("DELETE FROM memories")
    void clearMemories();

    @Insert
    long insertTask(TaskEntity task);

    @Query("SELECT * FROM tasks WHERE completed = 0 ORDER BY triggerAtMillis ASC")
    List<TaskEntity> getPendingTasks();
}