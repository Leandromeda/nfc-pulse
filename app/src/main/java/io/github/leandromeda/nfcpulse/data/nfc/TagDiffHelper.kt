package io.github.leandromeda.nfcpulse.data.nfc

import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo

data class TagFieldDiff(
    val label: String,
    val valueA: String,
    val valueB: String,
    val isEqual: Boolean
)

data class TagDiffReport(
    val tagA: ScannedTagInfo,
    val tagB: ScannedTagInfo,
    val metadataDiffs: List<TagFieldDiff>,
    val recordDiffs: List<TagFieldDiff>,
    val changedMemoryPages: Int,
    val totalComparedMemoryPages: Int,
    val isNdefIdentical: Boolean
) {
    val differenceCount: Int
        get() = metadataDiffs.count { !it.isEqual } +
            recordDiffs.count { !it.isEqual } +
            changedMemoryPages
}

object TagDiffHelper {

    fun computeDiff(tagA: ScannedTagInfo, tagB: ScannedTagInfo): TagDiffReport {
        val meta = listOf(
            diffRow("UID", tagA.uidColonHex, tagB.uidColonHex),
            diffRow("Modelo do Chip", tagA.chipModel, tagB.chipModel),
            diffRow("Fabricante", tagA.manufacturer, tagB.manufacturer),
            diffRow("Capacidade NDEF", "${tagA.usedNdefSizeBytes}/${tagA.maxNdefSizeBytes} B", "${tagB.usedNdefSizeBytes}/${tagB.maxNdefSizeBytes} B"),
            diffRow("Gravável", if (tagA.isWritable) "Sim" else "Não", if (tagB.isWritable) "Sim" else "Não"),
            diffRow("ATQA / SAK", "${tagA.atqa.ifBlank { "—" }} / ${tagA.sak.ifBlank { "—" }}", "${tagB.atqa.ifBlank { "—" }} / ${tagB.sak.ifBlank { "—" }}")
        )

        val maxRecs = maxOf(tagA.records.size, tagB.records.size)
        val recDiffs = (0 until maxRecs).map { idx ->
            val rA = tagA.records.getOrNull(idx)
            val rB = tagB.records.getOrNull(idx)
            val strA = rA?.let { "${it.kind.titlePt}: ${it.content}" } ?: "(ausente)"
            val strB = rB?.let { "${it.kind.titlePt}: ${it.content}" } ?: "(ausente)"
            diffRow("Registro #${idx + 1}", strA, strB)
        }

        val memMapA = tagA.rawMemory.associateBy { it.address }
        val memMapB = tagB.rawMemory.associateBy { it.address }
        val allPages = (memMapA.keys + memMapB.keys).sorted()
        val changedPages = allPages.count { addr ->
            memMapA[addr]?.hexData != memMapB[addr]?.hexData
        }

        val ndefEqual = if (!tagA.rawNdefBase64.isNullOrBlank() || !tagB.rawNdefBase64.isNullOrBlank()) {
            tagA.rawNdefBase64 == tagB.rawNdefBase64
        } else {
            recDiffs.all { it.isEqual }
        }

        return TagDiffReport(
            tagA = tagA,
            tagB = tagB,
            metadataDiffs = meta,
            recordDiffs = recDiffs,
            changedMemoryPages = changedPages,
            totalComparedMemoryPages = allPages.size,
            isNdefIdentical = ndefEqual
        )
    }

    private fun diffRow(label: String, a: String, b: String): TagFieldDiff =
        TagFieldDiff(label = label, valueA = a, valueB = b, isEqual = a == b)
}
