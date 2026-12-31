package com.sanjay.save365

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Parse only complete, authenticated, structurally valid savings backups. */
internal object BackupRecords {
    fun readBounded(input: InputStream): ByteArray {
        val out=ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        try {
            while(true) {
                val count=input.read(buffer)
                if(count < 0)break
                require(count > 0){"Backup stream made no progress"}
                require(count <= PortableBackup.MAX_BYTES - out.size()){"Backup too large"}
                out.write(buffer,0,count)
            }
            return out.toByteArray()
        } finally { buffer.fill(0) }
    }

    fun decode(bytes:ByteArray,password:CharArray):SavingsState {
        val clear=PortableBackup.decrypt(bytes,password)
        return try { StateJson.decode(String(clear,Charsets.UTF_8)) }
        finally { clear.fill(0) }
    }

    fun verify(bytes:ByteArray,password:CharArray) {
        // No data from a verification-only operation is returned or installed.
        decode(bytes,password)
    }
}
