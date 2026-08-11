package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Achievement
import com.example.data.model.AchievementCategory
import com.example.data.model.AchievementRarity
import com.example.data.model.AchievementStatusFilter
import com.example.data.model.MatrixAchievementGenerator
import com.example.data.repository.AchievementManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AchievementsStatsHeaderState(
    val totalUnlocked: Int = 0,
    val totalCount: Int = MatrixAchievementGenerator.TOTAL_MATRIX_COUNT,
    val totalXpEarned: Int = 0,
    val completionPercentage: Float = 0f,
    val rarityCounts: Map<AchievementRarity, Int> = emptyMap()
)

class AchievementsViewModel(application: Application) : AndroidViewModel(application) {

    private val achievementManager = AchievementManager.getInstance(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(AchievementCategory.ALL)
    val selectedCategory: StateFlow<AchievementCategory> = _selectedCategory.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow(AchievementStatusFilter.ALL)
    val selectedStatusFilter: StateFlow<AchievementStatusFilter> = _selectedStatusFilter.asStateFlow()

    private val _selectedAchievementForDetail = MutableStateFlow<Achievement?>(null)
    val selectedAchievementForDetail: StateFlow<Achievement?> = _selectedAchievementForDetail.asStateFlow()

    private val _rawAllAchievements = MutableStateFlow<List<Achievement>>(emptyList())

    init {
        loadAllMatrixAchievements()
    }

    fun loadAllAll6000() {
        loadAllMatrixAchievements()
    }

    private fun loadAllMatrixAchievements() {
        viewModelScope.launch(Dispatchers.Default) {
            val list = achievementManager.getAll6000Achievements()
            _rawAllAchievements.value = list
        }
    }

    val statsHeaderState: StateFlow<AchievementsStatsHeaderState> = combine(
        achievementManager.unlockedIds,
        _rawAllAchievements
    ) { unlockedIds, allList ->
        val totalUnlocked = unlockedIds.size
        val totalCount = MatrixAchievementGenerator.TOTAL_MATRIX_COUNT
        val pct = if (totalCount > 0) (totalUnlocked.toFloat() / totalCount.toFloat()) * 100f else 0f

        val unlockedList = if (allList.isNotEmpty()) {
            allList.filter { unlockedIds.contains(it.id) }
        } else {
            emptyList()
        }

        val totalXp = unlockedList.sumOf { it.xpReward }
        val rarityMap = AchievementRarity.entries.associateWith { rarity ->
            unlockedList.count { it.rarity == rarity }
        }

        AchievementsStatsHeaderState(
            totalUnlocked = totalUnlocked,
            totalCount = totalCount,
            totalXpEarned = totalXp,
            completionPercentage = pct,
            rarityCounts = rarityMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AchievementsStatsHeaderState()
    )

    val filteredAchievements: StateFlow<List<Achievement>> = combine(
        _rawAllAchievements,
        _searchQuery,
        _selectedCategory,
        _selectedStatusFilter,
        achievementManager.unlockedIds
    ) { allList, query, category, statusFilter, unlockedIds ->
        val q = query.trim().lowercase()

        allList.filter { item ->
            // Category Filter
            val matchesCategory = (category == AchievementCategory.ALL) || (item.category == category)

            // Status Filter
            val isUnlocked = unlockedIds.contains(item.id) || item.isUnlocked
            val matchesStatus = when (statusFilter) {
                AchievementStatusFilter.ALL -> true
                AchievementStatusFilter.UNLOCKED -> isUnlocked
                AchievementStatusFilter.IN_PROGRESS -> !isUnlocked && item.currentProgress > 0
                AchievementStatusFilter.LOCKED -> !isUnlocked
            }

            // Search Query
            val matchesSearch = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.condition.lowercase().contains(q) ||
                    item.category.displayName.lowercase().contains(q) ||
                    item.rarity.displayName.lowercase().contains(q)

            matchesCategory && matchesStatus && matchesSearch
        }
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: AchievementCategory) {
        _selectedCategory.value = category
    }

    fun setSelectedStatusFilter(filter: AchievementStatusFilter) {
        _selectedStatusFilter.value = filter
    }

    fun selectAchievementForDetail(achievement: Achievement?) {
        _selectedAchievementForDetail.value = achievement
    }

    fun dismissDetail() {
        _selectedAchievementForDetail.value = null
    }

    fun unlockBadge(id: String) {
        achievementManager.unlockAchievement(id)
        loadAllMatrixAchievements()
    }

    fun unlockNextMilestone() {
        val nextLocked = _rawAllAchievements.value.find { !it.isUnlocked }
        if (nextLocked != null) {
            unlockBadge(nextLocked.id)
        }
    }
}
