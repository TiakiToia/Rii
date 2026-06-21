package com.remotehub.android.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** A user-named remote preset bound to a saved device (e.g. "Lounge TV"). */
@Entity(tableName = "remotes")
data class RemoteEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val displayName: String,
    val layoutPreference: String, // e.g. "FULL", "COMPACT" — drives widget/overlay layout choice
)

/** A saved macro, e.g. "Movie Time". Steps stored in a separate table (MacroStepEntity). */
@Entity(tableName = "macros")
data class MacroEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(
    tableName = "macro_steps",
    foreignKeys = [
        ForeignKey(
            entity = MacroEntity::class,
            parentColumns = ["id"],
            childColumns = ["macroId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class MacroStepEntity(
    @PrimaryKey(autoGenerate = true) val stepId: Long = 0,
    val macroId: String,
    val orderIndex: Int,
    val deviceId: String,
    val commandJson: String, // serialized RemoteCommand — see data/repository/CommandSerializer (TODO)
    val delayAfterMs: Long,
)

@Entity(tableName = "custom_buttons")
data class CustomButtonEntity(
    @PrimaryKey val id: String,
    val label: String,
    val iconKey: String?,
    val actionJson: String, // serialized RemoteCommand or macroId reference
)
