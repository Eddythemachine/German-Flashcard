package com.example.data.database

import androidx.room.TypeConverter
import com.example.data.model.CardStatus
import com.example.data.model.ReviewRating
import com.example.data.model.SystemDeckType

class Converters {
    @TypeConverter
    fun fromCardStatus(value: CardStatus): String = value.name

    @TypeConverter
    fun toCardStatus(value: String): CardStatus = runCatching { CardStatus.valueOf(value) }.getOrDefault(CardStatus.UNTOUCHED)

    @TypeConverter
    fun fromReviewRating(value: ReviewRating): String = value.name

    @TypeConverter
    fun toReviewRating(value: String): ReviewRating = runCatching { ReviewRating.valueOf(value) }.getOrDefault(ReviewRating.GOOD)

    @TypeConverter
    fun fromSystemDeckType(value: SystemDeckType?): String? = value?.name

    @TypeConverter
    fun toSystemDeckType(value: String?): SystemDeckType? = value?.let {
        runCatching { SystemDeckType.valueOf(it) }.getOrNull()
    }
}
