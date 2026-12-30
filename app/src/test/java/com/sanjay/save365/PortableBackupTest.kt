package com.sanjay.save365
import org.junit.Assert.*
import org.junit.Test

class PortableBackupTest {
    @Test fun encryptedRoundTripAndRandomization() {
        val data="""{"challenges":[],"selected":null}""".toByteArray()
        val pass="correct horse battery staple".toCharArray()
        val a=PortableBackup.encrypt(data,pass)
        val b=PortableBackup.encrypt(data,pass)
        assertFalse(a.contentEquals(b))
        assertArrayEquals(data,PortableBackup.decrypt(a,pass))
        assertFalse(String(a,Charsets.UTF_8).contains("challenges"))
    }
    @Test fun wrongPasswordAndTamperingRejected() {
        val data="private savings".toByteArray()
        val pass="backup password one".toCharArray()
        val blob=PortableBackup.encrypt(data,pass)
        assertTrue(runCatching { PortableBackup.decrypt(blob,"another password".toCharArray()) }.isFailure)
        blob[blob.lastIndex]=(blob.last().toInt() xor 1).toByte()
        assertTrue(runCatching{PortableBackup.decrypt(blob,pass)}.isFailure)
    }
    @Test fun rejectsBadHeaderOrWeakPassword() {
        assertTrue(runCatching{PortableBackup.encrypt(byteArrayOf(1),"tiny".toCharArray())}.isFailure)
        assertTrue(runCatching{PortableBackup.decrypt(ByteArray(60),"long enough".toCharArray())}.isFailure)
    }
}
