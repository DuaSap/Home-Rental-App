package com.example.fyp.data

import com.google.firebase.firestore.DocumentSnapshot

/*
 * Firestore collections (unchanged names, old documents stay readable):
 *   users, rooms, room_requests, tenant_forms, tenant_reports,
 *   bills (meter readings), bills_final (bills), messages/{roomId}/chat,
 *   announcements (new: owner broadcasts and payment reminders)
 */

data class UserProfile(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "",
    val roomId: String = "",
    val createdAt: Long = 0,
    // Owner only: where tenants transfer money, and default prices for new bills
    val bankName: String = "",
    val bankAccount: String = "",
    val bankHolder: String = "",
    val electricPrice: Long = 3500,
    val waterPrice: Long = 25000,
    val fixedFeeName: String = "Rác & wifi",
    val fixedFee: Long = 0,
) {
    val isOwner get() = role == "owner"
    val isTenant get() = role == "tenant"

    companion object {
        fun from(d: DocumentSnapshot) = UserProfile(
            id = d.id,
            name = d.getString("name").orEmpty(),
            email = d.getString("email").orEmpty(),
            phone = d.getString("phone").orEmpty(),
            role = d.getString("role").orEmpty(),
            roomId = d.getString("roomId").orEmpty(),
            createdAt = d.getLong("createdAt") ?: 0,
            bankName = d.getString("bankName").orEmpty(),
            bankAccount = d.getString("bankAccount").orEmpty(),
            bankHolder = d.getString("bankHolder").orEmpty(),
            electricPrice = d.num("electricPrice")?.toLong() ?: 3500,
            waterPrice = d.num("waterPrice")?.toLong() ?: 25000,
            fixedFeeName = d.getString("fixedFeeName") ?: "Rác & wifi",
            fixedFee = d.num("fixedFee")?.toLong() ?: 0,
        )
    }
}

data class Room(
    val id: String = "",
    val roomNumber: String = "",
    val ownerId: String = "",
    val price: Long = 0,
    val address: String = "",
    val maxPeople: Int = 0,
    val currentPeople: Int = 0,
    val tenants: List<String> = emptyList(),
    /** Prices of this room. 0 / null = not set yet (rooms made before prices were per room). */
    val electricPrice: Long = 0,
    val waterPrice: Long = 0,
    val fees: List<Fee>? = null,
    /** "Dãy" / floor the room is in, for the room map. Empty = guessed from the room number. */
    val block: String = "",
    /** Under repair: not rented out, tenants cannot ask to join. */
    val maintenance: Boolean = false,
) {
    /** Group name on the room map: the set block, else "Dãy 1" for room 101, else "Khác". */
    val blockName get() = block.trim().ifEmpty {
        roomNumber.trim().takeIf { it.length >= 3 && it.first().isDigit() }?.let { "Dãy ${it.dropLast(2)}" } ?: "Khác"
    }

    /** Room prices, falling back to the owner's old shared prices for rooms that have none. */
    fun electricPriceOr(owner: UserProfile?) = electricPrice.takeIf { it > 0 } ?: owner?.electricPrice ?: 3500
    fun waterPriceOr(owner: UserProfile?) = waterPrice.takeIf { it > 0 } ?: owner?.waterPrice ?: 25000
    fun feesOr(owner: UserProfile?): List<Fee> = fees
        ?: owner?.takeIf { it.fixedFee > 0 }?.let { listOf(Fee(it.fixedFeeName.ifEmpty { "Phí cố định" }, it.fixedFee)) }
        ?: emptyList()

    /** `tenants` is the source of truth; `currentPeople` only for old rooms without the list. */
    val people get() = if (tenants.isNotEmpty()) tenants.size else currentPeople
    val isEmpty get() = people <= 0
    val isFull get() = people >= maxPeople

    companion object {
        fun from(d: DocumentSnapshot) = Room(
            id = d.id,
            roomNumber = d.getString("roomNumber").orEmpty(),
            ownerId = d.getString("ownerId").orEmpty(),
            price = d.num("price")?.toLong() ?: 0,
            address = d.getString("address").orEmpty(),
            maxPeople = d.num("maxPeople")?.toInt() ?: 0,
            currentPeople = d.num("currentPeople")?.toInt() ?: 0,
            tenants = (d.get("tenants") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            electricPrice = d.num("electricPrice")?.toLong() ?: 0,
            waterPrice = d.num("waterPrice")?.toLong() ?: 0,
            fees = feesOf(d.get("fees")),
            block = d.getString("block").orEmpty(),
            maintenance = d.getBoolean("maintenance") ?: false,
        )
    }
}

/** Reads a fees list stored as [{name, amount}, ...]; null when the field is missing. */
fun feesOf(raw: Any?): List<Fee>? = (raw as? List<*>)?.mapNotNull { item ->
    (item as? Map<*, *>)?.let { Fee(it["name"] as? String ?: "", (it["amount"] as? Number)?.toLong() ?: 0) }
}

fun List<Fee>.toMaps() = map { mapOf("name" to it.name, "amount" to it.amount) }

data class JoinRequest(
    val id: String = "",
    val roomId: String = "",
    val tenantId: String = "",
    val status: String = "",
    val timestamp: Long = 0,
    /** Copied from the tenant at request time: the owner cannot read a stranger's profile. */
    val tenantName: String = "",
    val tenantPhone: String = "",
) {
    companion object {
        fun idOf(roomId: String, tenantId: String) = "${roomId}_$tenantId"

        fun from(d: DocumentSnapshot) = JoinRequest(
            d.id, d.getString("roomId").orEmpty(), d.getString("tenantId").orEmpty(),
            d.getString("status").orEmpty(), d.getLong("timestamp") ?: 0,
            d.getString("tenantName").orEmpty(), d.getString("tenantPhone").orEmpty(),
        )
    }
}

/**
 * One tenant's stay in one room (collection "room_stays"): written when the owner accepts them,
 * closed when they are removed or delete their account. Kept after they leave, for the owner's history.
 */
data class RoomStay(
    val id: String = "",
    val roomId: String = "",
    val ownerId: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val joinedAt: Long = 0,
    /** 0 while still living there. */
    val leftAt: Long = 0,
    /** "removed" (owner), "account_deleted" (tenant), or "" while living there. */
    val leftReason: String = "",
) {
    val isCurrent get() = leftAt == 0L

    companion object {
        fun from(d: DocumentSnapshot) = RoomStay(
            d.id, d.getString("roomId").orEmpty(), d.getString("ownerId").orEmpty(), d.getString("tenantId").orEmpty(),
            d.getString("tenantName").orEmpty(), d.getString("tenantPhone").orEmpty(),
            d.getLong("joinedAt") ?: 0, d.getLong("leftAt") ?: 0, d.getString("leftReason").orEmpty(),
        )
    }
}

/** A meter reading taken by the owner (collection "bills" for history reasons). */
data class MeterReading(
    val id: String = "",
    val roomId: String = "",
    val month: String = "",          // yyyy-MM
    val electric: Long = 0,          // meter value (cumulative)
    val water: Long = 0,
    val electricImageUrl: String = "",
    val waterImageUrl: String = "",
    val legacyElectricImage: String = "", // base64, readings saved before Cloudinary
    val legacyWaterImage: String = "",
    val timestamp: Long = 0,
) {
    companion object {
        fun from(d: DocumentSnapshot) = MeterReading(
            id = d.id,
            roomId = d.getString("roomId").orEmpty(),
            month = d.getString("month").orEmpty(),
            electric = d.num("electric")?.toLong() ?: 0,
            water = d.num("water")?.toLong() ?: 0,
            electricImageUrl = d.getString("electricImageUrl").orEmpty(),
            waterImageUrl = d.getString("waterImageUrl").orEmpty(),
            legacyElectricImage = d.getString("electricImage").orEmpty(),
            legacyWaterImage = d.getString("waterImage").orEmpty(),
            timestamp = d.getLong("timestamp") ?: 0,
        )
    }
}

data class Fee(val name: String = "", val amount: Long = 0)

object BillStatus {
    const val UNPAID = "unpaid"
    const val REPORTED = "reported"   // tenant says "Tôi đã chuyển khoản"
    const val PAID = "paid"
    const val CANCELLED = "cancelled"
}

/** Monthly bill (collection "bills_final"). */
data class Bill(
    val id: String = "",
    val roomId: String = "",
    val month: String = "",
    val electricFrom: Long = 0,
    val electricTo: Long = 0,
    val waterFrom: Long = 0,
    val waterTo: Long = 0,
    val electricUsage: Double = 0.0,
    val waterUsage: Double = 0.0,
    val electricPrice: Double = 0.0,
    val waterPrice: Double = 0.0,
    val roomFee: Double = 0.0,
    val fees: List<Fee> = emptyList(),
    val total: Double = 0.0,
    val status: String = BillStatus.UNPAID,
    val dueDate: Long = 0,
    val reportedAt: Long = 0,
    val paidAt: Long = 0,
    val note: String = "",
    val timestamp: Long = 0,
) {
    val electricCost get() = electricUsage * electricPrice
    val waterCost get() = waterUsage * waterPrice
    val isPaid get() = status == BillStatus.PAID
    val isOpen get() = status == BillStatus.UNPAID || status == BillStatus.REPORTED
    val isOverdue get() = isOpen && dueDate in 1 until System.currentTimeMillis()

    companion object {
        fun from(d: DocumentSnapshot): Bill {
            val fees = feesOf(d.get("fees")).orEmpty()
            return Bill(
                id = d.id,
                roomId = d.getString("roomId").orEmpty(),
                month = d.getString("month").orEmpty(),
                electricFrom = d.num("electricFrom")?.toLong() ?: 0,
                electricTo = d.num("electricTo")?.toLong() ?: 0,
                waterFrom = d.num("waterFrom")?.toLong() ?: 0,
                waterTo = d.num("waterTo")?.toLong() ?: 0,
                // Old bills stored the usage directly in "electric"/"water"
                electricUsage = (d.num("electricUsage") ?: d.num("electric"))?.toDouble() ?: 0.0,
                waterUsage = (d.num("waterUsage") ?: d.num("water"))?.toDouble() ?: 0.0,
                electricPrice = d.num("electricPrice")?.toDouble() ?: 0.0,
                waterPrice = d.num("waterPrice")?.toDouble() ?: 0.0,
                roomFee = (d.num("roomFee") ?: d.num("houseFee"))?.toDouble() ?: 0.0,
                fees = fees,
                total = d.num("total")?.toDouble() ?: 0.0,
                status = d.getString("status") ?: BillStatus.UNPAID,
                dueDate = d.getLong("dueDate") ?: 0,
                reportedAt = d.getLong("reportedAt") ?: 0,
                paidAt = d.getLong("paidAt") ?: 0,
                note = d.getString("note").orEmpty(),
                timestamp = d.getLong("timestamp") ?: 0,
            )
        }
    }
}

object IssueStatus {
    const val NEW = "pending"          // Chờ xem
    const val IN_PROGRESS = "accepted" // Đang xử lý
    const val DONE = "done"            // Đã xong
    const val REJECTED = "rejected"    // legacy
}

data class Issue(
    val id: String = "",
    val uid: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val category: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val legacyImage: String = "",
    val status: String = IssueStatus.NEW,
    val ownerNote: String = "",
    val timestamp: Long = 0,
    val updatedAt: Long = 0,
) {
    val isOpen get() = status == IssueStatus.NEW || status == IssueStatus.IN_PROGRESS

    companion object {
        fun from(d: DocumentSnapshot) = Issue(
            id = d.id,
            uid = d.getString("uid").orEmpty(),
            roomId = d.getString("roomId").orEmpty().removePrefix("Room ID: ").trim(),
            roomName = d.getString("roomName").orEmpty().removePrefix("Room: ").trim(),
            category = d.getString("category").orEmpty(),
            description = d.getString("description").orEmpty(),
            imageUrl = d.getString("imageUrl").orEmpty(),
            legacyImage = d.getString("imageBase64").orEmpty(),
            status = d.getString("status") ?: IssueStatus.NEW,
            ownerNote = d.getString("ownerNote").orEmpty(),
            timestamp = d.getLong("timestamp") ?: 0,
            updatedAt = d.getLong("updatedAt") ?: 0,
        )
    }
}

data class ResidenceForm(
    val id: String = "",
    val uid: String = "",
    val name: String = "",
    val dob: String = "",
    val gender: String = "",
    val cccd: String = "",
    val phone: String = "",
    val email: String = "",
    val permanentAddress: String = "",
    val temporaryAddress: String = "",
    val currentAddress: String = "",
    val occupation: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val timestamp: Long = 0,
    val exported: Boolean = false,
) {
    fun toMap() = hashMapOf<String, Any>(
        "uid" to uid, "name" to name, "dob" to dob, "gender" to gender, "cccd" to cccd,
        "phone" to phone, "email" to email, "permanentAddress" to permanentAddress,
        "temporaryAddress" to temporaryAddress, "currentAddress" to currentAddress,
        "occupation" to occupation, "roomId" to roomId, "roomName" to roomName,
        "timestamp" to timestamp,
    )

    companion object {
        fun from(d: DocumentSnapshot) = ResidenceForm(
            id = d.id,
            uid = d.getString("uid").orEmpty(),
            name = d.getString("name").orEmpty(),
            dob = d.getString("dob").orEmpty(),
            gender = d.getString("gender").orEmpty(),
            cccd = d.getString("cccd").orEmpty(),
            phone = d.getString("phone").orEmpty(),
            email = d.getString("email").orEmpty(),
            permanentAddress = d.getString("permanentAddress").orEmpty(),
            temporaryAddress = d.getString("temporaryAddress").orEmpty(),
            currentAddress = d.getString("currentAddress").orEmpty(),
            occupation = d.getString("occupation").orEmpty(),
            roomId = d.getString("roomId").orEmpty(),
            roomName = d.getString("roomName").orEmpty(),
            timestamp = d.getLong("timestamp") ?: 0,
            exported = d.getBoolean("exported") ?: false,
        )
    }
}

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val content: String = "",
    val imageUrl: String = "",
    val timestamp: Long = 0,
) {
    companion object {
        fun from(d: DocumentSnapshot) = ChatMessage(
            d.id, d.getString("senderId").orEmpty(), d.getString("content").orEmpty(),
            d.getString("imageUrl").orEmpty(), d.getLong("timestamp") ?: 0
        )
    }
}

data class Announcement(
    val id: String = "",
    val ownerId: String = "",
    val roomIds: List<String> = emptyList(),
    val kind: String = "notice",   // notice | reminder
    val topic: String = "",
    val message: String = "",
    val timestamp: Long = 0,
) {
    companion object {
        fun from(d: DocumentSnapshot) = Announcement(
            id = d.id,
            ownerId = d.getString("ownerId").orEmpty(),
            roomIds = (d.get("roomIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            kind = d.getString("kind") ?: "notice",
            topic = d.getString("topic").orEmpty(),
            message = d.getString("message").orEmpty(),
            timestamp = d.getLong("timestamp") ?: 0,
        )
    }
}

/** Reads a number field whether it was stored as Long or Double. */
fun DocumentSnapshot.num(field: String): Number? = get(field) as? Number

/** Usage of one month = this month's meter value minus the previous reading. */
data class MonthUsage(val reading: MeterReading, val prev: MeterReading?) {
    val month get() = reading.month
    val electric: Long? get() = prev?.let { (reading.electric - it.electric).coerceAtLeast(0) }
    val water: Long? get() = prev?.let { (reading.water - it.water).coerceAtLeast(0) }
}

/** One reading per month (latest wins), oldest first, each paired with the month before it. */
fun usages(readings: List<MeterReading>): List<MonthUsage> {
    val perMonth = readings.filter { it.month.isNotEmpty() }
        .groupBy { it.month }
        .map { (_, list) -> list.maxBy { it.timestamp } }
        .sortedBy { it.month }
    return perMonth.mapIndexed { i, r -> MonthUsage(r, perMonth.getOrNull(i - 1)) }
}
