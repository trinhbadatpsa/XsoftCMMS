package com.example.data.sync

enum class Resolution {
    APPLY,
    SKIP,
    MERGE_FIELDS,
}

object SyncConflictResolver {

    /**
     * Last-write-wins conflict resolution using UTC epoch milliseconds.
     * - If remote is strictly newer than the local enqueue timestamp, SKIP local write.
     * - If timestamps match on an UPDATE op, prefer MERGE_FIELDS.
     * - Otherwise APPLY local write.
     */
    fun resolve(local: SyncOp, remoteUpdatedAt: Long): Resolution {
        return when {
            remoteUpdatedAt > local.enqueuedAt -> Resolution.SKIP
            remoteUpdatedAt == local.enqueuedAt && local.op == OpType.UPDATE -> Resolution.MERGE_FIELDS
            else -> Resolution.APPLY
        }
    }
}
