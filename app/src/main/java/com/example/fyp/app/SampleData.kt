package com.example.fyp.app

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.fyp.data.RoomStay
import com.example.fyp.data.Announcement
import com.example.fyp.data.Bill
import com.example.fyp.data.BillStatus
import com.example.fyp.data.ChatMessage
import com.example.fyp.data.Fee
import com.example.fyp.data.Issue
import com.example.fyp.data.IssueStatus
import com.example.fyp.data.JoinRequest
import com.example.fyp.data.MeterReading
import com.example.fyp.data.ResidenceForm
import com.example.fyp.data.Room
import com.example.fyp.data.UserProfile
import com.example.fyp.data.YearMonth
import com.example.fyp.feature.owner.OwnerData
import com.example.fyp.feature.tenant.TenantData

/**
 * Made-up data matching the Figma screens. When [LocalSample] holds one, screens read
 * from it instead of Firebase: used by Compose @Preview and by the debug "sample" launch.
 */
val LocalSample = staticCompositionLocalOf<SampleData?> { null }

class SampleData(val asOwner: Boolean) {
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L
    private val month = YearMonth.now()
    private fun ym(back: Int) = generateSequence(month) { it.prev() }.drop(back).first()

    // ------------------------------------------------------------ people
    val owner = UserProfile(
        id = "o1", name = "Trần Thị Hoà", email = "hoa.tran@gmail.com", phone = "0903 456 789", role = "owner",
        bankName = "Vietcombank", bankAccount = "0071 0012 34567", bankHolder = "TRAN THI HOA",
        electricPrice = 3500, waterPrice = 25000, fixedFeeName = "Rác & wifi", fixedFee = 100_000,
    )
    val an = UserProfile(id = "t1", name = "Nguyễn Văn An", email = "an.nguyen@gmail.com", phone = "0912 345 678", role = "tenant", roomId = "r101")
    private val tenants = listOf(
        an,
        UserProfile(id = "t2", name = "Lê Thị Mai", phone = "0987 111 222", role = "tenant", roomId = "r101"),
        UserProfile(id = "t3", name = "Phạm Minh Khoa", phone = "0977 333 444", role = "tenant", roomId = "r102"),
        UserProfile(id = "t4", name = "Võ Thu Hà", phone = "0966 555 666", role = "tenant", roomId = "r201"),
    )
    val me get() = if (asOwner) owner else an

    // ------------------------------------------------------------ rooms
    val rooms = listOf(
        Room("r101", "101", "o1", 1_800_000, "12 Nguyễn Trãi, Q.5", 2, 2, listOf("t1", "t2"), 3500, 25000, listOf(Fee("Rác & wifi", 100_000))),
        Room("r102", "102", "o1", 2_200_000, "12 Nguyễn Trãi, Q.5", 2, 1, listOf("t3"), 3500, 25000, listOf(Fee("Rác & wifi", 100_000))),
        Room("r201", "201", "o1", 2_800_000, "12 Nguyễn Trãi, Q.5", 3, 1, listOf("t4"), 3800, 20000, listOf(Fee("Rác & wifi", 100_000), Fee("Gửi xe", 150_000))),
        Room("r202", "202", "o1", 2_000_000, "12 Nguyễn Trãi, Q.5", 2, 0, emptyList(), 3500, 25000, listOf(Fee("Rác & wifi", 100_000))),
    ) + listOf("103", "104", "105", "203", "204", "301", "302", "303").map { n ->
        // Extra rooms so the room map looks like a real building; 105 is under repair.
        Room("r$n", n, "o1", 1_900_000, "12 Nguyễn Trãi, Q.5", 2, if (n in setOf("103", "203", "301")) 1 else 0,
            if (n in setOf("103", "203", "301")) listOf("x$n") else emptyList(), 3500, 25000, listOf(Fee("Rác & wifi", 100_000)),
            maintenance = n == "105")
    }

    // ------------------------------------------------------------ meter readings, 7 months per room
    private val monthlyUse = mapOf("r101" to (122L to 5L), "r102" to (95L to 4L), "r201" to (160L to 7L))
    val readings: List<MeterReading> = monthlyUse.flatMap { (room, use) ->
        var electric = 1200L
        var water = 300L
        (6 downTo 0).mapNotNull { back ->
            electric += use.first + (back * 7 % 11) - 5   // a little different every month
            water += use.second
            if (room == "r102" && back == 0) return@mapNotNull null // not read yet this month
            MeterReading("m-$room-$back", room, ym(back).key, electric, water, timestamp = now - back * 30 * day)
        }
    }

    // ------------------------------------------------------------ bills
    private fun bill(id: String, room: String, back: Int, status: String, extra: Bill.() -> Bill = { this }): Bill {
        val r = rooms.first { it.id == room }
        val (e, w) = monthlyUse.getValue(room)
        val due = ym(back).dueDate()
        return Bill(
            id = id, roomId = room, month = ym(back).key,
            electricFrom = 1000, electricTo = 1000 + e, waterFrom = 200, waterTo = 200 + w,
            electricUsage = e.toDouble(), waterUsage = w.toDouble(), electricPrice = 3500.0, waterPrice = 25000.0,
            roomFee = r.price.toDouble(), fees = listOf(Fee("Rác & wifi", 100_000)),
            status = status, dueDate = due, timestamp = now - back * 30 * day - 2 * day,
            paidAt = if (status == BillStatus.PAID) due - 2 * day else 0,
        ).let { it.copy(total = it.electricCost + it.waterCost + it.roomFee + 100_000) }.extra()
    }

    val bills: List<Bill> = buildList {
        add(bill("b101-0", "r101", 0, BillStatus.UNPAID))
        add(bill("b201-0", "r201", 0, BillStatus.REPORTED) { copy(reportedAt = now - 2 * 3_600_000) })
        add(bill("b102-1", "r102", 1, BillStatus.UNPAID) { copy(dueDate = now - 4 * day) })
        for (back in 1..5) {
            add(bill("b101-$back", "r101", back, BillStatus.PAID) { if (back == 3) copy(paidAt = dueDate + 2 * day) else this })
            add(bill("b201-$back", "r201", back, BillStatus.PAID))
            if (back > 1) add(bill("b102-$back", "r102", back, BillStatus.PAID))
        }
    }

    // ------------------------------------------------------------ requests, issues, forms, chat, notices
    val requests = listOf(
        JoinRequest(JoinRequest.idOf("r202", "t5"), "r202", "t5", "pending", now - 25 * 60_000, "Đỗ Quang Huy", "0938 777 888"),
        JoinRequest(JoinRequest.idOf("r101", "t2"), "r101", "t2", "accepted", now - 40 * day, "Lê Thị Mai", "0987 111 222"),
    )

    val issues = listOf(
        Issue("i1", "t1", "r101", "P.101", "Nước", "Vòi nước nhà tắm bị rỉ\nNước chảy suốt đêm, sàn lúc nào cũng ướt.", status = IssueStatus.NEW, timestamp = now - 3 * 3_600_000),
        Issue("i2", "t3", "r102", "P.102", "Điện", "Bóng đèn hành lang hỏng", status = IssueStatus.IN_PROGRESS, ownerNote = "Thợ qua thay lúc 16h chiều nay", timestamp = now - 2 * day, updatedAt = now - day),
        Issue("i3", "t4", "r201", "P.201", "Khác", "Khoá cửa sổ bị kẹt", status = IssueStatus.DONE, ownerNote = "Đã thay khoá mới", timestamp = now - 12 * day, updatedAt = now - 10 * day),
        Issue("i4", "t1", "r101", "P.101", "Điện", "Ổ cắm gần giường lỏng", status = IssueStatus.DONE, ownerNote = "Đã sửa", timestamp = now - 30 * day, updatedAt = now - 28 * day),
    )

    val forms = listOf(
        ResidenceForm(
            "t1", "t1", "Nguyễn Văn An", "14/03/2001", "Nam", "079201012345", "0912 345 678", "an.nguyen@gmail.com",
            "45 Lê Lợi, TP. Quảng Ngãi", "", "12 Nguyễn Trãi, P.2, Q.5, TP.HCM", "Nhân viên văn phòng, Công ty ABC", "r101", "P.101", now - 5 * day,
        ),
        ResidenceForm(
            "t4", "t4", "Võ Thu Hà", "02/09/1999", "Nữ", "052199004567", "0966 555 666", "", "Phù Cát, Bình Định", "",
            "12 Nguyễn Trãi, P.2, Q.5, TP.HCM", "Giáo viên", "r201", "P.201", now - 40 * day, exported = true,
        ),
    )

    val messages = listOf(
        ChatMessage("c1", "o1", "Chào An, tháng này chị gửi hoá đơn rồi nhé.", timestamp = now - day - 3_600_000),
        ChatMessage("c2", "t1", "Dạ em thấy rồi ạ. Cuối tuần em chuyển nha chị.", timestamp = now - day - 3_000_000),
        ChatMessage("c3", "t1", "Chị ơi vòi nước nhà tắm bị rỉ, em có báo sự cố kèm ảnh rồi ạ.", timestamp = now - 3 * 3_600_000),
        ChatMessage("c4", "o1", "Ok em, chiều nay chị gọi thợ qua xem.", timestamp = now - 2 * 3_600_000),
    )

    val notices = listOf(
        Announcement("a1", "o1", listOf("r101"), "notice", "Cúp nước", "Thứ Bảy này cúp nước từ 8h đến 11h để vệ sinh bồn. Mọi người trữ nước trước nhé.", now - 26 * 3_600_000),
        Announcement("a2", "o1", listOf("r101"), "reminder", "Nhắc tiền", "Hoá đơn tháng ${ym(1).month} đã quá hạn, nhờ bạn thanh toán sớm.", now - 33 * day),
    )

    // ------------------------------------------------------------ what screens ask for
    val people: Map<String, UserProfile> get() = (tenants + owner).associateBy { it.id }

    val tenantData get() = TenantData(
        me = an, room = room("r101"), owner = owner,
        bills = bills.filter { it.roomId == "r101" }.sortedByDescending { it.month },
        readings = readings.filter { it.roomId == "r101" }.sortedByDescending { it.month },
        issues = issues.filter { it.uid == "t1" }, notices = notices, form = forms.first(),
    )

    val ownerData get() = OwnerData(owner, rooms, bills, readings, requests, issues, forms, people)

    private val monthMs = 30L * 24 * 3600 * 1000
    val stays = listOf(
        RoomStay("s1", "r101", "o1", "t1", "Nguyễn Văn An", "0912 345 678", now - 9 * monthMs),
        RoomStay("s2", "r101", "o1", "x1", "Lê Minh Tuấn", "0987 111 222", now - 30 * monthMs, now - 10 * monthMs, "removed"),
        RoomStay("s3", "r101", "o1", "x2", "Phạm Thu Trang", "0903 456 789", now - 42 * monthMs, now - 31 * monthMs, "account_deleted"),
    )
    fun stays(roomId: String?) = stays.filter { it.roomId == roomId }.sortedByDescending { it.joinedAt }

    fun room(id: String?) = rooms.firstOrNull { it.id == id }
    fun bill(id: String?) = bills.firstOrNull { it.id == id }
    fun issue(id: String?) = issues.firstOrNull { it.id == id }
    fun form(id: String?) = forms.firstOrNull { it.id == id }
    fun user(id: String?) = people[id]
    fun chat(roomId: String?) = if (roomId == "r101") messages else emptyList()

    companion object {
        /** Ids used by the previews and the sample launch. */
        const val OPEN_BILL = "b101-0"
        const val REPORTED_BILL = "b201-0"
        const val ROOM = "r101"
    }
}
