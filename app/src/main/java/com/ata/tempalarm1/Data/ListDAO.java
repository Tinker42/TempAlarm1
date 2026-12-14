package com.ata.tempalarm1.Data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ListDAO {
    @Insert
    void Insert(Alarm alarm);

    @Update
    void Update(Alarm alarm);

    @Delete
    void Delete(Alarm alarm);

    @Query("DELETE FROM Alarm")
    void deleteAllAlarms();

    @Query("SELECT * FROM Alarm ORDER BY high_or_low ASC,temperature DESC")//returns list of Alarms sorted from high to low
    LiveData<List<Alarm>> getAllAlarms();

    @Query("SELECT * FROM Alarm ORDER BY high_or_low ASC,temperature DESC")//returns list of Alarms sorted from high to low
    List<Alarm> getAllAlarmsList();
}