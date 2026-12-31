package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.LocalDate

class BackupRecordsTest {
    private val password="backup verification password".toCharArray()
    private val date=LocalDate.of(2027,1,1)

    @Test fun validBackupContainsEverythingAndVerificationDoesNotReturnRecords() {
        val daily=Challenge(name="Daily",count=365).choose(2).strike(10L)
        val weekly=Challenge.weekly().choose(3).strike(20L).choose(5)
        val goal=Challenge.goal("Laptop",1000L,10,date).choose(9).strike(30L)
        val archive=daily.copy(id="old").close(40L,1L,"Closed")
        val saved=SavingsState().add(daily).add(weekly).add(goal).add(archive).select(weekly.id)
        val bytes=PortableBackup.encrypt(StateJson.encode(saved).toByteArray(),password)
        BackupRecords.verify(BackupRecords.readBounded(ByteArrayInputStream(bytes)),password)
        assertEquals(saved,BackupRecords.decode(bytes,password))
        assertEquals(weekly,BackupRecords.decode(bytes,password).active)
    }

    @Test fun rejectsWrongPasswordTruncatedAndAuthenticatedInvalidRecords() {
        val blob=PortableBackup.encrypt(StateJson.encode(SavingsState()).toByteArray(),password)
        assertTrue(runCatching{BackupRecords.verify(blob,"different password".toCharArray())}.isFailure)
        assertTrue(runCatching{BackupRecords.verify(blob.copyOf(blob.size-1),password)}.isFailure)
        val invalid=PortableBackup.encrypt("""{"challenges":[{"name":"invalid"}]}""".toByteArray(),password)
        assertTrue(runCatching{BackupRecords.verify(invalid,password)}.isFailure)
    }

    @Test fun readLimitRejectsOversizeStream() {
        val bytes=ByteArray(PortableBackup.MAX_BYTES+1)
        assertTrue(runCatching{BackupRecords.readBounded(ByteArrayInputStream(bytes))}.isFailure)
        assertArrayEquals(byteArrayOf(1,2,3),BackupRecords.readBounded(ByteArrayInputStream(byteArrayOf(1,2,3))))
    }

    @Test fun oldBackupStillRestores() {
        val raw="""{"selected":"old","challenges":[{"id":"old","name":"Original","count":365,"multiplier":1,"current":3,"rollDay":"","rerolls":0,"deposits":[{"number":2,"timestamp":100}]}]}"""
        val state=BackupRecords.decode(PortableBackup.encrypt(raw.toByteArray(),password),password)
        assertEquals(2L,state.active!!.saved)
        assertEquals(3,state.active!!.current)
        assertEquals(ChallengeMode.DAILY,state.active!!.mode)
    }
}
