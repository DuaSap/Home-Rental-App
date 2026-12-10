package com.example.fyp.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

/*
 * Queries avoid whereEqualTo + orderBy so no composite index is needed:
 * results are sorted on the device (lists here are small).
 */

private val db get() = FirebaseFirestore.getInstance()
private val auth get() = FirebaseAuth.getInstance()

/** Null when signed out, or when Firebase is not running (Compose previews). */
val currentUid: String? get() = runCatching { auth.currentUser?.uid }.getOrNull()

private fun tenantsOf(snap: com.google.firebase.firestore.DocumentSnapshot): List<String> =
    (snap.get("tenants") as? List<*>)?.filterIsInstance<String>() ?: emptyList()

/** Room people fields written together, so `currentPeople` always equals the list size. */
private fun peopleFields(tenants: List<String>) = mapOf("tenants" to tenants, "currentPeople" to tenants.size)

/** Frees a tenant's roomId if it still points at [roomId]. Missing or moved users are skipped. */
private suspend fun releaseTenant(uid: String, roomId: String) {
    runCatching {
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("roomId") == roomId) ref.update("roomId", "").await()
    }
}

/** Deletes every document matched by [query], 400 per batch. */
private suspend fun deleteAll(query: Query) {
    query.get().await().documents.map { it.reference }.chunked(400).forEach { part ->
        val b = db.batch(); part.forEach { b.delete(it) }; b.commit().await()
    }
}

/** Snapshot listener as a Flow. Errors end in an empty list instead of crashing the UI. */
private fun <T> Query.listen(map: (com.google.firebase.firestore.DocumentSnapshot) -> T): Flow<List<T>> = callbackFlow {
    val reg = addSnapshotListener { snap, err ->
        if (err != null) { trySend(emptyList()); return@addSnapshotListener }
        trySend(snap?.documents?.map(map) ?: emptyList())
    }
    awaitClose { reg.remove() }
}

private fun <T> Iterable<List<T>>.flat(): List<T> = flatten()

/**
 * whereIn, split and merged. Security rules look up each room once per value and allow
 * at most 10 lookups per query, so chunks hold 10 room ids (whereIn itself allows 30).
 */
private fun <T> inChunks(field: String, collection: String, ids: List<String>, map: (com.google.firebase.firestore.DocumentSnapshot) -> T): Flow<List<T>> {
    if (ids.isEmpty()) return flowOf(emptyList())
    val flows = ids.distinct().chunked(10).map { db.collection(collection).whereIn(field, it).listen(map) }
    return combine(flows) { parts -> parts.toList().flat() }
}

// ======================================================================== Auth

object AuthRepo {
    val user: FirebaseUser? get() = runCatching { auth.currentUser }.getOrNull()

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    suspend fun signInWithGoogle(idToken: String) {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun signOut() = auth.signOut()

    val hasPasswordLogin: Boolean
        get() = user?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true

    suspend fun reauthenticate(currentPassword: String) {
        val u = auth.currentUser ?: error("Chưa đăng nhập")
        u.reauthenticate(EmailAuthProvider.getCredential(u.email.orEmpty(), currentPassword)).await()
    }

    suspend fun updateEmail(email: String) { auth.currentUser?.verifyBeforeUpdateEmail(email)?.await() }
    suspend fun updatePassword(pw: String) { auth.currentUser?.updatePassword(pw)?.await() }
}

// ======================================================================== Users

object UserRepo {
    fun observe(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { s, _ ->
            trySend(if (s != null && s.exists()) UserProfile.from(s) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(uid: String, cacheOnly: Boolean = false): UserProfile? =
        db.collection("users").document(uid)
            .get(if (cacheOnly) com.google.firebase.firestore.Source.CACHE else com.google.firebase.firestore.Source.DEFAULT)
            .await().takeIf { it.exists() }?.let(UserProfile::from)

    suspend fun getMany(ids: List<String>): List<UserProfile> = ids.distinct().mapNotNull { runCatching { get(it) }.getOrNull() }

    /** Called from the role picker after sign-up (keeps an existing room if any). */
    suspend fun saveRole(role: String, name: String, phone: String) {
        val u = auth.currentUser ?: error("Chưa đăng nhập")
        val existing = get(u.uid)
        val data = hashMapOf<String, Any>(
            "id" to u.uid,
            "name" to name.ifBlank { existing?.name?.takeIf { it.isNotBlank() } ?: u.displayName ?: "Người dùng" },
            "email" to (u.email ?: ""),
            "role" to role,
            "phone" to phone.ifBlank { existing?.phone.orEmpty() },
            "createdAt" to (existing?.createdAt?.takeIf { it > 0 } ?: System.currentTimeMillis()),
        )
        if (existing == null) data["roomId"] = ""
        db.collection("users").document(u.uid).set(data, SetOptions.merge()).await()
    }

    suspend fun update(uid: String, fields: Map<String, Any>) {
        db.collection("users").document(uid).set(fields, SetOptions.merge()).await()
    }

    /** Tenant account removal: frees the room slot, deletes own data, then the Auth user. */
    suspend fun deleteTenant() {
        val u = auth.currentUser ?: return
        val uid = u.uid
        val roomId = get(uid)?.roomId.orEmpty()
        if (roomId.isNotEmpty()) {
            val roomRef = db.collection("rooms").document(roomId)
            db.runTransaction { tx ->
                val snap = tx.get(roomRef)
                val tenants = tenantsOf(snap)
                if (snap.exists() && uid in tenants) tx.update(roomRef, peopleFields(tenants - uid))
                null
            }.await()
        }
        runCatching {
            db.collection("room_stays").whereEqualTo("tenantId", uid).whereEqualTo("leftAt", 0L).get().await().documents.forEach {
                it.reference.update(mapOf("leftAt" to System.currentTimeMillis(), "leftReason" to "account_deleted")).await()
            }
        }
        val requests = db.collection("room_requests").whereEqualTo("tenantId", uid).get().await()
        val batch = db.batch()
        requests.documents.forEach { batch.delete(it.reference) }
        batch.delete(db.collection("tenant_forms").document(uid))
        batch.delete(db.collection("users").document(uid))
        batch.commit().await()
        u.delete().await()
    }

    /** Owner account removal: deletes every room with all its data, frees tenants, then the Auth user. */
    suspend fun deleteOwner() {
        val u = auth.currentUser ?: return
        RoomRepo.owned(u.uid).forEach { RoomRepo.delete(it.id) }
        deleteAll(db.collection("announcements").whereEqualTo("ownerId", u.uid))
        db.collection("users").document(u.uid).delete().await()
        u.delete().await()
    }
}

// ======================================================================== Rooms

object RoomRepo {
    fun observeOwned(ownerId: String): Flow<List<Room>> =
        db.collection("rooms").whereEqualTo("ownerId", ownerId).listen(Room::from)
            .let { f -> kotlinx.coroutines.flow.flow { f.collect { emit(it.sortedBy { r -> r.roomNumber.padStart(6, '0') }) } } }

    fun observe(roomId: String): Flow<Room?> = callbackFlow {
        if (roomId.isEmpty()) { trySend(null); awaitClose { }; return@callbackFlow }
        val reg = db.collection("rooms").document(roomId).addSnapshotListener { s, _ ->
            trySend(if (s != null && s.exists()) Room.from(s) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(roomId: String): Room? =
        if (roomId.isEmpty()) null else db.collection("rooms").document(roomId).get().await().takeIf { it.exists() }?.let(Room::from)

    suspend fun owned(ownerId: String): List<Room> =
        db.collection("rooms").whereEqualTo("ownerId", ownerId).get().await().documents.map(Room::from)

    suspend fun create(
        roomNumber: String, price: Long, address: String, maxPeople: Int,
        electricPrice: Long, waterPrice: Long, fees: List<Fee>, block: String = "",
    ): Room {
        val uid = currentUid ?: error("Chưa đăng nhập")
        fun data(id: String) = hashMapOf(
            "roomId" to id, "roomNumber" to roomNumber, "price" to price, "address" to address,
            "ownerId" to uid, "maxPeople" to maxPeople, "currentPeople" to 0, "tenants" to emptyList<String>(),
            "electricPrice" to electricPrice, "waterPrice" to waterPrice, "fees" to fees.toMaps(),
            "block" to block, "maintenance" to false,
        )
        // Room code = document id: one letter + six digits, e.g. "A123456" (no I or O, they look like 1 and 0).
        // Check and write in one transaction: if another room takes the code meanwhile, Firestore
        // re-runs it, it sees the room and we try a new code. A room is never overwritten.
        var ref: com.google.firebase.firestore.DocumentReference? = null
        for (attempt in 0 until 8) {
            val code = "ABCDEFGHJKLMNPQRSTUVWXYZ".random() + (0 until 6).map { "0123456789".random() }.joinToString("")
            val candidate = db.collection("rooms").document(code)
            val created = db.runTransaction { tx ->
                if (tx.get(candidate).exists()) false else { tx.set(candidate, data(code)); true }
            }.await()
            if (created) { ref = candidate; break }
        }
        // Practically unreachable (8 taken codes in a row): fall back to Firestore's own unique id.
        val room = ref ?: db.collection("rooms").document().also { it.set(data(it.id)).await() }
        return Room(room.id, roomNumber, uid, price, address, maxPeople, 0, emptyList(), electricPrice, waterPrice, fees, block)
    }

    suspend fun update(
        roomId: String, roomNumber: String, price: Long, address: String, maxPeople: Int,
        electricPrice: Long, waterPrice: Long, fees: List<Fee>, block: String, maintenance: Boolean,
    ) {
        db.collection("rooms").document(roomId).update(
            mapOf(
                "roomNumber" to roomNumber, "price" to price, "address" to address, "maxPeople" to maxPeople,
                "electricPrice" to electricPrice, "waterPrice" to waterPrice, "fees" to fees.toMaps(),
                "block" to block, "maintenance" to maintenance,
            )
        ).await()
    }

    /** Removes a tenant from the room and resets their roomId. */
    suspend fun removeTenant(roomId: String, tenantId: String) {
        val roomRef = db.collection("rooms").document(roomId)
        val userRef = db.collection("users").document(tenantId)
        db.runTransaction { tx ->
            val snap = tx.get(roomRef)
            val user = runCatching { tx.get(userRef) }.getOrNull()
            tx.update(roomRef, peopleFields(tenantsOf(snap) - tenantId))
            if (user != null && user.exists() && user.getString("roomId") == roomId) tx.update(userRef, "roomId", "")
            null
        }.await()
        runCatching { StayRepo.close(roomId, tenantId) }
        runCatching { db.collection("room_requests").document(JoinRequest.idOf(roomId, tenantId)).delete().await() }
    }

    /** Deletes a room plus everything that points to it, and frees its tenants. */
    suspend fun delete(roomId: String) {
        val roomRef = db.collection("rooms").document(roomId)
        val room = roomRef.get().await()
        if (!room.exists()) return
        // The rules check ownership through the room, so the room document goes last.
        tenantsOf(room).forEach { releaseTenant(it, roomId) }
        listOf("room_requests", "bills", "bills_final", "tenant_reports", "tenant_forms", "announcements").forEach {
            val q = db.collection(it).whereEqualTo("roomId", roomId)
            // Announcements are readable by their author: the query must say so for the rules.
            deleteAll(if (it == "announcements") q.whereEqualTo("ownerId", currentUid) else q)
        }
        deleteAll(db.collection("messages").document(roomId).collection("chat"))
        currentUid?.let { deleteAll(db.collection("room_stays").whereEqualTo("ownerId", it).whereEqualTo("roomId", roomId)) }
        roomRef.delete().await()
    }
}

// ======================================================================== Tenant history

object StayRepo {
    fun fields(roomId: String, tenantId: String, name: String, phone: String, joinedAt: Long, leftAt: Long = 0, reason: String = "") =
        hashMapOf<String, Any>(
            "roomId" to roomId, "ownerId" to (currentUid ?: ""), "tenantId" to tenantId,
            "tenantName" to name, "tenantPhone" to phone, "joinedAt" to joinedAt, "leftAt" to leftAt, "leftReason" to reason,
        )

    /** Every stay in the owner's room, newest first. */
    fun observeForRoom(roomId: String): Flow<List<RoomStay>> {
        val uid = currentUid ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("room_stays").whereEqualTo("ownerId", uid).whereEqualTo("roomId", roomId)
            .listen(RoomStay::from)
            .let { f -> kotlinx.coroutines.flow.flow { f.collect { emit(it.sortedByDescending { s -> s.joinedAt }) } } }
    }

    /**
     * Marks the tenant as moved out. Tenants who moved in before history existed get a closed
     * record built from their accepted request, so they still show up.
     */
    suspend fun close(roomId: String, tenantId: String) {
        val uid = currentUid ?: return
        val now = System.currentTimeMillis()
        val open = db.collection("room_stays").whereEqualTo("ownerId", uid).whereEqualTo("roomId", roomId)
            .whereEqualTo("tenantId", tenantId).whereEqualTo("leftAt", 0L).get().await().documents
        if (open.isNotEmpty()) {
            open.forEach { it.reference.update(mapOf("leftAt" to now, "leftReason" to "removed")).await() }
            return
        }
        val req = runCatching { db.collection("room_requests").document(JoinRequest.idOf(roomId, tenantId)).get().await() }.getOrNull()
        val user = runCatching { UserRepo.get(tenantId) }.getOrNull()
        val joined = req?.getLong("decidedAt") ?: req?.getLong("timestamp") ?: 0L
        db.collection("room_stays").document("${roomId}_${tenantId}_$joined").set(
            fields(
                roomId, tenantId, user?.name ?: req?.getString("tenantName").orEmpty(),
                user?.phone?.ifEmpty { user.email } ?: req?.getString("tenantPhone").orEmpty(), joined, now, "removed",
            )
        ).await()
    }
}

// ======================================================================== Join requests

object RequestRepo {
    fun observeForTenant(uid: String): Flow<List<JoinRequest>> =
        db.collection("room_requests").whereEqualTo("tenantId", uid).listen(JoinRequest::from)

    fun observeForRooms(roomIds: List<String>): Flow<List<JoinRequest>> =
        kotlinx.coroutines.flow.flow {
            inChunks("roomId", "room_requests", roomIds, JoinRequest::from).collect { emit(it.sortedByDescending { r -> r.timestamp }) }
        }

    fun observePendingForRooms(roomIds: List<String>): Flow<List<JoinRequest>> =
        kotlinx.coroutines.flow.flow {
            inChunks("roomId", "room_requests", roomIds, JoinRequest::from).collect { list ->
                emit(list.filter { it.status == "pending" }.sortedByDescending { it.timestamp })
            }
        }

    /** Sends a request after the same checks as before (one room per tenant, room not full, no duplicate). */
    suspend fun send(roomCode: String): Room {
        val uid = currentUid ?: error("Chưa đăng nhập")
        val me = UserRepo.get(uid)
        if (!me?.roomId.isNullOrEmpty()) error("Bạn đã ở trong một phòng")
        val raw = roomCode.trim()
        // New codes are upper case (A123456); older codes mix cases, so try as typed first.
        val room = RoomRepo.get(raw) ?: RoomRepo.get(raw.uppercase()) ?: error("Không tìm thấy phòng với mã này")
        if (room.maintenance) error("Phòng này đang bảo trì, chưa nhận người thuê")
        if (room.isFull) error("Phòng này đã đủ người")
        // One request document per tenant and room: sending again re-opens it.
        val ref = db.collection("room_requests").document(JoinRequest.idOf(room.id, uid))
        val existing = runCatching { ref.get().await() }.getOrNull()
        if (existing?.getString("status") == "pending") error("Bạn đã gửi yêu cầu vào phòng này rồi")
        ref.set(
            hashMapOf(
                "roomId" to room.id, "tenantId" to uid, "status" to "pending", "timestamp" to System.currentTimeMillis(),
                "tenantName" to me?.name.orEmpty(), "tenantPhone" to me?.phone?.ifEmpty { me.email }.orEmpty(),
            )
        ).await()
        return room
    }

    suspend fun cancel(requestId: String) { db.collection("room_requests").document(requestId).delete().await() }

    suspend fun accept(req: JoinRequest) {
        if (req.id != JoinRequest.idOf(req.roomId, req.tenantId)) error("Yêu cầu này từ bản app cũ. Nhờ người thuê nhập lại mã phòng.")
        val roomRef = db.collection("rooms").document(req.roomId)
        val requestRef = db.collection("room_requests").document(req.id)
        val userRef = db.collection("users").document(req.tenantId)
        // The owner cannot read a stranger's profile; the rules refuse the update
        // if the tenant is already in a room, and update() fails if the account is gone.
        runCatching { db.runTransaction { tx ->
            val room = tx.get(roomRef)
            val tenants = tenantsOf(room)
            val max = room.getLong("maxPeople") ?: 0
            if (req.tenantId !in tenants && tenants.size >= max) throw IllegalStateException("Phòng đã đủ người")
            tx.update(userRef, "roomId", req.roomId)
            tx.update(roomRef, peopleFields((tenants + req.tenantId).distinct()))
            val now = System.currentTimeMillis()
            tx.update(requestRef, mapOf("status" to "accepted", "decidedAt" to now))
            if (req.tenantId !in tenants) tx.set(
                db.collection("room_stays").document("${req.roomId}_${req.tenantId}_$now"),
                StayRepo.fields(req.roomId, req.tenantId, req.tenantName, req.tenantPhone, now)
            )
            null
        }.await() }.onFailure { e ->
            if (e is IllegalStateException) throw e
            if ("PERMISSION_DENIED" in e.toString() || "NOT_FOUND" in e.toString())
                error("Không thêm được: người này đang ở phòng khác hoặc đã xoá tài khoản.")
            throw e
        }
    }

    suspend fun reject(req: JoinRequest) {
        db.collection("room_requests").document(req.id)
            .update(mapOf("status" to "rejected", "decidedAt" to System.currentTimeMillis())).await()
    }
}

// ======================================================================== Meter readings ("bills")

object MeterRepo {
    fun observeForRoom(roomId: String): Flow<List<MeterReading>> =
        kotlinx.coroutines.flow.flow {
            db.collection("bills").whereEqualTo("roomId", roomId).listen(MeterReading::from)
                .collect { emit(it.sortedByDescending { r -> r.month + r.timestamp.toString().padStart(15, '0') }) }
        }

    fun observeForRooms(roomIds: List<String>): Flow<List<MeterReading>> = inChunks("roomId", "bills", roomIds, MeterReading::from)

    suspend fun forRoom(roomId: String): List<MeterReading> =
        db.collection("bills").whereEqualTo("roomId", roomId).get().await().documents.map(MeterReading::from)
            .sortedByDescending { it.month + it.timestamp.toString().padStart(15, '0') }

    /** One reading per room and month: saving again overwrites that month. */
    suspend fun save(roomId: String, month: String, electric: Long, water: Long, electricUrl: String, waterUrl: String) {
        val existing = db.collection("bills").whereEqualTo("roomId", roomId).whereEqualTo("month", month).get().await().documents
        val data = hashMapOf<String, Any>(
            "roomId" to roomId, "month" to month, "electric" to electric, "water" to water,
            "electricImageUrl" to electricUrl, "waterImageUrl" to waterUrl,
            "timestamp" to System.currentTimeMillis(),
        )
        if (existing.isEmpty()) db.collection("bills").add(data).await()
        else {
            existing.first().reference.set(data).await()
            existing.drop(1).forEach { it.reference.delete() }
        }
    }
}

// ======================================================================== Bills ("bills_final")

object BillRepo {
    fun observeForRoom(roomId: String): Flow<List<Bill>> =
        kotlinx.coroutines.flow.flow {
            db.collection("bills_final").whereEqualTo("roomId", roomId).listen(Bill::from)
                .collect { emit(it.sortedByDescending { b -> b.month + b.timestamp.toString().padStart(15, '0') }) }
        }

    fun observeForRooms(roomIds: List<String>): Flow<List<Bill>> = inChunks("roomId", "bills_final", roomIds, Bill::from)

    fun observe(billId: String): Flow<Bill?> = callbackFlow {
        val reg = db.collection("bills_final").document(billId).addSnapshotListener { s, _ ->
            trySend(if (s != null && s.exists()) Bill.from(s) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun get(billId: String): Bill? = db.collection("bills_final").document(billId).get().await().takeIf { it.exists() }?.let(Bill::from)

    private fun Bill.toMap() = hashMapOf<String, Any>(
        "roomId" to roomId, "month" to month,
        "electricFrom" to electricFrom, "electricTo" to electricTo, "waterFrom" to waterFrom, "waterTo" to waterTo,
        "electricUsage" to electricUsage, "waterUsage" to waterUsage,
        // legacy names kept so older app versions still read the same values
        "electric" to electricUsage, "water" to waterUsage, "houseFee" to roomFee,
        "electricPrice" to electricPrice, "waterPrice" to waterPrice, "roomFee" to roomFee,
        "fees" to fees.toMaps(),
        "total" to total, "status" to status, "dueDate" to dueDate, "note" to note,
        "timestamp" to (if (timestamp > 0) timestamp else System.currentTimeMillis()),
    )

    /** Creates the bill, or replaces the open bill of the same room+month (no duplicates). */
    suspend fun saveNew(bill: Bill): String {
        val same = db.collection("bills_final").whereEqualTo("roomId", bill.roomId).whereEqualTo("month", bill.month).get().await()
            .documents.map(Bill::from).filter { it.status != BillStatus.CANCELLED }
        val target = same.firstOrNull()
        return if (target == null) db.collection("bills_final").add(bill.toMap()).await().id
        else { db.collection("bills_final").document(target.id).set(bill.copy(timestamp = System.currentTimeMillis()).toMap()).await(); target.id }
    }

    suspend fun update(bill: Bill) { db.collection("bills_final").document(bill.id).set(bill.toMap(), SetOptions.merge()).await() }

    suspend fun setStatus(billId: String, status: String) {
        val now = System.currentTimeMillis()
        val extra = when (status) {
            BillStatus.REPORTED -> mapOf("reportedAt" to now)
            BillStatus.PAID -> mapOf("paidAt" to now)
            BillStatus.CANCELLED -> mapOf("cancelledAt" to now)
            else -> emptyMap()
        }
        db.collection("bills_final").document(billId).update(mapOf("status" to status) + extra).await()
    }
}

// ======================================================================== Issues ("tenant_reports")

object IssueRepo {
    fun observeForTenant(uid: String): Flow<List<Issue>> =
        kotlinx.coroutines.flow.flow {
            db.collection("tenant_reports").whereEqualTo("uid", uid).listen(Issue::from).collect { emit(it.sortedByDescending { i -> i.timestamp }) }
        }

    fun observeForRooms(roomIds: List<String>): Flow<List<Issue>> =
        kotlinx.coroutines.flow.flow {
            inChunks("roomId", "tenant_reports", roomIds, Issue::from).collect { emit(it.sortedByDescending { i -> i.timestamp }) }
        }

    fun observe(id: String): Flow<Issue?> = callbackFlow {
        val reg = db.collection("tenant_reports").document(id).addSnapshotListener { s, _ ->
            trySend(if (s != null && s.exists()) Issue.from(s) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun create(roomId: String, roomName: String, category: String, description: String, imageUrl: String?, publicId: String?) {
        val uid = currentUid ?: error("Chưa đăng nhập")
        db.collection("tenant_reports").add(
            hashMapOf(
                "uid" to uid, "roomId" to roomId, "roomName" to roomName, "category" to category,
                "description" to description, "imageUrl" to imageUrl, "imagePublicId" to publicId,
                "status" to IssueStatus.NEW, "timestamp" to System.currentTimeMillis(),
            )
        ).await()
    }

    suspend fun update(id: String, status: String, note: String) {
        db.collection("tenant_reports").document(id)
            .update(mapOf("status" to status, "ownerNote" to note, "updatedAt" to System.currentTimeMillis())).await()
    }
}

// ======================================================================== Residence forms

object FormRepo {
    suspend fun get(uid: String): ResidenceForm? =
        db.collection("tenant_forms").document(uid).get().await().takeIf { it.exists() }?.let(ResidenceForm::from)

    suspend fun submit(form: ResidenceForm) { db.collection("tenant_forms").document(form.uid).set(form.toMap()).await() }

    fun observeForRooms(roomIds: List<String>): Flow<List<ResidenceForm>> =
        kotlinx.coroutines.flow.flow { inChunks("roomId", "tenant_forms", roomIds, ResidenceForm::from).collect { emit(it.sortedBy { f -> f.roomName }) } }

    fun observe(id: String): Flow<ResidenceForm?> = callbackFlow {
        val reg = db.collection("tenant_forms").document(id).addSnapshotListener { s, _ ->
            trySend(if (s != null && s.exists()) ResidenceForm.from(s) else null)
        }
        awaitClose { reg.remove() }
    }

    suspend fun delete(id: String) { db.collection("tenant_forms").document(id).delete().await() }

    suspend fun markExported(ids: List<String>) {
        ids.forEach { db.collection("tenant_forms").document(it).set(mapOf("exported" to true), SetOptions.merge()).await() }
    }
}

// ======================================================================== Chat

object ChatRepo {
    fun observe(roomId: String): Flow<List<ChatMessage>> =
        kotlinx.coroutines.flow.flow {
            db.collection("messages").document(roomId).collection("chat").listen(ChatMessage::from)
                .collect { emit(it.sortedBy { m -> m.timestamp }) }
        }

    /** Latest message per room, for the owner's chat list. */
    fun observeLast(roomId: String): Flow<ChatMessage?> = callbackFlow {
        val reg = db.collection("messages").document(roomId).collection("chat")
            .orderBy("timestamp", Query.Direction.DESCENDING).limit(1)
            .addSnapshotListener { s, _ -> trySend(s?.documents?.firstOrNull()?.let(ChatMessage::from)) }
        awaitClose { reg.remove() }
    }

    /** Messages from others newer than [since] (unread badge). Single-field filter: no index needed. */
    fun observeUnread(roomId: String, since: Long, me: String): Flow<Int> = callbackFlow {
        val reg = db.collection("messages").document(roomId).collection("chat")
            .whereGreaterThan("timestamp", since)
            .addSnapshotListener { s, _ -> trySend(s?.documents?.count { it.getString("senderId") != me } ?: 0) }
        awaitClose { reg.remove() }
    }

    suspend fun send(roomId: String, text: String, imageUrl: String? = null) {
        val uid = currentUid ?: return
        val data = hashMapOf<String, Any>("senderId" to uid, "content" to text, "timestamp" to System.currentTimeMillis())
        if (imageUrl != null) data["imageUrl"] = imageUrl
        db.collection("messages").document(roomId).collection("chat").add(data).await()
    }
}

// ======================================================================== Announcements & reminders

object AnnouncementRepo {
    fun observeForRoom(roomId: String): Flow<List<Announcement>> =
        if (roomId.isEmpty()) flowOf(emptyList()) else kotlinx.coroutines.flow.flow {
            db.collection("announcements").whereEqualTo("roomId", roomId).listen(Announcement::from)
                .collect { emit(it.sortedByDescending { a -> a.timestamp }) }
        }

    fun observeByOwner(ownerId: String): Flow<List<Announcement>> =
        kotlinx.coroutines.flow.flow {
            db.collection("announcements").whereEqualTo("ownerId", ownerId).listen(Announcement::from)
                .collect { emit(it.sortedByDescending { a -> a.timestamp }) }
        }

    /** Writes one document per room, so the rules can check each room on its own. */
    suspend fun send(roomIds: List<String>, kind: String, topic: String, message: String) {
        val uid = currentUid ?: error("Chưa đăng nhập")
        val now = System.currentTimeMillis()
        val batch = db.batch()
        roomIds.distinct().forEach { roomId ->
            batch.set(
                db.collection("announcements").document(),
                hashMapOf(
                    "ownerId" to uid, "roomId" to roomId, "roomIds" to listOf(roomId), "kind" to kind, "topic" to topic,
                    "message" to message, "timestamp" to now,
                )
            )
        }
        batch.commit().await()
    }
}
