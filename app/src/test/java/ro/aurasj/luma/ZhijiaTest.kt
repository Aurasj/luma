package ro.aurasj.luma

import org.junit.Assert.assertEquals
import org.junit.Test

class ZhijiaTest {
    // ha-ble-adv aa900ec, encode_advs with index=0, tx_count=123, then sequential calls.
    // 42% brightness and 68% warmth exercise both bytes and Zhimei's reversed scale.
    private fun checkFrames(codec: String, id: Int, vararg expected: String) {
        val profile = Profile.entries.single { it.codec == codec }
        val commands = listOf(Command.PAIR, Command.ON, Command.OFF, Command.WHITE, Command.WARMTH)
        assertEquals(commands.size, expected.size)
        var counter = 123
        for ((i, command) in commands.withIndex()) {
            val frame = Zhijia.encode(profile, command, id, counter, 42, 68)
            assertEquals(command.name, expected[i], frame.joinToString("") { "%02x".format(it) })
            counter = profile.nextCounter(counter)
        }
    }

    @Test fun zhijia_v0() = checkFrames(
        "zhijia_v0", 45763,
        "f9084989e4e1384312e876c42e45a5ea",
        "f9084989e4e1443f6e940db82e399e69",
        "f9084989e4e1453e6f950db92e38ce33",
        "f9084989e4e1e299c833ad1e8a3bf066",
        "f9084989e4e1ef94c53da213863aaa53"
    )

    @Test fun zhijia_v1() = checkFrames(
        "zhijia_v1", 10597059,
        "f9084913e12b489d2af3dbb99b0b3ec89afe72d1e74f68cc0dec",
        "f9084913e12b489d2ff3dbbb9b0b3ec89dfe72d1e54f6fcc55a9",
        "f9084913e12b489d2af3dbbd9b0b3ec89efe72d1e34f6cccebf9",
        "f9084913e12b48f44af3dbbf9b0b3ec895fe72d1e14f67cc31f7",
        "f9084913e12b483784f3dbb19b0b3ec896fe72d1ef4f64cc5043"
    )

    @Test fun zhijia_v2() = checkFrames(
        "zhijia_v2", 10597059,
        "229d1537067196424ee10c52f33bb8d7d9674c4a5f85f69ca919",
        "229defcffc8b6eb8b41bf4af09c1422f269ab64a5f85f69ca919",
        "229d1533067192424ee10856f33bb8d3d9634c4a5f85f69ca919",
        "229d8aaef08766b4b817fcab05cd4e27269eba4a5f85f69ca919",
        "229dbb9102759a464ae5005af73fbcdbd96f484a5f85f69ca919"
    )

    @Test fun zhiguang_v0() = checkFrames(
        "zhiguang_v0", 45763,
        "f90849b2ce2c384312e876c42e45c789",
        "f90849b2ce2c443f6e940db82e39fc0a",
        "f90849b2ce2c453e6f950db92e38ac50",
        "f90849b2ce2ce299c833ad1e8a3b9205",
        "f90849b2ce2cef94c53da213863ac830"
    )

    @Test fun zhiguang_v1() = checkFrames(
        "zhiguang_v1", 10597059,
        "f90849e629afd477ee19315371e1ed227016983b189c8226fd13",
        "f90849e629afd477eb19315171e1ed227716983b1a9c8526a556",
        "f90849e629afd477ee19315771e1ed227416983b1c9c86261b06",
        "f90849e629afd41e8e19315571e1ed227f16983b1e9c8d26c108",
        "f90849e629afd4dd4019315b71e1ed227c16983b109c8e26a0bc"
    )

    @Test fun zhiguang_v2() = checkFrames(
        "zhiguang_v2", 10597059,
        "229d39352a5dba6e62f4197edd1794eef54b604a5f85f69ca919",
        "229dc3cdd0a74294980ee18327ed6e160ab69a4a5f85f69ca919",
        "229d39312a5dbe6e62f41d7add1794eaf54f604a5f85f69ca919",
        "229da6acdcab4a989402e9872be1621e0ab2964a5f85f69ca919",
        "229d97932e59b66a66f01576d91390e2f543644a5f85f69ca919"
    )

    @Test fun zhiguang2_v2() = checkFrames(
        "zhiguang2_v2", 45763,
        "f90849b2ce2c494312e876b55f4519b310111213141516171819",
        "f90849b2ce2c353f6e940dc95f39223010111213141516171819",
        "f90849b2ce2c343e6f950dc85f38726a10111213141516171819",
        "f90849b2ce2c9399c833ad6ffb3b4c3f10111213141516171819",
        "f90849b2ce2c767c2dd64a8a1f3a14b510111213141516171819"
    )
}
