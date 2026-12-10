package com.example.fyp.data

import java.text.Normalizer

/** A Vietnamese bank in the NAPAS network. [bin] is its 6-digit code inside a VietQR. */
data class Bank(val short: String, val name: String, val bin: String, val aliases: List<String> = emptyList())

object Banks {
    val all = listOf(
        Bank("Vietcombank", "Ngoại thương Việt Nam", "970436", listOf("vcb", "ngoai thuong")),
        Bank("VietinBank", "Công thương Việt Nam", "970415", listOf("ctg", "cong thuong", "vietin")),
        Bank("BIDV", "Đầu tư và Phát triển Việt Nam", "970418", listOf("dau tu va phat trien")),
        Bank("Agribank", "Nông nghiệp và Phát triển Nông thôn", "970405", listOf("nong nghiep", "vba")),
        Bank("Techcombank", "Kỹ thương Việt Nam", "970407", listOf("tcb", "ky thuong")),
        Bank("MB Bank", "Quân đội", "970422", listOf("mb", "mbbank", "quan doi")),
        Bank("ACB", "Á Châu", "970416", listOf("a chau")),
        Bank("VPBank", "Việt Nam Thịnh Vượng", "970432", listOf("vp", "thinh vuong")),
        Bank("TPBank", "Tiên Phong", "970423", listOf("tp", "tien phong")),
        Bank("Sacombank", "Sài Gòn Thương Tín", "970403", listOf("stb", "sai gon thuong tin")),
        Bank("HDBank", "Phát triển TP.HCM", "970437", listOf("hd")),
        Bank("VIB", "Quốc tế Việt Nam", "970441", listOf("quoc te")),
        Bank("SHB", "Sài Gòn – Hà Nội", "970443", listOf("sai gon ha noi")),
        Bank("Eximbank", "Xuất Nhập khẩu Việt Nam", "970431", listOf("eib", "xuat nhap khau")),
        Bank("MSB", "Hàng Hải Việt Nam", "970426", listOf("maritime", "hang hai")),
        Bank("OCB", "Phương Đông", "970448", listOf("phuong dong")),
        Bank("SeABank", "Đông Nam Á", "970440", listOf("sea", "dong nam a")),
        Bank("LPBank", "Lộc Phát Việt Nam (LienVietPostBank)", "970449", listOf("lienvietpostbank", "lienviet", "loc phat", "lpb")),
        Bank("Nam A Bank", "Nam Á", "970428", listOf("nam a", "namabank")),
        Bank("Bac A Bank", "Bắc Á", "970409", listOf("bac a", "bacabank")),
        Bank("ABBANK", "An Bình", "970425", listOf("ab", "an binh")),
        Bank("BVBank", "Bản Việt (Viet Capital)", "970454", listOf("ban viet", "vietcapital", "viet capital")),
        Bank("PVcomBank", "Đại chúng Việt Nam", "970412", listOf("pvcom", "dai chung")),
        Bank("Kienlongbank", "Kiên Long", "970452", listOf("kien long", "klb")),
        Bank("NCB", "Quốc Dân", "970419", listOf("quoc dan")),
        Bank("Saigonbank", "Sài Gòn Công Thương", "970400", listOf("sai gon cong thuong", "sgb")),
        Bank("SCB", "Sài Gòn", "970429", listOf("sai gon")),
        Bank("VietABank", "Việt Á", "970427", listOf("viet a", "vab")),
        Bank("Vietbank", "Việt Nam Thương Tín", "970433", listOf("viet nam thuong tin")),
        Bank("BaoViet Bank", "Bảo Việt", "970438", listOf("bao viet", "bvb")),
        Bank("PGBank", "Thịnh vượng và Phát triển", "970430", listOf("pg")),
        Bank("GPBank", "Dầu Khí Toàn Cầu", "970408", listOf("gp", "dau khi")),
        Bank("Shinhan Bank", "Shinhan Việt Nam", "970424", listOf("shinhan")),
        Bank("Woori Bank", "Woori Việt Nam", "970457", listOf("woori")),
        Bank("Cake", "Cake by VPBank", "546034", listOf("cake by vpbank")),
        Bank("Ubank", "Ubank by VPBank", "546035", listOf("ubank by vpbank")),
        Bank("Timo", "Timo by Bản Việt", "963388", listOf("timo by ban viet")),
    )

    /** The bank a saved name refers to: exact short name first, then aliases, ignoring case and accents. */
    fun find(saved: String?): Bank? {
        val key = plain(saved.orEmpty()).replace(" bank", "").trim()
        if (key.isEmpty()) return null
        return all.firstOrNull { plain(it.short).replace(" bank", "") == key }
            ?: all.firstOrNull { b -> b.aliases.any { plain(it) == key } }
            ?: all.firstOrNull { b -> key.startsWith(plain(b.short).replace(" bank", "") + " ") }
    }

    fun search(query: String): List<Bank> {
        val q = plain(query).trim()
        if (q.isEmpty()) return all
        return all.filter { b -> listOf(b.short, b.name, b.bin).plus(b.aliases).any { plain(it).contains(q) } }
    }
}

/** Lower case, no Vietnamese accents ("Ngoại thương" -> "ngoai thuong"). */
fun plain(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd').replace('Đ', 'D').lowercase()

/**
 * VietQR (NAPAS, built on EMVCo): a text that every Vietnamese banking app turns into a
 * pre-filled transfer. Each field is id + 2-digit length + value; the last one is a CRC.
 */
object VietQr {
    private fun f(id: String, value: String) = id + value.length.toString().padStart(2, '0') + value

    /**
     * @param amount VND; 0 leaves the amount for the payer to type.
     * @param note transfer content, sent without accents (some banks reject them), at most 25 characters.
     */
    fun payload(bin: String, account: String, amount: Long = 0, note: String = ""): String {
        val acct = account.filter { it.isLetterOrDigit() }
        require(bin.length == 6 && bin.all(Char::isDigit)) { "Mã ngân hàng không hợp lệ" }
        require(acct.isNotEmpty() && acct.length <= 19) { "Số tài khoản không hợp lệ" }
        val beneficiary = f("00", bin) + f("01", acct)
        val merchant = f("00", "A000000727") + f("01", beneficiary) + f("02", "QRIBFTTA")
        val text = plain(note).uppercase().filter { it.isLetterOrDigit() || it == ' ' }.trim().take(25)
        val body = buildString {
            append(f("00", "01"))
            append(f("01", if (amount > 0) "12" else "11")) // 12: one bill with an amount, 11: reusable
            append(f("38", merchant))
            append(f("53", "704"))                            // VND
            if (amount > 0) append(f("54", amount.toString()))
            append(f("58", "VN"))
            if (text.isNotEmpty()) append(f("62", f("08", text)))
            append("6304")
        }
        return body + crc16(body)
    }

    /** CRC-16/CCITT-FALSE (poly 0x1021, start 0xFFFF), 4 upper-case hex digits. */
    fun crc16(s: String): String {
        var crc = 0xFFFF
        for (b in s.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }

    /** Payload for an owner, or null when their bank or account is missing or unknown. */
    fun forOwner(owner: UserProfile?, amount: Long, note: String): String? {
        val bank = Banks.find(owner?.bankName) ?: return null
        return runCatching { payload(bank.bin, owner!!.bankAccount, amount, note) }.getOrNull()
    }
}
