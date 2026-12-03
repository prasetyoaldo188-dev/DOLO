package id.prasetyoaldo.dolo.data.local.database

import androidx.room.TypeConverter
import id.prasetyoaldo.dolo.domain.model.MediaType

class MediaTypeConverter {
    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.storageValue

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.fromStorageValue(value)
}
