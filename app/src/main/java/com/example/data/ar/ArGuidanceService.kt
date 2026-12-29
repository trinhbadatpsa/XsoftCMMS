package com.example.data.ar

import android.content.Context
import com.example.ar.ArAvailability
import com.example.ar.ArGuidanceEngine
import com.example.data.model.AnchorType
import com.example.data.model.RepairStep
import com.example.data.model.Vec3
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderStatus
import com.example.data.repository.CmmsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull

interface ArGuidanceService {
    suspend fun loadSteps(assetId: String): List<RepairStep>
    suspend fun loadActiveWorkOrder(assetId: String): WorkOrder? = null
    suspend fun completeChecklistItem(
        workOrderId: String,
        checklistItemId: String,
        done: Boolean = true,
    ): Result<Unit> = Result.success(Unit)
    fun observeArAvailability(): StateFlow<Boolean>
    fun refreshArAvailability() {}
}

class ArCoreGuidanceServiceImpl(
    private val repo: CmmsRepository,
    private val userId: String,
    private val availabilityProvider: () -> Boolean,
) : ArGuidanceService {

    constructor(
        repo: CmmsRepository,
        context: Context,
        userId: String,
    ) : this(
        repo = repo,
        userId = userId,
        availabilityProvider = { ArAvailability.isArCoreSupported(context.applicationContext) },
    )

    private val _arAvailable = MutableStateFlow(runCatching(availabilityProvider).getOrDefault(false))

    override fun observeArAvailability(): StateFlow<Boolean> = _arAvailable.asStateFlow()

    override fun refreshArAvailability() {
        _arAvailable.value = runCatching(availabilityProvider).getOrDefault(false)
    }

    override suspend fun loadActiveWorkOrder(assetId: String): WorkOrder? {
        if (userId.isBlank()) return null
        val orders = runCatching { repo.observeWorkOrders(userId).firstOrNull().orEmpty() }
            .getOrDefault(emptyList())
        return orders.firstOrNull { wo ->
            wo.assetId == assetId &&
                wo.status != WorkOrderStatus.COMPLETED.name &&
                wo.status != WorkOrderStatus.CANCELLED.name
        } ?: orders.firstOrNull { it.assetId == assetId }
    }

    override suspend fun loadSteps(assetId: String): List<RepairStep> {
        val asset = if (userId.isNotBlank()) {
            runCatching { repo.observeAssets(userId).firstOrNull().orEmpty() }
                .getOrDefault(emptyList())
                .firstOrNull { it.id == assetId }
        } else {
            null
        }

        val workOrder = loadActiveWorkOrder(assetId)
            ?: WorkOrder(
                id = "",
                assetId = assetId,
                assetName = asset?.name ?: "Thiết bị kỹ thuật",
                systemName = asset?.systemName ?: "HỆ THỐNG CHILLER",
                title = "Hướng dẫn kiểm tra AR",
            )

        val completedSet = workOrder.completedChecklistItems.toSet()

        return ArGuidanceEngine.buildGuidanceSteps(workOrder)
            .mapIndexed { idx, step ->
                val anchorType = when (idx % 3) {
                    0 -> AnchorType.PLANE_VERTICAL
                    1 -> AnchorType.WORLD_OFFSET
                    else -> AnchorType.IMAGE_MARKER
                }
                val offset = Vec3(
                    x = (step.anchorXFraction - 0.5f) * 1.4f,
                    y = (0.5f - step.anchorYFraction) * 1.2f,
                    z = -0.8f - (idx * 0.15f),
                )
                val checklistId = step.linkedChecklistItem ?: workOrder.checklistItems.getOrNull(idx)
                RepairStep(
                    id = "${assetId}_step_${step.stepNumber}",
                    order = step.stepNumber,
                    title = step.titleVi,
                    description = step.instructionVi,
                    anchorType = anchorType,
                    markerOffset = offset,
                    mediaUrl = null,
                    checklistItemId = checklistId,
                    componentTag = step.componentTag,
                    torqueOrSpec = step.torqueOrSpec,
                    safetyWarningVi = step.safetyWarningVi,
                    completed = checklistId != null && checklistId in completedSet,
                )
            }
            .sortedBy { it.order }
    }

    override suspend fun completeChecklistItem(
        workOrderId: String,
        checklistItemId: String,
        done: Boolean,
    ): Result<Unit> {
        if (workOrderId.isBlank() || checklistItemId.isBlank()) {
            return Result.success(Unit)
        }
        return repo.updateWorkOrderChecklistItem(
            woId = workOrderId,
            checklistItem = checklistItemId,
            done = done,
        )
    }
}
