package com.example.ui.ar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ar.ArGuidanceService
import com.example.data.model.RepairStep
import com.example.data.model.WorkOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ArUiState {
    data object Loading : ArUiState
    data class Ready(
        val assetId: String,
        val assetName: String,
        val workOrderId: String,
        val steps: List<RepairStep>,
        val currentStepIndex: Int,
        val arCoreAvailable: Boolean,
        val isSavingStep: Boolean = false,
        val allCompleted: Boolean = false,
        val feedbackMessage: String? = null,
    ) : ArUiState {
        val currentStep: RepairStep?
            get() = steps.getOrNull(currentStepIndex)
    }

    data class Error(val message: String) : ArUiState
}

class ArRepairViewModel(
    private val assetId: String,
    private val guidanceService: ArGuidanceService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ArUiState>(ArUiState.Loading)
    val uiState: StateFlow<ArUiState> = _uiState.asStateFlow()

    val arCoreAvailable: StateFlow<Boolean> = guidanceService.observeArAvailability()

    private var currentWorkOrder: WorkOrder? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = ArUiState.Loading
            try {
                guidanceService.refreshArAvailability()
                currentWorkOrder = guidanceService.loadActiveWorkOrder(assetId)
                val steps = guidanceService.loadSteps(assetId).sortedBy { it.order }
                if (steps.isEmpty()) {
                    _uiState.value = ArUiState.Error("Chưa có bước hướng dẫn AR cho thiết bị này.")
                } else {
                    _uiState.value = ArUiState.Ready(
                        assetId = assetId,
                        assetName = currentWorkOrder?.assetName ?: "Thiết bị $assetId",
                        workOrderId = currentWorkOrder?.id.orEmpty(),
                        steps = steps,
                        currentStepIndex = 0,
                        arCoreAvailable = arCoreAvailable.value,
                        allCompleted = steps.all { it.completed },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ArUiState.Error(
                    e.localizedMessage ?: "Không thể tải hướng dẫn sửa chữa AR.",
                )
            }
        }
    }

    fun retry() = load()

    fun refreshAvailability() {
        guidanceService.refreshArAvailability()
        val state = _uiState.value
        if (state is ArUiState.Ready) {
            _uiState.value = state.copy(arCoreAvailable = arCoreAvailable.value)
        }
    }

    fun selectStep(index: Int) {
        val state = _uiState.value as? ArUiState.Ready ?: return
        val bounded = index.coerceIn(0, (state.steps.size - 1).coerceAtLeast(0))
        _uiState.value = state.copy(currentStepIndex = bounded, feedbackMessage = null)
    }

    fun nextStep() {
        val state = _uiState.value as? ArUiState.Ready ?: return
        if (state.currentStepIndex < state.steps.lastIndex) {
            _uiState.value = state.copy(
                currentStepIndex = state.currentStepIndex + 1,
                feedbackMessage = null,
            )
        }
    }

    fun previousStep() {
        val state = _uiState.value as? ArUiState.Ready ?: return
        if (state.currentStepIndex > 0) {
            _uiState.value = state.copy(
                currentStepIndex = state.currentStepIndex - 1,
                feedbackMessage = null,
            )
        }
    }

    fun completeStep(stepId: String) {
        val state = _uiState.value as? ArUiState.Ready ?: return
        val targetStep = state.steps.firstOrNull { it.id == stepId } ?: return
        val checklistItemId = targetStep.checklistItemId

        viewModelScope.launch {
            _uiState.value = state.copy(isSavingStep = true, feedbackMessage = null)
            val result = if (!checklistItemId.isNullOrBlank() && state.workOrderId.isNotBlank()) {
                guidanceService.completeChecklistItem(
                    workOrderId = state.workOrderId,
                    checklistItemId = checklistItemId,
                    done = true,
                )
            } else {
                Result.success(Unit)
            }

            result.onSuccess {
                val updatedSteps = state.steps.map { s ->
                    if (s.id == stepId) s.copy(completed = true) else s
                }
                val isAllDone = updatedSteps.all { it.completed }
                _uiState.value = state.copy(
                    steps = updatedSteps,
                    isSavingStep = false,
                    allCompleted = isAllDone,
                    feedbackMessage = if (!checklistItemId.isNullOrBlank() && state.workOrderId.isNotBlank()) {
                        "Đã đồng bộ hoàn tất checklist lên phiếu công việc."
                    } else {
                        "Đã đánh dấu hoàn tất bước ${targetStep.order}."
                    },
                )
            }.onFailure { err ->
                _uiState.value = state.copy(
                    isSavingStep = false,
                    feedbackMessage = err.localizedMessage ?: "Không thể cập nhật checklist.",
                )
            }
        }
    }

    fun clearFeedback() {
        val state = _uiState.value as? ArUiState.Ready ?: return
        _uiState.value = state.copy(feedbackMessage = null)
    }
}
