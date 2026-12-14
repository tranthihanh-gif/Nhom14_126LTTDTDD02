package com.nhom14.moneymate.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saving_goals",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class SavingGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val name: String,
    val targetAmount: Double,
    val currentSavedAmount: Double = 0.0,
    val flowerType: String, // "TULIP", "SUNFLOWER", "ROSE", "DAISY", "LAVENDER"
    val startDateMillis: Long,
    val targetDateMillis: Long,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
