package com.budgetbuddy.platform.eventstore

import java.time.Instant
import java.time.LocalDate
import kotlin.reflect.KClass
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import kotlinx.serialization.modules.plus

import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Identity
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** The events of one aggregate: their sealed interface and its generated serializer. */
class EventFamily<E : DomainEvent>(
    private val type: KClass<E>,
    private val serializer: KSerializer<E>,
) {
    /** The stable `@SerialName` of each event. */
    @OptIn(ExperimentalSerializationApi::class)
    val names: List<String> =
        serializer.descriptor
            .getElementDescriptor(1)
            .elementNames
            .toList()

    fun contains(event: DomainEvent): Boolean = type.isInstance(event)

    @Suppress("UNCHECKED_CAST")
    fun encode(
        json: Json,
        event: DomainEvent,
    ): JsonObject = json.encodeToJsonElement(serializer, event as E) as JsonObject

    fun decode(
        json: Json,
        data: JsonObject,
    ): DomainEvent = json.decodeFromJsonElement(serializer, data)
}

/** An event as it is stored. */
data class StoredEvent(
    val type: String,
    val data: String,
)

/**
 * Turns events into JSON and back. [ids] has the serializers of the identifiers of each context
 * (see [idSerializer]); those of the shared model are included.
 */
class EventSerializer(
    private val families: List<EventFamily<*>>,
    ids: SerializersModule = SerializersModule {},
) {
    private val json =
        Json {
            classDiscriminator = DISCRIMINATOR
            ignoreUnknownKeys = true
            encodeDefaults = true
            serializersModule = sharedModel + ids
        }

    private val familyByName = families.flatMap { family -> family.names.map { it to family } }.toMap()

    fun encode(event: DomainEvent): StoredEvent {
        val family =
            families.firstOrNull { it.contains(event) }
                ?: error("No event family registered for ${event::class.simpleName}")
        val data = family.encode(json, event)
        val name = data.getValue(DISCRIMINATOR).jsonPrimitive.content
        return StoredEvent(name, JsonObject(data - DISCRIMINATOR).toString())
    }

    fun decode(stored: StoredEvent): DomainEvent {
        val family = familyByName[stored.type] ?: error("Unknown stored event ${stored.type}")
        val data = json.parseToJsonElement(stored.data) as JsonObject
        return family.decode(json, JsonObject(data + (DISCRIMINATOR to JsonPrimitive(stored.type))))
    }

    private companion object {
        /** Cannot clash with a field of an event. */
        const val DISCRIMINATOR = "#event"

        val sharedModel =
            SerializersModule {
                contextual(idSerializer(::UserId))
                contextual(MoneySerializer)
                contextual(TextSerializer("LocalDate", LocalDate::toString, LocalDate::parse))
                contextual(TextSerializer("Instant", Instant::toString, Instant::parse))
            }
    }
}

/** Serializer of an identifier as its plain value: `idSerializer(::AccountId)`. */
inline fun <reified T : Identity> idSerializer(noinline create: (String) -> T): KSerializer<T> =
    TextSerializer(T::class.simpleName.orEmpty(), { it.value }, create)

/** Serializer of a type that is stored as one text. */
class TextSerializer<T>(
    name: String,
    private val write: (T) -> String,
    private val read: (String) -> T,
) : KSerializer<T> {
    override val descriptor = PrimitiveSerialDescriptor("com.budgetbuddy.$name", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) = encoder.encodeString(write(value))

    override fun deserialize(decoder: Decoder): T = read(decoder.decodeString())
}

private object MoneySerializer : KSerializer<Money> {
    @Serializable
    private data class StoredMoney(
        val amountMinor: Long,
        val currency: Currency,
    )

    private val stored = StoredMoney.serializer()

    override val descriptor = stored.descriptor

    override fun serialize(
        encoder: Encoder,
        value: Money,
    ) = encoder.encodeSerializableValue(stored, StoredMoney(value.amountMinor, value.currency))

    override fun deserialize(decoder: Decoder): Money =
        decoder.decodeSerializableValue(stored).let { Money(it.amountMinor, it.currency) }
}
