package io.github.leandromeda.nfcpulse

import io.github.leandromeda.nfcpulse.data.nfc.HexUtils
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toReversedHex
import io.github.leandromeda.nfcpulse.data.nfc.NfcManufacturers
import io.github.leandromeda.nfcpulse.data.updater.VersionComparator
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcPulseUnitTest {

    @Test
    fun manufacturerDetection_identifiesNxpAndSt() {
        val nxpUid = HexUtils.hexToBytes("04A1B2C3D4E5F6")
        assertEquals("NXP Semiconductors", NfcManufacturers.identifyManufacturer(nxpUid, listOf("NfcA", "Ndef")))

        val stUid = HexUtils.hexToBytes("02112233445566")
        assertEquals("STMicroelectronics", NfcManufacturers.identifyManufacturer(stUid, listOf("NfcA")))
    }

    @Test
    fun chipClassifier_detectsNtagVariants() {
        assertEquals(
            "NXP NTAG213 (NFC Forum Type 2)",
            NfcManufacturers.identifyChipModel(listOf("NfcA", "MifareUltralight", "Ndef"), 0x00, "0044", 137)
        )
        assertEquals(
            "NXP NTAG215 (NFC Forum Type 2)",
            NfcManufacturers.identifyChipModel(listOf("NfcA", "MifareUltralight", "Ndef"), 0x00, "0044", 492)
        )
        assertEquals(
            "NXP NTAG216 (NFC Forum Type 2)",
            NfcManufacturers.identifyChipModel(listOf("NfcA", "MifareUltralight", "Ndef"), 0x00, "0044", 868)
        )
    }

    @Test
    fun hexUtils_roundTripsCleanly() {
        val raw = byteArrayOf(0x04, 0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte())
        assertEquals("04:DE:AD:BE:EF", raw.toHex(":"))
        assertEquals("EF:BE:AD:DE:04", raw.toReversedHex(":"))
        assertArrayEquals(raw, HexUtils.hexToBytes("04 DE AD BE EF"))
    }

    @Test
    fun apduStatusDecoder_explainsCommonStatusWords() {
        assertEquals("Sucesso (OK)", NfcManufacturers.decodeApduStatusWord("9000"))
        assertTrue(NfcManufacturers.decodeApduStatusWord("6A82").contains("não encontrado"))
    }

    @Test
    fun versionComparator_handlesSemverAndPrefix() {
        assertTrue(VersionComparator.compare("v1.0.1", "1.0.0") > 0)
        assertTrue(VersionComparator.compare("v1.1.0", "v1.0.9") > 0)
        assertEquals(0, VersionComparator.compare("v1.0.0", "1.0.0"))
        assertTrue(VersionComparator.compare("1.0.0", "1.2.0") < 0)
    }

    @Test
    fun recordDraftSummary_formatsReadablePreview() {
        val wifi = RecordDraft(kind = RecordKind.WIFI, primaryValue = "Casa5G", extraFields = mapOf("auth" to "WPA2"))
        assertTrue(wifi.summary().contains("Casa5G"))
    }
}
