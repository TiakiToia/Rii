package com.remotehub.android.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.remotehub.android.data.local.entities.MacroEntity
import com.remotehub.android.data.local.entities.MacroStepEntity
import com.remotehub.android.data.local.entities.RemoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RemoteDao {
    @Query("SELECT * FROM remotes")
    fun observeAll(): Flow<List<RemoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(remote: RemoteEntity)

    @Delete
    suspend fun delete(remote: RemoteEntity)
}

@Dao
interface MacroDao {
    @Query("SELECT * FROM macros")
    fun observeAll(): Flow<List<MacroEntity>>

    @Query("SELECT * FROM macro_steps WHERE macroId = :macroId ORDER BY orderIndex ASC")
    suspend fun stepsFor(macroId: String): List<MacroStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMacro(macro: MacroEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<MacroStepEntity>)

    @Transaction
    suspend fun saveMacroWithSteps(macro: MacroEntity, steps: List<MacroStepEntity>) {
        upsertMacro(macro)
        upsertSteps(steps)
    }

    @Delete
    suspend fun deleteMacro(macro: MacroEntity)
}
