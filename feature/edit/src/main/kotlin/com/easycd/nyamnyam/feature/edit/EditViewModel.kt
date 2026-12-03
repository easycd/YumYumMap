package com.easycd.nyamnyam.feature.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easycd.nyamnyam.core.ui.notice.Notice
import com.easycd.nyamnyam.core.ui.notice.NoticeAction
import com.easycd.nyamnyam.core.ui.notice.toNotice
import com.easycd.nyamnyam.domain.common.AppError
import com.easycd.nyamnyam.domain.common.Outcome
import com.easycd.nyamnyam.domain.model.AppPermission
import com.easycd.nyamnyam.domain.model.OpeningHours
import com.easycd.nyamnyam.domain.model.Photo
import com.easycd.nyamnyam.domain.model.Place
import com.easycd.nyamnyam.domain.model.PlaceDraft
import com.easycd.nyamnyam.domain.model.PlaceId
import com.easycd.nyamnyam.domain.model.RegionParser
import com.easycd.nyamnyam.domain.model.ResolvedAddress
import com.easycd.nyamnyam.domain.usecase.CheckOnline
import com.easycd.nyamnyam.domain.usecase.DiscardPhotos
import com.easycd.nyamnyam.domain.usecase.GetPlace
import com.easycd.nyamnyam.domain.usecase.ImportPhoto
import com.easycd.nyamnyam.domain.usecase.OpenAppSettings
import com.easycd.nyamnyam.domain.usecase.ResolveCurrentAddress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * S02 추가·수정. 새로 추가할 때는 화면이 열리자마자 GPS로 현재 위치 주소를 채운다.
 * 저장 파이프라인(필수 확인 → 좌표 찾기 → 중복 검사 → 저장)은 [EditSaver]가 맡는다.
 */
@HiltViewModel
class EditViewModel
    @Inject
    constructor(
        private val savedState: SavedStateHandle,
        private val getPlace: GetPlace,
        private val resolveCurrentAddress: ResolveCurrentAddress,
        private val importPhoto: ImportPhoto,
        private val discardPhotos: DiscardPhotos,
        private val openAppSettings: OpenAppSettings,
        private val checkOnline: CheckOnline,
        private val saver: EditSaver,
    ) : ViewModel() {
        private val mutable = MutableStateFlow(EditUiState())
        val state: StateFlow<EditUiState> = mutable.asStateFlow()

        private val effectChannel = Channel<EditEffect>(Channel.BUFFERED)
        val effects: Flow<EditEffect> = effectChannel.receiveAsFlow()

        /** 이번에 새로 가져온 사진 파일. 저장하지 않고 나가면 지운다. */
        private var imported = setOf<String>()
        private var original = PlaceDraft()
        private var findJob: Job? = null

        init {
            viewModelScope.launch { load() }
        }

        private suspend fun load() {
            val placeId = savedState.get<Long>(PLACE_ID_KEY) ?: 0L
            original =
                if (placeId == 0L) PlaceDraft() else getPlace(PlaceId(placeId))?.let(PlaceDraft::from) ?: PlaceDraft()
            val restored = DraftSaver.restore(savedState)
            imported = restored?.second.orEmpty()
            mutable.update { it.copy(loaded = true, draft = restored?.first ?: original) }
            if (restored == null && original.isNew) effectChannel.send(EditEffect.RequestLocationPermission)
        }

        fun onEvent(event: EditEvent) {
            when (event) {
                is EditEvent.NameChanged -> edit { copy(name = event.name) }.also { clearError(name = true) }
                is EditEvent.CategoryPicked -> edit { copy(category = event.category) }
                is EditEvent.AddressChanged -> addressTyped(event.address)
                is EditEvent.LocationPermissionResult -> if (event.granted) locate() else denied(AppPermission.LOCATION)
                EditEvent.LocateRequested -> send(EditEffect.RequestLocationPermission)
                EditEvent.PickOnMapRequested -> openPickLocation()
                is EditEvent.LocationPicked -> picked(event.picked)
                is EditEvent.RatingChanged -> edit { copy(rating = rating.with(event.kind, event.value)) }
                is EditEvent.ParkingPicked -> edit { copy(parking = event.parking) }
                is EditEvent.HoursChanged -> edit { copy(hours = OpeningHours.of(event.hours)) }
                is EditEvent.MemoChanged -> edit { copy(memo = event.memo) }
                is EditEvent.PhotosPicked -> addPhotos(event.uris)
                is EditEvent.PhotoRemoved -> removePhoto(event.index)
                is EditEvent.PhotoMoved -> edit { copy(photos = photos.moved(event.from, event.to)) }
                is EditEvent.PermissionDenied -> denied(event.permission)
                EditEvent.CloseRequested -> requestClose()
                EditEvent.SaveClicked -> save(allowDuplicate = false, skipLocate = false)
                is EditEvent.NoticeAnswered -> answer(event.action)
            }
        }

        private fun edit(change: PlaceDraft.() -> PlaceDraft) {
            mutable.update { it.copy(draft = it.draft.change()) }
            DraftSaver.save(savedState, mutable.value.draft, imported)
        }

        private fun clearError(
            name: Boolean = false,
            address: Boolean = false,
        ) = mutable.update {
            it.copy(nameError = it.nameError && !name, addressError = it.addressError && !address)
        }

        /** 주소를 직접 고치면 좌표는 모르는 상태로 돌리고, 지역은 주소 글자에서 바로 다시 정한다. */
        private fun addressTyped(address: String) {
            findJob?.cancel()
            mutable.update { it.copy(finding = false) }
            edit { copy(address = address, location = null, region = RegionParser.parse(address)) }
            clearError(address = true)
        }

        private fun locate() {
            findJob?.cancel()
            mutable.update { it.copy(finding = true) }
            findJob =
                viewModelScope.launch {
                    val result = resolveCurrentAddress()
                    mutable.update { it.copy(finding = false) }
                    when (result) {
                        is Outcome.Ok -> autoFilled(result.value)
                        is Outcome.Fail -> showNotice(locateFailure(result.error))
                    }
                }
        }

        private fun locateFailure(error: AppError): Notice =
            when (error) {
                is AppError.PermissionDenied -> Notice.PermissionDenied(AppPermission.LOCATION)
                else -> Notice.AddressManual
            }

        /**
         * 새 맛집을 아무것도 안 적은 채로 현재 위치 주소만 채웠다면, 그건 사용자가 적은 내용이 아니다.
         * 그대로 닫을 때 '나갈까요?'를 묻지 않도록 비교 기준도 함께 옮긴다.
         */
        private fun autoFilled(resolved: ResolvedAddress) {
            val untouched = original.isNew && mutable.value.draft == original
            applyResolved(resolved)
            if (untouched) original = mutable.value.draft
        }

        /** 지도에서 정한 자리가 우선이다. 아직 찾는 중인 현재 위치가 나중에 덮어쓰지 않게 멈춘다. */
        private fun picked(resolved: ResolvedAddress) {
            findJob?.cancel()
            mutable.update { it.copy(finding = false) }
            applyResolved(resolved)
        }

        private fun applyResolved(resolved: ResolvedAddress) {
            edit { copy(address = resolved.address, region = resolved.region, location = resolved.location) }
            clearError(address = true)
        }

        private fun addPhotos(uris: List<String>) {
            viewModelScope.launch {
                uris.take(Place.MAX_PHOTOS - mutable.value.draft.photos.size).forEach { uri ->
                    when (val result = importPhoto(uri)) {
                        is Outcome.Ok -> {
                            imported = imported + result.value.fileName
                            edit { copy(photos = (photos + result.value).take(Place.MAX_PHOTOS)) }
                        }
                        is Outcome.Fail -> showNotice(result.error.toNotice())
                    }
                }
            }
        }

        /** 이번에 가져온 사진은 바로 지운다. 원래 있던 사진은 저장할 때 지운다. */
        private fun removePhoto(index: Int) {
            val photo =
                mutable.value.draft.photos
                    .getOrNull(index) ?: return
            edit { copy(photos = photos - photo) }
            if (photo.fileName in imported) {
                imported = imported - photo.fileName
                viewModelScope.launch { discardPhotos(listOf(photo)) }
            }
        }

        private fun denied(permission: AppPermission) {
            mutable.update { it.copy(finding = false) }
            showNotice(Notice.PermissionDenied(permission))
        }

        private fun requestClose() {
            if (mutable.value.draft == original) close() else showNotice(Notice.LeaveEditing)
        }

        private fun close() {
            val leftovers = imported.map(::Photo)
            imported = emptySet()
            viewModelScope.launch {
                discardPhotos(leftovers)
                effectChannel.send(EditEffect.Close)
            }
        }

        private fun save(
            allowDuplicate: Boolean,
            skipLocate: Boolean,
        ) {
            if (mutable.value.saving) return
            mutable.update { it.copy(saving = true) }
            viewModelScope.launch {
                val outcome = saver.save(mutable.value.draft, allowDuplicate, skipLocate)
                mutable.update { it.copy(saving = false) }
                when (outcome) {
                    is EditSaver.Result.Saved -> {
                        imported = emptySet()
                        effectChannel.send(EditEffect.Saved(outcome.id))
                    }
                    is EditSaver.Result.Missing ->
                        mutable.update {
                            it.copy(
                                nameError = outcome.name,
                                addressError = outcome.address,
                                shake =
                                    it.shake + 1,
                            )
                        }
                    is EditSaver.Result.Ask -> {
                        outcome.located?.let { located -> edit { located } }
                        showNotice(outcome.notice)
                    }
                }
            }
        }

        private fun answer(action: NoticeAction) {
            val notice = mutable.value.notice
            mutable.update { it.copy(notice = null) }
            val confirmed = action == NoticeAction.Confirm
            when (notice) {
                Notice.LeaveEditing -> if (confirmed) close()
                is Notice.Duplicate -> if (confirmed) save(allowDuplicate = true, skipLocate = true)
                Notice.LocationNotFound -> if (confirmed) openPickLocation() else save(false, skipLocate = true)
                is Notice.PermissionDenied -> if (confirmed) openAppSettings()
                else -> Unit
            }
        }

        /** 인터넷이 없으면 지도를 불러올 수 없으므로 열지 않고 주소를 직접 적어 달라고 한다. */
        private fun openPickLocation() {
            if (!checkOnline()) return showNotice(Notice.AddressManual)
            val draft = mutable.value.draft
            // 주소만 적어 두었으면 그 주소 자리에서 연다. 좌표를 못 찾으면 현재 위치에서 연다.
            viewModelScope.launch {
                val at = draft.location ?: saver.pointOf(draft.address)
                effectChannel.send(EditEffect.OpenPickLocation(draft.category, at))
            }
        }

        private fun showNotice(notice: Notice) = mutable.update { it.copy(notice = notice) }

        private fun send(effect: EditEffect) {
            viewModelScope.launch { effectChannel.send(effect) }
        }

        companion object {
            /** app의 경로 Route.Edit(placeId)와 같은 이름. */
            const val PLACE_ID_KEY = "placeId"
        }
    }
