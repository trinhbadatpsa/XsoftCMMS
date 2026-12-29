package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.VisionScanResult
import com.example.data.ai.VisionScannerService
import com.example.data.catalog.OperationFormsCatalog
import com.example.data.model.AppLanguage
import com.example.data.model.OperationFormTemplate
import com.example.data.model.OperationLog
import com.example.data.model.ScheduleUtils
import com.example.data.model.TechnicalAsset
import com.example.data.model.UiState
import com.example.data.model.WorkOrder
import com.example.data.model.WorkOrderStatus
import com.example.data.repository.CmmsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface VisionScanUiState {
    data object Idle : VisionScanUiState
    data object Scanning : VisionScanUiState
    data class Ready(val result: VisionScanResult) : VisionScanUiState
    data class Error(val message: String) : VisionScanUiState
}

class CmmsViewModel(
    private val repository: CmmsRepository,
    private val visionScanner: VisionScannerService,
    val currentUserId: String,
) : ViewModel() {

    val assetsState: StateFlow<UiState<List<TechnicalAsset>>> = repository.observeAssets(currentUserId)
        .map<List<TechnicalAsset>, UiState<List<TechnicalAsset>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing assets", rootError)
            emit(UiState.Error(rootError.message ?: "Không thể tải danh mục thiết bị"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val operationLogsState: StateFlow<UiState<List<OperationLog>>> = repository.observeOperationLogs(currentUserId)
        .map<List<OperationLog>, UiState<List<OperationLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing operationLogs", rootError)
            emit(UiState.Error(rootError.message ?: "Không thể tải sổ vận hành"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val workOrdersState: StateFlow<UiState<List<WorkOrder>>> = repository.observeWorkOrders(currentUserId)
        .map<List<WorkOrder>, UiState<List<WorkOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing workOrders", rootError)
            emit(UiState.Error(rootError.message ?: "Không thể tải phiếu công việc"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    private val _language = MutableStateFlow(AppLanguage.VI)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _selectedFormId = MutableStateFlow(OperationFormsCatalog.allForms.first().id)
    val selectedFormId: StateFlow<String> = _selectedFormId.asStateFlow()

    private val _selectedMonth = MutableStateFlow(ScheduleUtils.currentMonthKey())
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _visionState = MutableStateFlow<VisionScanUiState>(VisionScanUiState.Idle)
    val visionState: StateFlow<VisionScanUiState> = _visionState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var seedAttempted = false

    fun ensureStarterCatalogSeeded() {
        if (seedAttempted) return
        seedAttempted = true
        viewModelScope.launch {
            repository.seedStarterAssets()
        }
    }

    fun forceSeedStarterAssets() {
        viewModelScope.launch {
            repository.seedStarterAssets()
                .onSuccess { count ->
                    _actionMessage.value = if (count > 0) {
                        "Đã khởi tạo $count thiết bị mẫu từ 12 hệ thống kỹ thuật."
                    } else {
                        "Danh mục thiết bị đã có dữ liệu."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể khởi tạo danh mục."
                }
        }
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.VI) AppLanguage.EN else AppLanguage.VI
    }

    fun selectForm(formId: String) {
        _selectedFormId.value = formId
    }

    fun shiftMonth(delta: Int) {
        _selectedMonth.value = ScheduleUtils.shiftMonth(_selectedMonth.value, delta)
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun postMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun resetVisionScan() {
        _visionState.value = VisionScanUiState.Idle
    }

    fun scanFormImages(
        form: OperationFormTemplate,
        imageUris: List<Uri>,
        sampleDrawableResId: Int? = null,
    ) {
        viewModelScope.launch {
            _visionState.value = VisionScanUiState.Scanning
            val res = visionScanner.scanImagesForForm(form, imageUris, sampleDrawableResId)
            res.onSuccess { scanResult ->
                _visionState.value = VisionScanUiState.Ready(scanResult)
            }.onFailure { err ->
                _visionState.value = VisionScanUiState.Error(err.message ?: "Lỗi quét ảnh AI")
            }
        }
    }

    fun saveOperationLog(log: OperationLog, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveOperationLog(log)
                .onSuccess {
                    _actionMessage.value = "Đã lưu số liệu sổ vận hành ${log.formCode}."
                    onSaved()
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể lưu số liệu."
                }
        }
    }

    fun saveAsset(asset: TechnicalAsset, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.saveAsset(asset)
                .onSuccess {
                    _actionMessage.value = "Đã cập nhật thiết bị ${asset.name}."
                    onSaved()
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể lưu thiết bị."
                }
        }
    }

    fun createWorkOrder(wo: WorkOrder, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.createWorkOrder(wo)
                .onSuccess {
                    _actionMessage.value = "Đã tạo phiếu công việc: ${wo.title}"
                    onSaved()
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể tạo phiếu công việc."
                }
        }
    }

    fun toggleChecklistItem(wo: WorkOrder, step: String) {
        val current = wo.completedChecklistItems.toMutableList()
        if (current.contains(step)) current.remove(step) else current.add(step)
        val nextStatus = if (current.isEmpty()) WorkOrderStatus.OPEN else WorkOrderStatus.IN_PROGRESS
        viewModelScope.launch {
            repository.updateWorkOrderChecklist(wo.id, nextStatus, current, wo.note)
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể cập nhật checklist."
                }
        }
    }

    fun completeWorkOrder(wo: WorkOrder, linkedAsset: TechnicalAsset?) {
        viewModelScope.launch {
            repository.completeWorkOrder(wo, linkedAsset)
                .onSuccess {
                    _actionMessage.value = "Đã nghiệm thu hoàn thành & cập nhật mốc bảo trì."
                }
                .onFailure { err ->
                    _actionMessage.value = err.message ?: "Không thể nghiệm thu phiếu."
                }
        }
    }

    private companion object {
        const val TAG = "CmmsViewModel"
    }
}
