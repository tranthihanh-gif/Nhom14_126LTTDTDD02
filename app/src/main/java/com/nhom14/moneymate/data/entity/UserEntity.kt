package com.nhom14.moneymate.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["username"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val username: String,
    val passwordHash: String,
    val initialBalance: Double = 0.0,
    val isSetupCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
