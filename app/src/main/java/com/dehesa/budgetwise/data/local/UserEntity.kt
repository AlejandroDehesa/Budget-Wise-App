package com.dehesa.budgetwise.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val localUserId: String,      // ✅ PK REAL (NO "id")
    val username: String,
    val password: String,
    val createdAt: Long,
    val updatedAt: Long,
    val remoteUserId: String? = null,         // ✅ id del backend (Railway)
    val syncStatus: String = "PENDING"
)