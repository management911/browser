package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "binary_snapshots")
data class BinarySnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val htmlContent: String,
    val byteCount: Int,
    val updatedAt: Long = System.currentTimeMillis()
)
