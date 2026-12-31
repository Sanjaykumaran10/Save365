package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class BackupCompatibilityFixtureTest {
    // Fixed synthetic S365BK01 fixture produced independently using PBKDF2-HMAC-SHA256
    // (310,000 iterations) and AES-256-GCM. The fixed salt/nonce are for testing ONLY.
    private val fixture = Base64.getDecoder().decode("UzM2NUJLMDEAAQIDBAUGBwgJCgsMDQ4PEBESExQVFhcYGRobib7XXVByf5EHVXHfVkAedhR+nINdWaDSzj2hXdzPzMfZJERGUzaUA63xDJ+hM4f6znglFeOz29gn300apAEyPoOC+khRW30kHZ4/7isTiUePbXazdeN3E5k+GaUT+CXO37NK21AeOo4gi5Z6LCkS/EFhEa47N/yoIWeqUHpWbovjmcyHoV4wYmzl34r7mkdmvH1FF76b7xEidjXvwq0Il5nbcCgx+o3jwzzRHNsGrr0yyk5iJPLUZoV6Ev8Npdb8zrcotvV5bTm5l0FM4WOWQkamxbbItZISEcKGPkFseTtAFv0+4ocnznqbQhHULacKJh56yChMHbd7Bk9sZBX7BQuCN0UjHpyKyozWuavJ85suqrx0JgTqXwx/wG/oDvIfJnKuh2Hudo+ImbkpPZIv6IDP26nByqgdkpIhwx0Z3FkczFpvVriuG22W7e11wP9BdmA3mZ/ymcUVro6FzM+RT38WSfgn3lJRS1GfEpeSn+0PXewxYj0aFUYjK5z4fbtspKD1RrzW4z9Eny/eTakyz32e++uS8ACOTokZkVGEJNIsyM510qoC5QVXr4d1NvwnTP7hP5fxJfe2ZSYxhGRf8LsVvX5jKaHFLMUb0+uLbzOzcLL9qdaojLLyO+nIStevLStVrHHS0qzX8PwHQRIa/u2n06Vn4+QzyNUaHF+RfnpADRHLWHOY59fsLeQR1QzyHYYsSAOI7dzFG6pA3qpoSwaaTC70/ph0a67UaneSeRO1OoGBp+zeRbFWEx/bEGUVHCXGGEAl47h2GyiR+b0uGAO8zZSRbZeSCx0tmP5ut+MnWCeSNlG40IlambTgob51GyCAD8Jl4+oYdAeY97KfwmpCseDyTiRNzKrTKvyddbUd+vtg5NX7hCBKAzMx1wiAUsr+DOyZikKOklr3/YRJ48Wy2fF+zpvGUKNyb+SLnO/Iyb5sOWe9eQvw6vxhLr2Z1H4eMFvSFk1VVgZUSTQjnzVLEPNRvwRRYa7XvzzRSoE83DWf4uHpqGktcwwYR4ADhrR+dEpR8dcnC10bWPksJ+L/dXwDHBB26nQyf8kq0g+nbao1IUB/vz/SOC9dTG2h9EO/EKrEsRvYVGY+5qRm5NeLTdcuBHV11Pfi7MvVj2P2kb7uHplxLABou6KGe1jRUeQHzC4LpXS5qqQKtnsdNpe5FzxmoCSuxi/WCMVNFRmNLCMc2Ozh0gbU2vyA3ieQyyhLPOsssodIAA==")
    private val password = "fixture-only-passphrase".toCharArray()

    @Test fun independentlyEncryptedFixtureRestoresAllChallengeKinds() {
        BackupRecords.verify(fixture,password)
        val restored=BackupRecords.decode(fixture,password)
        assertEquals(4,restored.challenges.size)
        assertEquals("daily",restored.selected)
        assertEquals("weekly",restored.weeklySelected)
        assertEquals(ChallengeMode.WEEKLY,restored.mode)
        assertEquals(42L,restored.activeIn(ChallengeMode.DAILY)!!.saved)
        assertEquals(17,restored.activeIn(ChallengeMode.DAILY)!!.current)
        assertEquals(70L,restored.active!!.saved)
        assertEquals(4,restored.active!!.current)
        val goal=restored.challenges.first{it.id=="goal"}
        assertEquals(1000L,goal.target)
        assertEquals(105L,goal.saved)
        assertEquals(java.time.LocalDate.of(2027,1,10),goal.goalDeadline)
        val archived=restored.challenges.first{it.id=="archive"}
        assertTrue(archived.isClosed)
        assertEquals(30L,archived.withdrawnAtClose)
        assertEquals(70L,archived.retainedAtClose)
    }
    @Test fun authenticatedFixtureRejectsCorruptedHeaderOrPayload() {
        for(index in listOf(0,8,24,fixture.lastIndex)) {
            val damaged=fixture.copyOf()
            damaged[index]=(damaged[index].toInt() xor 1).toByte()
            assertTrue(runCatching{BackupRecords.verify(damaged,password)}.isFailure)
        }
    }
}
