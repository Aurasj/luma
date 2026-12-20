package ro.aurasj.luma

import org.junit.Assert.assertEquals
import org.junit.Test

class ProtocolTest {
    @Test fun profilesKeepSeparateStorage() {
        assertEquals(13, Profile.entries.size)
        assertEquals(Profile.entries.size, Profile.entries.map { it.codec }.distinct().size)
        assertEquals(Profile.entries.size, Profile.entries.map { it.storageKey }.distinct().size)
        assertEquals("ZHIJIA_V0", Profile.GUANG_V0.storageKey)
    }

    @Test fun whiteControlsRespectTheSelectedProtocol() {
        for (profile in Profile.entries) {
            assertEquals(listOf(Command.WHITE), profile.adjustments(true, false))
            assertEquals(emptyList<Command>(), profile.adjustments(false, false))
            val scene = if (profile.family.uuidList) listOf(Command.WHITE)
                else listOf(Command.WARMTH, Command.WHITE)
            assertEquals(scene, profile.adjustments(true, true))
            val warmth = if (profile.family.uuidList || profile == Profile.GUANG_MEI) scene
                else listOf(Command.WARMTH)
            assertEquals(warmth, profile.adjustments(false, true))
        }
    }

    @Test fun controllerFramesFitLegacyAdvertisingAtBothLimits() {
        for (profile in Profile.entries) {
            for (light in listOf(Light(1, 0), Light(100, 100))) {
                for (command in Command.entries) {
                    val frame = profile.encode(command, 0x4022, 124, light)
                    val short = profile == Profile.GUANG_V0 || profile == Profile.JIA_V0
                    assertEquals(profile.title, if (short) 16 else 26, frame.size)
                }
            }
        }
    }
}
