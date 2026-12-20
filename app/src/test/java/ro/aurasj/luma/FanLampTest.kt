package ro.aurasj.luma

import org.junit.Assert.assertEquals
import org.junit.Test

class FanLampTest {
    // BLE-ADV-for-Humans 6315691, GoldenVectors.kt, index 2, seed 0x1234.
    // Its signed V2 codec matches the phone application's v3 preset.
    @Test fun referenceFrames() {
        fun check(codec: String, cmd: Command, id: Int, expected: String) {
            val profile = Profile.entries.first { it.codec == codec }
            val frame = FanLamp.encode(profile, cmd, id, 7, 100, 50, seed = 0x1234, index = 2)
            assertEquals(codec, expected, frame.hex())
        }
        check("fanlamp_pro_v1", Command.PAIR, 0x3d5022, "77f8b65f2b5e00fc3151ccfed24c2e0a2bfce18fbc79e6a62e71")
        check("lampsmart_pro_v1", Command.PAIR, 0x3d5022, "77f8b65f2b5e00fc3151ccfed24c2e4a2bfce18fbc79e0612e71")
        check("lampsmart_pro_v1", Command.ON, 0x3d5022, "77f8b65f2b5e00fc3151d0fed20824cb2bfce18fbc793f9d2e71")
        check("fanlamp_pro_v3", Command.OFF, 0xd2135c22.toInt(), "f0082080138e4187ebfb01d009d2f80091d1c57d17053412dc7f")
        check("lampsmart_pro_v3", Command.ON, 0xd2135c22.toInt(), "f0083080138e4182ebfb01d009d3f80091d1c5c227053412972e")
    }

    // ha-ble-adv aa900ec tests/codecs/test_fanlamp.py, excluding AD flags, length and type.
    @Test fun whiteChannelsAndPairing() {
        val id = 0xd2135c22.toInt()
        val warm = FanLamp.encode(Profile.FAN_V1, Command.WARMTH, 0x3d5022, 58, 100, 100, 0xbe, 2)
        assertEquals("77f8b65f2b5e00fc31515cfed208db0ae7fcb0def42860490ee1", warm.hex())
        val pair = FanLamp.encode(Profile.FAN_V2, Command.PAIR, id, 116, 100, 50, 0x2b53, 2)
        assertEquals("f0081080b801e122c6f2d3a76744a49f67f6b6a2228b532be1b5", pair.hex())
        val cold = FanLamp.encode(Profile.FAN_V2, Command.WHITE, id, 67, 100, 0, 0x2b53, 2)
        assertEquals("f0081080b830e122c6f2d3a7674da49f6709b6a2228b532bafe4", cold.hex())
        val neutral = FanLamp.encode(Profile.FAN_V3, Command.WHITE, id, 58, 100, 50, 0x2b53, 2)
        assertEquals("f0082080b84fe122c6f2d3a7674da49f670949829f8b532baa9c", neutral.hex())
    }

    @Test fun allProfilesFitLegacyServiceUuidAdvertising() {
        for (profile in Profile.entries.filter { it.family.uuidList }) {
            val bytes = FanLamp.encode(profile, Command.WHITE, 12345, 124, 10, 100, 0x1234)
            assertEquals(26, bytes.size)
            assertEquals(0, profile.nextCounter(124))
            assertEquals(bytes.hex(), FanLamp.encode(profile, Command.WARMTH, 12345, 124, 10, 100, 0x1234).hex())
        }
    }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}
