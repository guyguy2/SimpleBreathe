package com.happypuppy.simplebreathe.data.local

import androidx.room.TypeConverter
import com.happypuppy.simplebreathe.domain.model.SessionKind

class Converters {
    @TypeConverter
    fun fromSessionKind(kind: SessionKind): String = kind.name

    @TypeConverter
    fun toSessionKind(raw: String): SessionKind =
        SessionKind.entries.firstOrNull { it.name == raw } ?: SessionKind.BREATHING
}
