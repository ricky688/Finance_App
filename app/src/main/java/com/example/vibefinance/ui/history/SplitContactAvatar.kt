package com.example.vibefinance.ui.history

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Curated Google / Samsung Contacts-inspired preset icons (null = vibrant initial monogram). */
internal val AA_PRESET_AVATAR_ICONS: List<String?> = listOf(
    null, "😊", "😎", "🐱", "🐶", "🦊", "🐻", "🐼", "🐰",
    "🦁", "🐸", "🐙", "☕", "🍜", "🎮", "🎵", "🌟"
)

/** Curated Google / Samsung Contacts-inspired vibrant avatar palette. */
internal val AA_AVATAR_PALETTE_LIGHT: List<Color> = listOf(
    Color(0xFF1A73E8), // Google Blue
    Color(0xFF0F9D58), // Emerald
    Color(0xFF9334E6), // Grape
    Color(0xFFE37400), // Warm Amber
    Color(0xFFD93025), // Coral Red
    Color(0xFF00897B), // Teal
    Color(0xFFE91E63), // Rose Pink
    Color(0xFF5C6BC0), // Indigo
)

internal val AA_AVATAR_PALETTE_DARK: List<Color> = listOf(
    Color(0xFF8AB4F8),
    Color(0xFF81C995),
    Color(0xFFC58AF9),
    Color(0xFFFDD663),
    Color(0xFFF28B82),
    Color(0xFF80CBC4),
    Color(0xFFF48FB1),
    Color(0xFF9FA8DA),
)

internal fun hasReadContactsPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

internal fun resolveParticipantColor(
    participant: SplitParticipant,
    fallbackColor: Color,
    isDark: Boolean
): Color {
    val palette = if (isDark) AA_AVATAR_PALETTE_DARK else AA_AVATAR_PALETTE_LIGHT
    val explicit = participant.colorIndex?.takeIf { it in palette.indices }
    if (explicit != null) return palette[explicit]
    return fallbackColor
}

internal fun defaultColorIndexFor(seed: String): Int =
    (seed.hashCode() and Int.MAX_VALUE) % AA_AVATAR_PALETTE_LIGHT.size

internal fun saveAvatarBytes(context: Context, stableId: String, rawPhotoBytes: ByteArray): String? = runCatching {
    val dir = File(context.filesDir, "split_contacts").apply { if (!exists()) mkdirs() }
    val filePrefix = "avatar_${stableId.hashCode()}"
    val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.png")

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawPhotoBytes, 0, rawPhotoBytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 512) {
        sampleSize *= 2
    }
    val bmp = BitmapFactory.decodeByteArray(rawPhotoBytes, 0, rawPhotoBytes.size, BitmapFactory.Options().apply {
        inSampleSize = sampleSize
    }) ?: return@runCatching null

    // Replace stale avatar files so contact photo updates reflect immediately
    dir.listFiles()?.filter { it.name.startsWith(filePrefix) }?.forEach { it.delete() }
    FileOutputStream(outFile).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    bmp.recycle()
    outFile.absolutePath.takeIf { outFile.exists() && outFile.length() > 0L }
}.getOrNull()

internal suspend fun saveCustomAvatarFromUri(context: Context, imageUri: Uri, stableId: String): String? =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bytes = runCatching {
            resolver.openAssetFileDescriptor(imageUri, "r")?.use { afd ->
                afd.createInputStream().use { it.readBytes() }
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: runCatching { resolver.openInputStream(imageUri)?.use { it.readBytes() } }
                .getOrNull()?.takeIf { it.isNotEmpty() }
            ?: return@withContext null
        saveAvatarBytes(context, stableId, bytes)
    }

/**
 * Resolves display name and high-fidelity contact photo/illustration matching Google Contacts &
 * Samsung One UI Contacts. Queries the picker-granted [contactUri] first, uses AssetFileDescriptor
 * to avoid One UI stream SecurityExceptions, and falls back to Photo BLOB & Data table when
 * READ_CONTACTS is granted.
 */
internal suspend fun resolvePickedContact(context: Context, contactUri: Uri): SplitParticipant? =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val hasPerm = hasReadContactsPermission(context)

        var contactId: String? = null
        var displayName: String? = null
        var photoUriStr: String? = null
        var thumbnailUriStr: String? = null

        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI
        )

        fun readFromUri(target: Uri) {
            runCatching {
                resolver.query(target, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        fun optStr(col: String): String? {
                            val idx = cursor.getColumnIndex(col)
                            return if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                        }
                        if (contactId == null) contactId = optStr(ContactsContract.Contacts._ID)
                        if (displayName == null) {
                            displayName = optStr(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                                ?: optStr(ContactsContract.Contacts.DISPLAY_NAME)
                        }
                        if (photoUriStr == null) photoUriStr = optStr(ContactsContract.Contacts.PHOTO_URI)
                        if (thumbnailUriStr == null) thumbnailUriStr = optStr(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
                    }
                }
            }
        }

        // Always read the granted picker URI first so temporary URI permissions apply.
        readFromUri(contactUri)
        val canonicalUri = runCatching {
            ContactsContract.Contacts.lookupContact(resolver, contactUri) ?: contactUri
        }.getOrDefault(contactUri)
        if (canonicalUri != contactUri && (displayName == null || photoUriStr == null || contactId == null)) {
            readFromUri(canonicalUri)
        }

        val safeName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
        val stableId = "contact:${contactId ?: safeName}"

        fun readUriBytes(uri: Uri): ByteArray? {
            val fromAfd = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.createInputStream().use { it.readBytes() }
                }
            }.getOrNull()?.takeIf { it.isNotEmpty() }
            if (fromAfd != null) return fromAfd
            return runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }
                .getOrNull()?.takeIf { it.isNotEmpty() }
        }

        fun readPhotoBlob(targetContactUri: Uri): ByteArray? = runCatching {
            val photoDirUri = Uri.withAppendedPath(targetContactUri, ContactsContract.Contacts.Photo.CONTENT_DIRECTORY)
            resolver.query(photoDirUri, arrayOf(ContactsContract.Contacts.Photo.PHOTO), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getBlob(0)?.takeIf { it.isNotEmpty() } else null
            }
        }.getOrNull()

        fun readDataTablePhotoBlob(id: String): ByteArray? {
            if (!hasPerm) return null
            return runCatching {
                resolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Photo.PHOTO),
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(id, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE),
                    null
                )?.use { c ->
                    if (c.moveToFirst()) c.getBlob(0)?.takeIf { it.isNotEmpty() } else null
                }
            }.getOrNull()
        }

        val rawPhotoBytes: ByteArray? = sequenceOf(
            { readUriBytes(Uri.withAppendedPath(contactUri, ContactsContract.Contacts.Photo.DISPLAY_PHOTO)) },
            { photoUriStr?.let { readUriBytes(Uri.parse(it)) } },
            {
                runCatching {
                    ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri, true)
                        ?.use { it.readBytes() }
                }.getOrNull()
            },
            {
                if (canonicalUri != contactUri) {
                    runCatching {
                        ContactsContract.Contacts.openContactPhotoInputStream(resolver, canonicalUri, true)
                            ?.use { it.readBytes() }
                    }.getOrNull()
                } else null
            },
            { thumbnailUriStr?.let { readUriBytes(Uri.parse(it)) } },
            { readPhotoBlob(contactUri) },
            { if (canonicalUri != contactUri) readPhotoBlob(canonicalUri) else null },
            { contactId?.let { readDataTablePhotoBlob(it) } },
            {
                runCatching {
                    ContactsContract.Contacts.openContactPhotoInputStream(resolver, contactUri, false)
                        ?.use { it.readBytes() }
                }.getOrNull()
            }
        ).mapNotNull { it()?.takeIf(ByteArray::isNotEmpty) }.firstOrNull()

        val savedPhotoPath = rawPhotoBytes?.let { saveAvatarBytes(context, stableId, it) }

        SplitParticipant(
            id = stableId,
            name = safeName,
            photoPath = savedPhotoPath,
            isSelf = false,
            colorIndex = defaultColorIndexFor(stableId)
        )
    }
