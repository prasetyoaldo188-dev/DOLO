package id.my.mediaro.data.local.database

import androidx.room.TypeConverter
import id.my.mediaro.domain.model.MediaType

class MediaTypeConverter {
    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.storageValue

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.fromStorageValue(value)
}
