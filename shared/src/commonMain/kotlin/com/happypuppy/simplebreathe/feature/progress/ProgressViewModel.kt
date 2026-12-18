package com.happypuppy.simplebreathe.feature.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.core.time.currentLocalDate
import com.happypuppy.simplebreathe.data.repository.ProgressRepository
import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.ProgressSummary
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import com.happypuppy.simplebreathe.domain.model.StreakStats
import com.happypuppy.simplebreathe.domain.usecase.AggregateProgressUseCase
import com.happypuppy.simplebreathe.domain.usecase.CalculateStreakUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

data class ProgressUiState(
    val selectedKind: SessionKind = SessionKind.BREATHING,
    val selectedPeriod: ProgressPeriod = ProgressPeriod.WEEK,
    val anchorDate: LocalDate = currentLocalDate(),
    val streakStats: StreakStats = StreakStats(0, 0),
    val breathingTotalSessions: Int = 0,
    val breathingTotalDurationSec: Double = 0.0,
    val holdTotalTests: Int = 0,
    val holdLongestSec: Double = 0.0,
    val holdAverageSec: Double = 0.0,
    val periodSummary: ProgressSummary = ProgressSummary(
        period = ProgressPeriod.WEEK,
        rangeLabel = "",
        totalSessions = 0,
        totalDurationSeconds = 0.0,
        averageDurationSeconds = 0.0,
        longestDurationSeconds = 0.0,
        buckets = emptyList(),
    ),
    val allRecords: List<SessionRecord> = emptyList(),
)

class ProgressViewModel(
    private val progressRepository: ProgressRepository,
    private val calculateStreakUseCase: CalculateStreakUseCase,
    private val aggregateProgressUseCase: AggregateProgressUseCase,
) : ViewModel() {

    private val selectedKind = MutableStateFlow(SessionKind.BREATHING)
    private val selectedPeriod = MutableStateFlow(ProgressPeriod.WEEK)
    private val anchorDate = MutableStateFlow(currentLocalDate())

    val uiState: StateFlow<ProgressUiState> = combine(
        progressRepository.observeAllRecords(),
        selectedKind,
        selectedPeriod,
        anchorDate,
    ) { records, kind, period, anchor ->
        val zone = TimeZone.currentSystemDefault()
        val breathingRecords = records.filter { it.kind == SessionKind.BREATHING }
        val holdRecords = records.filter { it.kind == SessionKind.BREATH_HOLD_TEST }

        val streak = calculateStreakUseCase(breathingRecords, timeZone = zone)
        val breathingTotalSec = breathingRecords.sumOf { it.durationSeconds }
        val holdLongest = holdRecords.maxOfOrNull { it.durationSeconds } ?: 0.0
        val holdAvg = if (holdRecords.isNotEmpty()) {
            holdRecords.sumOf { it.durationSeconds } / holdRecords.size
        } else {
            0.0
        }

        val summary = aggregateProgressUseCase(
            records = records,
            kind = kind,
            period = period,
            anchorDate = anchor,
            timeZone = zone,
        )

        ProgressUiState(
            selectedKind = kind,
            selectedPeriod = period,
            anchorDate = anchor,
            streakStats = streak,
            breathingTotalSessions = breathingRecords.size,
            breathingTotalDurationSec = breathingTotalSec,
            holdTotalTests = holdRecords.size,
            holdLongestSec = holdLongest,
            holdAverageSec = holdAvg,
            periodSummary = summary,
            allRecords = records,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState(),
    )

    fun selectKind(kind: SessionKind) {
        selectedKind.value = kind
    }

    fun selectPeriod(period: ProgressPeriod) {
        selectedPeriod.value = period
        anchorDate.value = currentLocalDate()
    }

    fun shiftRange(delta: Long) {
        anchorDate.value = aggregateProgressUseCase.shiftAnchorDate(
            anchorDate = anchorDate.value,
            period = selectedPeriod.value,
            delta = delta,
        )
    }

    fun updateRecordDuration(record: SessionRecord, newSeconds: Double) {
        if (newSeconds <= 0.0) return
        viewModelScope.launch {
            progressRepository.updateRecord(record.copy(durationSeconds = newSeconds))
        }
    }

    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            progressRepository.deleteRecord(recordId)
        }
    }
}
