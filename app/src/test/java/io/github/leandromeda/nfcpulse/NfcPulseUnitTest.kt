package io.github.leandromeda.nfcpulse

import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonCodec
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonCommand
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFrame
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFrameParser
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toReversedHex
import io.github.leandromeda.nfcpulse.data.nfc.NfcManufacturers
import io.github.leandromeda.nfcpulse.data.updater.VersionComparator
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        assertTrue(VersionComparator.compare("v1.1.0", "1.0.0") > 0)
        assertTrue(VersionComparator.compare("v1.1.0", "v1.0.9") > 0)
        assertEquals(0, VersionComparator.compare("v1.1.0", "1.1.0"))
        assertTrue(VersionComparator.compare("1.0.0", "1.2.0") < 0)
    }

    @Test
    fun recordDraftSummary_formatsReadablePreview() {
        val wifi = RecordDraft(kind = RecordKind.WIFI, primaryValue = "Casa5G", extraFields = mapOf("auth" to "WPA2"))
        assertTrue(wifi.summary().contains("Casa5G"))
    }

    @Test
    fun chameleonCodec_encodesAndDecodesChunkedFrames() {
        val payload = byteArrayOf(0x02, 0x00, 0xDE.toByte(), 0xAD.toByte())
        val encoded = ChameleonCodec.encodeFrame(ChameleonCommand.GET_APP_VERSION.code, status = 0, data = payload)
        assertEquals(0x11.toByte(), encoded[0])
        assertEquals(0xEF.toByte(), encoded[1])

        var decoded: ChameleonFrame? = null
        val parser = ChameleonFrameParser { decoded = it }
        // Feed in small fragmented BLE-like chunks with leading noise byte
        parser.feed(byteArrayOf(0x00))
        parser.feed(encoded.copyOfRange(0, 5))
        parser.feed(encoded.copyOfRange(5, encoded.size))

        assertNotNull(decoded)
        assertEquals(ChameleonCommand.GET_APP_VERSION.code, decoded!!.command)
        assertEquals(0, decoded!!.status)
        assertArrayEquals(payload, decoded!!.data)
    }

    @Test
    fun chameleonTagType_mapsHfAndLfCodes() {
        assertEquals(ChameleonTagType.MIFARE_1K, ChameleonTagType.fromCode(1001))
        assertEquals(ChameleonTagType.EM410X, ChameleonTagType.fromCode(100))
        assertEquals(ChameleonTagType.HID_PROX, ChameleonTagType.fromCode(200))
    }

    @Test
    fun cardPuterNfcFile_importsAndExportsCleanly() {
        val sample = """
            Filetype: Flipper NFC device
            Version: 4
            Device type: Mifare Classic
            UID: DE AD BE EF
            ATQA: 00 04
            SAK: 08
        """.trimIndent()
        val card = io.github.leandromeda.nfcpulse.data.cardputer.CardPuterAdvBridge
            .parseBruceFlipperNfcFile(sample, "Portaria").getOrThrow()
        assertEquals("DE:AD:BE:EF", card.uidHex)
        assertEquals(ChameleonTagType.MIFARE_1K, card.tagType)
        val exported = io.github.leandromeda.nfcpulse.data.cardputer.CardPuterAdvBridge
            .exportToBruceFlipperNfc(card)
        assertTrue(exported.contains("UID: DE AD BE EF"))
        assertTrue(exported.contains("SAK: 08"))
    }

    @Test
    fun chameleonDfuSlip_encodesAndDecodesSpecialBytes() {
        val raw = byteArrayOf(0x01, 0xC0.toByte(), 0x55, 0xDB.toByte(), 0xDC.toByte(), 0xFF.toByte())
        val encoded = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareUpdater.slipEncode(raw)
        assertEquals(0xC0.toByte(), encoded.last())
        // Ensure no unescaped 0xC0 exists before terminator
        for (i in 0 until encoded.size - 1) {
            assertTrue("Unescaped 0xC0 at $i", (encoded[i].toInt() and 0xFF) != 0xC0)
        }
        val decoded = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareUpdater.slipDecode(
            encoded.copyOfRange(0, encoded.size - 1)
        )
        assertArrayEquals(raw, decoded)
    }

    @Test
    fun csvRecordImporter_parsesMultipleRecordTypes() {
        val csv = """
            TIPO,valor1,valor2,valor3,valor4,valor5
            TEXT,"Olá, NFC Pulse!",pt
            URL,github.com/Leandromeda
            WIFI;Casa5G;MinhaSenha;WPA2
            ADDRESS,"Av. Paulista, 1578"
            DESTINATION,Aeroporto GRU,Waze
            FILAMENT_3D,Bambu Lab,#00D1B2,215,60,PLA
        """.trimIndent()
        val drafts = io.github.leandromeda.nfcpulse.data.nfc.CsvRecordImporter.parseCsv(csv)
        assertEquals(6, drafts.size)
        assertEquals(RecordKind.TEXT, drafts[0].kind)
        assertEquals("Olá, NFC Pulse!", drafts[0].primaryValue)
        assertEquals(RecordKind.URL, drafts[1].kind)
        assertEquals(RecordKind.WIFI, drafts[2].kind)
        assertEquals("Casa5G", drafts[2].primaryValue)
        assertEquals(RecordKind.ADDRESS, drafts[3].kind)
        assertEquals(RecordKind.DESTINATION, drafts[4].kind)
        assertEquals("Waze", drafts[4].extraFields["navApp"])
        assertEquals(RecordKind.FILAMENT_3D, drafts[5].kind)
        assertTrue(drafts[5].summary().contains("PLA"))
        assertTrue(drafts[5].summary().contains("Bambu Lab"))
    }

    @Test
    fun deviceLocationHelperFormatsCoordsAndAddressCleanly() {
        val helper = io.github.leandromeda.nfcpulse.data.location.DeviceLocationHelper
        assertEquals("-23.550520", helper.formatCoordinate(-23.55052))
        assertEquals("-46.633308", helper.formatCoordinate(-46.6333081))

        val full = helper.formatAddressParts(
            street = "Av. Paulista",
            number = "1578",
            neighborhood = "Bela Vista",
            city = "São Paulo",
            state = "SP",
            postalCode = "01310-200",
            country = "Brasil"
        )
        assertEquals("Av. Paulista, 1578, Bela Vista, São Paulo - SP, 01310-200, Brasil", full)

        val shortLabel = helper.formatShortPlaceLabel(
            featureName = "MASP",
            street = "Av. Paulista",
            number = "1578",
            neighborhood = "Bela Vista",
            city = "São Paulo"
        )
        assertEquals("Av. Paulista, 1578", shortLabel)

        val fallbackShort = helper.formatShortPlaceLabel(
            featureName = null,
            street = null,
            number = null,
            neighborhood = "Bela Vista",
            city = "São Paulo"
        )
        assertEquals("Bela Vista, São Paulo", fallbackShort)
    }

    @Test
    fun contactPickerHelperNormalizesPhoneNumbersForSmsAndWhatsApp() {
        val helper = io.github.leandromeda.nfcpulse.data.contacts.ContactPickerHelper
        assertEquals("+5511999998888", helper.normalizePhoneNumber("\u200E+55 (11) 99999-8888\u202C"))
        assertEquals("11999998888", helper.normalizePhoneNumber("(11) 99999-8888"))

        // WhatsApp digits-only with DDI
        assertEquals("5511999998888", helper.normalizePhoneNumber("+55 (11) 99999-8888", forWhatsApp = true))
        assertEquals("5511999998888", helper.normalizePhoneNumber("(11) 99999-8888", forWhatsApp = true))
        assertEquals("5511999998888", helper.normalizePhoneNumber("011 99999-8888", forWhatsApp = true))
        assertEquals("5511999998888", helper.normalizePhoneNumber("0055 11 99999-8888", forWhatsApp = true))
        // Brazilian DDD 55 (RS) must still get DDI 55 prepended
        assertEquals("5555999998888", helper.normalizePhoneNumber("(55) 99999-8888", forWhatsApp = true))
    }
}
