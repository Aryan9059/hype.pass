package com.pass.hype.data.room.converters

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import com.pass.hype.data.room. model.CardNetwork
import com.pass.hype.data.room.model. CardSubType
import com.pass.hype.data.room.model.CardType

class CardConverters {
    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(String.serializer())
    private val mapSerializer = MapSerializer(String.serializer(), String.serializer())

    @TypeConverter
    fun fromCardType(value: CardType): String = value.name

    @TypeConverter
    fun toCardType(value:  String): CardType = CardType.valueOf(value)

    @TypeConverter
    fun fromCardSubType(value: CardSubType): String = value.name

    @TypeConverter
    fun toCardSubType(value: String): CardSubType = CardSubType.valueOf(value)

    @TypeConverter
    fun fromCardNetwork(value: CardNetwork? ): String? = value?.name

    @TypeConverter
    fun toCardNetwork(value: String? ): CardNetwork? = value?.let { CardNetwork.valueOf(it) }

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(listSerializer, value)

    @TypeConverter
    fun toStringList(value:  String): List<String> {
        return runCatching { json.decodeFromString(listSerializer, value) }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromStringMap(value: Map<String, String>): String = json.encodeToString(mapSerializer, value)

    @TypeConverter
    fun toStringMap(value: String): Map<String, String> {
        return runCatching { json.decodeFromString(mapSerializer, value) }.getOrDefault(emptyMap())
    }
}