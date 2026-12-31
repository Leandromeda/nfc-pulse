package io.github.leandromeda.nfcpulse.data.contacts

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class PickedContactInfo(
    val displayName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val organization: String = ""
)

object ContactPickerHelper {

    fun hasReadContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * System phone picker — grants temporary read access only to the chosen row,
     * so it works on Android 8–15 without requiring READ_CONTACTS permission.
     */
    fun buildPhonePickIntent(): Intent =
        Intent(Intent.ACTION_PICK).apply {
            type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
        }

    /**
     * System email picker — works without requiring READ_CONTACTS permission.
     */
    fun buildEmailPickIntent(): Intent =
        Intent(Intent.ACTION_PICK).apply {
            type = ContactsContract.CommonDataKinds.Email.CONTENT_TYPE
        }

    /**
     * Full contact picker — used with READ_CONTACTS to import Name, Phone, Email, and Company for vCard.
     */
    fun buildFullContactPickIntent(): Intent =
        Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)

    fun readPhoneFromPickerUri(context: Context, uri: Uri): PickedContactInfo? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val normIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val rawNum = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                val normNum = if (normIdx >= 0) cursor.getString(normIdx).orEmpty().trim() else ""
                val chosen = normNum.ifBlank { rawNum }
                if (chosen.isBlank() && name.isBlank()) null
                else PickedContactInfo(displayName = name, phoneNumber = chosen)
            }
        }.getOrNull()
    }

    fun readEmailFromPickerUri(context: Context, uri: Uri): PickedContactInfo? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME)
                val emailIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val email = if (emailIdx >= 0) cursor.getString(emailIdx).orEmpty().trim() else ""
                if (email.isBlank() && name.isBlank()) null
                else PickedContactInfo(displayName = name, email = email)
            }
        }.getOrNull()
    }

    fun readFullContactFromUri(context: Context, contactUri: Uri): PickedContactInfo? {
        val cr = context.contentResolver
        return runCatching {
            var contactId = ""
            var displayName = ""
            cr.query(
                contactUri,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idIdx = c.getColumnIndex(ContactsContract.Contacts._ID)
                    val nameIdx = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    if (idIdx >= 0) contactId = c.getString(idIdx).orEmpty()
                    if (nameIdx >= 0) displayName = c.getString(nameIdx).orEmpty().trim()
                }
            }
            if (contactId.isBlank()) return null

            var phone = ""
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val normIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                    val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val norm = if (normIdx >= 0) c.getString(normIdx).orEmpty().trim() else ""
                    val raw = if (numIdx >= 0) c.getString(numIdx).orEmpty().trim() else ""
                    phone = norm.ifBlank { raw }
                }
            }

            var email = ""
            cr.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                    if (idx >= 0) email = c.getString(idx).orEmpty().trim()
                }
            }

            var organization = ""
            cr.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Organization.COMPANY,
                    ContactsContract.CommonDataKinds.Organization.TITLE
                ),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(contactId, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val compIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Organization.COMPANY)
                    val titleIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Organization.TITLE)
                    val company = if (compIdx >= 0) c.getString(compIdx).orEmpty().trim() else ""
                    val title = if (titleIdx >= 0) c.getString(titleIdx).orEmpty().trim() else ""
                    organization = listOf(company, title).filter { it.isNotBlank() }.joinToString(" • ")
                }
            }

            PickedContactInfo(
                displayName = displayName,
                phoneNumber = phone,
                email = email,
                organization = organization
            )
        }.getOrNull()
    }

    /**
     * Cleans phone numbers picked from Contacts (removing spaces, dashes, parentheses, and
     * Unicode directional marks). For WhatsApp (`wa.me/`), returns digits-only with country code.
     */
    fun normalizePhoneNumber(
        raw: String,
        forWhatsApp: Boolean = false,
        defaultCountryCode: String = "55"
    ): String {
        val visibleChars = raw.filter { it.isDigit() || it == '+' }
        val hasLeadingPlus = visibleChars.startsWith("+")
        val digitsOnly = visibleChars.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""

        if (!forWhatsApp) {
            return if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
        }

        // WhatsApp wa.me requires digits only (no '+' and no international '00' prefix)
        var cleaned = if (!hasLeadingPlus && digitsOnly.startsWith("00")) {
            digitsOnly.removePrefix("00")
        } else {
            digitsOnly
        }

        // Strip domestic trunk prefix '0' (e.g. 011999998888 -> 11999998888)
        if (!hasLeadingPlus && cleaned.startsWith("0") && cleaned.length in 11..12) {
            cleaned = cleaned.removePrefix("0")
        }

        // Prepend default DDI (Brazil 55) for local 10 or 11-digit numbers (including DDD 55)
        if (!hasLeadingPlus && cleaned.length in 10..11) {
            cleaned = "$defaultCountryCode$cleaned"
        }

        return cleaned
    }
}
