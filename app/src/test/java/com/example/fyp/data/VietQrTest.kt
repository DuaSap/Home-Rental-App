package com.example.fyp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietQrTest {
    @Test fun crcMatchesTheStandardCheckValue() {
        // CRC-16/CCITT-FALSE of "123456789" is 0x29B1 by definition.
        assertEquals("29B1", VietQr.crc16("123456789"))
    }

    @Test fun payloadHasAllFieldsInOrder() {
        val p = VietQr.payload("970436", "0071 0012 34567", 2_452_000, "P101 T12")
        assertEquals(
            "000201" + "010212" +
                "3857" + "0010A000000727" + "0127" + "0006970436" + "01130071001234567" + "0208QRIBFTTA" +
                "5303704" + "54072452000" + "5802VN" + "6212" + "0808P101 T12" + "6304",
            p.dropLast(4)
        )
        assertEquals(VietQr.crc16(p.dropLast(4)), p.takeLast(4))
    }

    @Test fun noAmountMakesAReusableCode() {
        val p = VietQr.payload("970422", "123456789")
        assertTrue(p.startsWith("000201010211"))
        assertTrue("54" !in p.substringAfter("5303704").take(2))
    }

    @Test fun noteLosesAccentsAndIsCut() {
        val p = VietQr.payload("970436", "1", 1, "Tiền phòng tháng mười hai năm nay")
        assertTrue(p.contains("0825TIEN PHONG THANG MUOI HAI"))
    }

    @Test fun banksAreFoundFromOldFreeText() {
        assertEquals("970436", Banks.find("Vietcombank")?.bin)
        assertEquals("970436", Banks.find("  vcb ")?.bin)
        assertEquals("970422", Banks.find("MB")?.bin)
        assertEquals("970422", Banks.find("MBBank")?.bin)
        assertEquals("970449", Banks.find("LienVietPostBank")?.bin)
        assertEquals("970405", Banks.find("Agribank chi nhánh Hà Nội")?.bin)
        assertNull(Banks.find("Ngân hàng của tôi"))
        assertNull(VietQr.forOwner(UserProfile(bankName = "???", bankAccount = "1"), 1, ""))
    }
}
