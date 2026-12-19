package ro.aurasj.luma

import org.junit.Assert.assertEquals
import org.junit.Test

class ProtocolTest {
    // Produced by BLE-ADV-for-Humans 6315691, Codecs.byId(...).encode
    // with Conf(id=45763, index=0, txCount=123), mutated across the three calls.
    private fun checkFrames(protocol: Protocol, pair: String, on: String, off: String) {
        var counter = 123
        for ((cmd, expected) in listOf(Command.PAIR to pair, Command.ON to on, Command.OFF to off)) {
            val frame = protocol.encode(cmd, 45763, counter)
            assertEquals(cmd.name, expected, frame.joinToString("") { "%02x".format(it) })
            counter = protocol.nextCounter(counter)
        }
    }

    @Test fun zhijiaV0() = checkFrames(
        Protocol.ZHIJIA_V0,
        "f90849b2ce2c384312e876c42e45c789",
        "f90849b2ce2c443f6e940db82e39fc0a",
        "f90849b2ce2c453e6f950db92e38ac50"
    )

    @Test fun zhijiaV1() = checkFrames(
        Protocol.ZHIJIA_V1,
        "f90849e629afd42911476f0d2fbfb37c2e48c66546c27d78b38e",
        "f90849e629afd42914476f0f2fbfb37c2948c66544c27a78ebcb",
        "f90849e629afd42911476f092fbfb37c2a48c66542c27978559b"
    )

    @Test fun zhijiaV2() = checkFrames(
        Protocol.ZHIJIA_V2,
        "229d67ca7403e4303caa47208349cab0abb43e4a5f85f69ca919",
        "229d9d328ef91ccac650bfdd79b330485449c44a5f85f69ca919",
        "229d67ce7403e0303caa43248349cab4abb03e4a5f85f69ca919"
    )

    @Test fun zhimeiV2() = checkFrames(
        Protocol.ZHIMEI_V2,
        "f90849b2ce2c494312e876b55f4519b310111213141516171819",
        "f90849b2ce2c353f6e940dc95f39223010111213141516171819",
        "f90849b2ce2c343e6f950dc85f38726a10111213141516171819"
    )
}
