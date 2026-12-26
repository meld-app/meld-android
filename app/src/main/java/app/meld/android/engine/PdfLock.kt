package app.meld.android.engine

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import java.util.UUID

/** Encrypts [file] in place with AES-256. Deletes it on failure so no unlocked copy is left. */
fun lockPdf(file: File, password: String) {
    val locked = File(file.parentFile, "${file.name}.locked")
    var success = false
    try {
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { document ->
            val policy = StandardProtectionPolicy(UUID.randomUUID().toString(), password, AccessPermission())
            policy.encryptionKeyLength = 256
            document.protect(policy)
            document.save(locked)
        }
        check(locked.renameTo(file)) { "Could not save the locked PDF" }
        success = true
    } finally {
        if (!success) {
            locked.delete()
            file.delete()
        }
    }
}
