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
            TEXT,"Olá, NFCitto!",pt
            URL,github.com/Leandromeda
            WIFI;Casa5G;MinhaSenha;WPA2
            ADDRESS,"Av. Paulista, 1578"
            DESTINATION,Aeroporto GRU,Waze
            FILAMENT_3D,Bambu Lab,#00D1B2,215,60,PLA
        """.trimIndent()
        val drafts = io.github.leandromeda.nfcpulse.data.nfc.CsvRecordImporter.parseCsv(csv)
        assertEquals(6, drafts.size)
        assertEquals(RecordKind.TEXT, drafts[0].kind)
        assertEquals("Olá, NFCitto!", drafts[0].primaryValue)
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

    @Test
    fun tagVaultCrypto_encryptsAndDecryptsAndRejectsWrongPassword() {
        val secret = "Chave de backup cofre residencial #2026"
        val encrypted = io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto.encrypt(secret, "SenhaForte!9")
        assertTrue(io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto.isEncryptedPayload(encrypted))
        assertTrue(!encrypted.contains(secret))

        val decrypted = io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto.decrypt(encrypted, "SenhaForte!9")
        assertTrue(decrypted.isSuccess)
        assertEquals(secret, decrypted.getOrNull())

        val wrong = io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto.decrypt(encrypted, "SenhaErrada")
        assertTrue(wrong.isFailure)
    }

    @Test
    fun automationConditions_evaluateTimeWeekdaysBatteryChargingAndWifi() {
        val engine = io.github.leandromeda.nfcpulse.data.nfc.AutomationEngine
        val nightWindow = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.TIME_WINDOW,
            value = "22:00-07:00"
        )
        assertTrue(engine.evaluateCondition(nightWindow, 23 * 60 + 30, java.util.Calendar.MONDAY, 80, false, null))
        assertTrue(engine.evaluateCondition(nightWindow, 6 * 60 + 15, java.util.Calendar.MONDAY, 80, false, null))
        assertTrue(!engine.evaluateCondition(nightWindow, 14 * 60, java.util.Calendar.MONDAY, 80, false, null))

        val dayWindow = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.TIME_WINDOW,
            value = "09:00-18:00"
        )
        assertTrue(engine.evaluateCondition(dayWindow, 12 * 60, java.util.Calendar.WEDNESDAY, 80, false, null))
        assertTrue(!engine.evaluateCondition(dayWindow, 20 * 60, java.util.Calendar.WEDNESDAY, 80, false, null))

        val weekdays = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.WEEKDAYS,
            value = "SEG,TER,QUA,QUI,SEX"
        )
        assertTrue(engine.evaluateCondition(weekdays, 600, java.util.Calendar.FRIDAY, 80, false, null))
        assertTrue(!engine.evaluateCondition(weekdays, 600, java.util.Calendar.SUNDAY, 80, false, null))

        val lowBat = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.BATTERY_BELOW,
            value = "30"
        )
        assertTrue(engine.evaluateCondition(lowBat, 600, java.util.Calendar.MONDAY, 25, false, null))
        assertTrue(!engine.evaluateCondition(lowBat, 600, java.util.Calendar.MONDAY, 55, false, null))

        val charging = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.CHARGING_ONLY
        )
        assertTrue(engine.evaluateCondition(charging, 600, java.util.Calendar.MONDAY, 50, true, null))
        assertTrue(!engine.evaluateCondition(charging, 600, java.util.Calendar.MONDAY, 50, false, null))

        val wifi = io.github.leandromeda.nfcpulse.domain.model.AutomationCondition(
            type = io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType.WIFI_SSID,
            value = "Casa5G"
        )
        assertTrue(engine.evaluateCondition(wifi, 600, java.util.Calendar.MONDAY, 50, false, "casa5g"))
        assertTrue(!engine.evaluateCondition(wifi, 600, java.util.Calendar.MONDAY, 50, false, "Trabalho"))
    }

    @Test
    fun qrCodeHelper_formatsStandardPayloadsFromDrafts() {
        val qr = io.github.leandromeda.nfcpulse.data.qr.QrCodeHelper
        val wifi = RecordDraft(kind = RecordKind.WIFI, primaryValue = "Casa;5G", secondaryValue = "1234", extraFields = mapOf("auth" to "WPA2"))
        assertEquals("WIFI:T:WPA;S:Casa\\;5G;P:1234;;", qr.buildPayloadFromDraft(wifi))

        val sms = RecordDraft(kind = RecordKind.SMS, primaryValue = "+5511999998888", secondaryValue = "Cheguei")
        assertEquals("SMSTO:+5511999998888:Cheguei", qr.buildPayloadFromDraft(sms))

        val url = RecordDraft(kind = RecordKind.URL, primaryValue = "github.com/Leandromeda")
        assertEquals("https://github.com/Leandromeda", qr.buildPayloadFromDraft(url))

        val dest = RecordDraft(kind = RecordKind.DESTINATION, primaryValue = "Av Paulista", extraFields = mapOf("navApp" to "Waze"))
        assertTrue(qr.buildPayloadFromDraft(dest).startsWith("https://waze.com/ul?q="))

        val vcard = RecordDraft(kind = RecordKind.CONTACT, primaryValue = "Leandro", secondaryValue = "+5511999998888", tertiaryValue = "a@b.com")
        val vcardPayload = qr.buildPayloadFromDraft(vcard)
        assertTrue(vcardPayload.contains("BEGIN:VCARD"))
        assertTrue(vcardPayload.contains("FN:Leandro"))
        assertTrue(vcardPayload.contains("TEL:+5511999998888"))
    }

    @Test
    fun tagDiffHelper_detectsIdenticalAndChangedTags() {
        val baseRec = io.github.leandromeda.nfcpulse.domain.model.ParsedNdefRecord(
            index = 0,
            kind = RecordKind.URL,
            title = "URL",
            content = "https://github.com/Leandromeda",
            tnfName = "Well-Known",
            typeString = "U",
            payloadSize = 30,
            payloadHex = "046769746875622E636F6D"
        )
        val memA = listOf(
            io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock("Page 04", 4, "01 02 03 04", "...."),
            io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock("Page 05", 5, "AA BB CC DD", "....")
        )
        val memB = listOf(
            io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock("Page 04", 4, "01 02 03 04", "...."),
            io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock("Page 05", 5, "FF EE DD CC", "....")
        )
        val tagA = io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo(
            uidHex = "04112233445566",
            uidColonHex = "04:11:22:33:44:55:66",
            uidDecimal = "1144201745",
            uidReversedHex = "66:55:44:33:22:11:04",
            manufacturer = "NXP Semiconductors",
            chipModel = "NTAG215",
            technologies = listOf("NfcA", "Ndef"),
            records = listOf(baseRec),
            rawMemory = memA
        )
        val tagB = tagA.copy(
            uidHex = "04998877665544",
            uidColonHex = "04:99:88:77:66:55:44",
            rawMemory = memB
        )
        val diff = io.github.leandromeda.nfcpulse.data.nfc.TagDiffHelper.computeDiff(tagA, tagB)
        assertTrue(diff.isNdefIdentical)
        assertEquals(1, diff.changedMemoryPages)
        assertEquals(2, diff.totalComparedMemoryPages)
        assertTrue(diff.metadataDiffs.first { it.label == "UID" }.isEqual.not())
        assertTrue(diff.metadataDiffs.first { it.label == "Modelo do Chip" }.isEqual)
    }

    @Test
    fun nxpOriginalityParser_verifiesAuthenticNtag215AndFlagsClone() {
        val engine = io.github.leandromeda.nfcpulse.data.nfc.NfcRawMemoryEngine
        val nxpUid = HexUtils.hexToBytes("04A1B2C3D4E5F6")
        val versionNtag215 = byteArrayOf(0x00, 0x04, 0x04, 0x02, 0x01, 0x00, 0x11, 0x03)
        val eccSig = ByteArray(32) { (it + 1).toByte() }
        val counter = byteArrayOf(0x2A, 0x01, 0x00) // 0x00012A = 298

        val authentic = engine.parseNxpOriginalityReport(
            uidBytes = nxpUid,
            uidColonHex = "04:A1:B2:C3:D4:E5:F6",
            versionBytes = versionNtag215,
            signatureBytes = eccSig,
            counterBytes = counter
        )
        assertTrue(authentic.isLikelyOriginalNxp)
        assertTrue(authentic.hasValidEccSignature)
        assertEquals("NTAG215 (504 B)", authentic.detectedModel)
        assertEquals(298, authentic.scanCounter)

        val clone = engine.parseNxpOriginalityReport(
            uidBytes = nxpUid,
            uidColonHex = "04:A1:B2:C3:D4:E5:F6",
            versionBytes = versionNtag215,
            signatureBytes = ByteArray(32), // all zeros = no ECC signature
            counterBytes = null
        )
        assertTrue(!clone.isLikelyOriginalNxp)
        assertTrue(!clone.hasValidEccSignature)
        assertEquals(null, clone.scanCounter)
    }

    @Test
    fun devicePickersHelper_cleansWifiSsidSafely() {
        val helper = io.github.leandromeda.nfcpulse.data.pickers.DevicePickersHelper
        assertEquals("MinhaRede5G", helper.cleanWifiSsid("\"MinhaRede5G\""))
        assertEquals("LabNFC", helper.cleanWifiSsid("  LabNFC  "))
        assertEquals(null, helper.cleanWifiSsid("\"<unknown ssid>\""))
        assertEquals(null, helper.cleanWifiSsid("   "))
    }

    @Test
    fun shortcutHelper_sanitizesAndTruncatesCustomLabels() {
        val helper = io.github.leandromeda.nfcpulse.data.nfc.AutomationShortcutHelper
        assertEquals("Meu Crachá", helper.sanitizeShortcutLabel("  Meu Crachá  ", "Fallback"))
        assertEquals("Fallback", helper.sanitizeShortcutLabel("   ", "Fallback"))
        assertEquals(28, helper.sanitizeShortcutLabel("Nome muito longo para atalho de tela inicial Android", "F").length)
    }

    @Test
    fun chameleonToolsHelper_encodesDecodesMifareValueBlocksAndGuardsTrailers() {
        val helper = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper
        val encoded = helper.encodeMifareValueBlock(value = 2500, backupAddress = 5)
        assertEquals(16, encoded.size)
        val decoded = helper.decodeMifareValueBlock(blockNumber = 5, block16 = encoded)
        assertTrue(decoded.isValidValueBlock)
        assertEquals(2500, decoded.value)
        assertEquals(5, decoded.backupAddress)

        // Corrupted byte invalidates value block
        val corrupted = encoded.copyOf()
        corrupted[0] = (corrupted[0].toInt() xor 0xFF).toByte()
        assertTrue(!helper.decodeMifareValueBlock(5, corrupted).isValidValueBlock)

        // Safety checks for sector trailers & block 0
        assertTrue(!helper.isSafeDataBlock(0))
        assertTrue(helper.isSafeDataBlock(1))
        assertTrue(!helper.isSafeDataBlock(3))
        assertTrue(helper.isSafeDataBlock(4))
        assertTrue(!helper.isSafeDataBlock(7))
    }

    @Test
    fun chameleonToolsHelper_parsesDictionariesAnalyzesLfAndBuildsGen4Commands() {
        val helper = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper
        val dicText = """
            # Proxmark3 sample
            FFFFFFFFFFFF
            a0:a1:a2:a3:a4:a5
            FFFFFFFFFFFF
            INVALIDKEY
            d3 f7 d3 f7 d3 f7 # comment
        """.trimIndent()
        val parsed = helper.parseKeyDictionaryText(dicText)
        assertEquals(listOf("FFFFFFFFFFFF", "A0A1A2A3A4A5", "D3F7D3F7D3F7"), parsed)

        // LF Signal Analysis on alternating square wave
        val wave = ByteArray(64) { i -> if ((i / 4) % 2 == 0) 210.toByte() else 40.toByte() }
        val lf = helper.analyzeLfSignal(wave)
        assertEquals(64, lf.samples.size)
        assertEquals(170, lf.peakToPeak)
        assertTrue(lf.transitions > 8)

        // Gen4 commands & parser
        val getCmd = helper.buildGen4GetConfigCommand("00000000")
        assertEquals("CF00000000C6", getCmd.toHex())
        val setCmd = helper.buildGen4SetConfigCommand(
            "00000000",
            io.github.leandromeda.nfcpulse.data.chameleon.Gen4CardProfile.MF1_1K_7B,
            io.github.leandromeda.nfcpulse.data.chameleon.Gen4ShadowMode.SHADOW
        )
        assertTrue(setCmd.toHex().startsWith("CF00000000F0"))
        val summary = helper.parseGen4ConfigResponse(setCmd.copyOfRange(6, setCmd.size))
        assertEquals("MIFARE 1K (7B)", summary.profileLabel)
        assertEquals("Shadow", summary.shadowModeLabel)
        assertEquals(7, summary.uidLengthBytes)
    }

    @Test
    fun shortcutHelper_skipsIntroSplashForNfcAndShortcutsOnly() {
        val helper = io.github.leandromeda.nfcpulse.data.nfc.AutomationShortcutHelper

        // All NFC discovery actions must skip splash
        assertTrue(helper.shouldSkipIntroSplash("android.nfc.action.NDEF_DISCOVERED"))
        assertTrue(helper.shouldSkipIntroSplash("android.nfc.action.TECH_DISCOVERED"))
        assertTrue(helper.shouldSkipIntroSplash("android.nfc.action.TAG_DISCOVERED"))

        // Pinned home-screen shortcuts & USB attach must skip splash
        assertTrue(helper.shouldSkipIntroSplash(helper.ACTION_RUN_AUTOMATION))
        assertTrue(helper.shouldSkipIntroSplash(helper.ACTION_EMULATE_HCE))
        assertTrue(helper.shouldSkipIntroSplash("android.hardware.usb.action.USB_DEVICE_ATTACHED"))

        // Extra-based fallback also skips splash
        assertTrue(helper.shouldSkipIntroSplash(null, hasNfcTagExtra = true))
        assertTrue(helper.shouldSkipIntroSplash(null, hasShortcutExtra = true))

        // Normal launcher start keeps splash screen
        assertTrue(!helper.shouldSkipIntroSplash("android.intent.action.MAIN"))
        assertTrue(!helper.shouldSkipIntroSplash(null))
    }

    @Test
    fun rawMemoryEngine_resolvesSafeUserMemoryBoundsForNtagAndUltralight() {
        val engine = io.github.leandromeda.nfcpulse.data.nfc.NfcRawMemoryEngine

        // NTAG213 (0x0F -> pages 4..39), NTAG215 (0x11 -> 4..129), NTAG216 (0x13 -> 4..225)
        assertEquals(39 to "NTAG213", engine.resolveUltralightUserMemoryRange(byteArrayOf(0x00, 0x04, 0x04, 0x02, 0x01, 0x00, 0x0F, 0x03), 1))
        assertEquals(129 to "NTAG215", engine.resolveUltralightUserMemoryRange(byteArrayOf(0x00, 0x04, 0x04, 0x02, 0x01, 0x00, 0x11, 0x03), 1))
        assertEquals(225 to "NTAG216", engine.resolveUltralightUserMemoryRange(byteArrayOf(0x00, 0x04, 0x04, 0x02, 0x01, 0x00, 0x13, 0x03), 1))

        // Ultralight EV1 MF0UL11 (48B -> 4..15) and MF0UL21 (128B -> 4..35)
        assertEquals(15 to "Ultralight EV1 (48B)", engine.resolveUltralightUserMemoryRange(byteArrayOf(0x00, 0x04, 0x03, 0x01, 0x01, 0x00, 0x0B, 0x03), 1))
        assertEquals(35 to "Ultralight EV1 (128B)", engine.resolveUltralightUserMemoryRange(byteArrayOf(0x00, 0x04, 0x03, 0x01, 0x01, 0x00, 0x0E, 0x03), 1))

        // Fallback without GET_VERSION: TYPE_ULTRALIGHT=1 -> 15, TYPE_ULTRALIGHT_C=2 -> 39
        assertEquals(15 to "MIFARE Ultralight", engine.resolveUltralightUserMemoryRange(null, 1))
        assertEquals(39 to "Ultralight C", engine.resolveUltralightUserMemoryRange(null, 2))
    }

    @Test
    fun ndefCodec_classifiesUniversalGoogleMapsAndLegacyGeoUris() {
        val codec = io.github.leandromeda.nfcpulse.data.nfc.NdefCodec

        // New Universal Google Maps App Links
        assertEquals(RecordKind.ADDRESS, codec.classifyUriRecord("https://www.google.com/maps/search/?api=1&query=R.%20Para%C3%ADso%20100").first)
        assertEquals(RecordKind.LOCATION, codec.classifyUriRecord("https://www.google.com/maps/search/?api=1&query=-23.55052,-46.63331").first)
        assertEquals(RecordKind.DESTINATION, codec.classifyUriRecord("https://www.google.com/maps/dir/?api=1&destination=Av.%20Paulista").first)
        assertEquals(RecordKind.CUSTOM_LOCATION, codec.classifyUriRecord("https://www.google.com/maps/@?api=1&map_action=map&center=-23.55,-46.63&zoom=17").first)
        assertEquals(RecordKind.STREET_VIEW, codec.classifyUriRecord("https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=-23.55,-46.63").first)

        // Legacy geo: and google.navigation: tags remain supported
        assertEquals(RecordKind.ADDRESS, codec.classifyUriRecord("geo:0,0?q=R.%20Para%C3%ADso").first)
        assertEquals(RecordKind.DESTINATION, codec.classifyUriRecord("google.navigation:q=R.%20Para%C3%ADso").first)
        assertEquals(RecordKind.LOCATION, codec.classifyUriRecord("geo:-23.55,-46.63").first)
    }

    @Test
    fun mifareFullDump_reconstructsTrailersAndRoundTripsNfcBlocks() {
        val helper = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper
        val bridge = io.github.leandromeda.nfcpulse.data.cardputer.CardPuterAdvBridge

        // Sector geometry (Mini, 1K, 4K upper 16-block sectors)
        assertEquals(5, helper.sectorCountFor(io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType.MIFARE_MINI))
        assertEquals(16, helper.sectorCountFor(io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType.MIFARE_1K))
        assertEquals(40, helper.sectorCountFor(io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType.MIFARE_4K))
        assertEquals(0..3, helper.sectorBlockRange(0))
        assertEquals(60..63, helper.sectorBlockRange(15))
        assertEquals(128..143, helper.sectorBlockRange(32))
        assertEquals(240..255, helper.sectorBlockRange(39))

        // Trailer reconstruction restores Key A + Key B while preserving real access bits (FF 07 80 69)
        val rawTrailer = byteArrayOf(
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xFF.toByte(), 0x07, 0x80.toByte(), 0x69,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        )
        val rebuilt = helper.reconstructTrailerBlock(rawTrailer, "A0A1A2A3A4A5", "B0B1B2B3B4B5")
        assertEquals("A0A1A2A3A4A5FF078069B0B1B2B3B4B5", rebuilt.toHex())

        // Gen4 block write framing: CF <4B_PWD> CD <block> <16B_DATA>
        val gen4Cmd = helper.buildGen4WriteBlockCommand("00000000", 3, rebuilt)
        assertEquals(23, gen4Cmd.size)
        assertTrue(gen4Cmd.toHex().startsWith("CF00000000CD03A0A1A2A3A4A5"))

        // .nfc export -> import round-trip preserves full block dump
        val card = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard(
            name = "Portaria 1K",
            tagType = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType.MIFARE_1K,
            uidHex = "DE:AD:BE:EF",
            atqaHex = "0004",
            sakHex = "08",
            mf1BlocksHex = mapOf(
                0 to "DEADBEEF220804006263646566676869",
                3 to "A0A1A2A3A4A5FF078069B0B1B2B3B4B5"
            )
        )
        val nfcText = bridge.exportToBruceFlipperNfc(card)
        assertTrue(nfcText.contains("Block 0: DE AD BE EF 22 08 04 00 62 63 64 65 66 67 68 69"))
        assertTrue(nfcText.contains("Block 3: A0 A1 A2 A3 A4 A5 FF 07 80 69 B0 B1 B2 B3 B4 B5"))
        val parsed = bridge.parseBruceFlipperNfcFile(nfcText, "Portaria 1K").getOrThrow()
        assertEquals("DEADBEEF220804006263646566676869", parsed.mf1BlocksHex[0])
        assertEquals("A0A1A2A3A4A5FF078069B0B1B2B3B4B5", parsed.mf1BlocksHex[3])
        assertEquals(2, parsed.mf1BlocksHex.size)
    }
}
