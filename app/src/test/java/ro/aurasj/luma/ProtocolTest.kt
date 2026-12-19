package ro.aurasj.luma

import org.junit.Assert.assertEquals
import org.junit.Test

class ProtocolTest {
    // Produced by BLE-ADV-for-Humans 6315691, Codecs.byId(...).encode
    // with Conf(id=45763, index=0, txCount=123), mutated across the three calls.
    private fun checkFrames(pair: String, on: String, off: String) {
        var counter = 123
        for ((cmd, expected) in listOf(Command.PAIR to pair, Command.ON to on, Command.OFF to off)) {
            val frame = ZhijiaV0.encode(cmd, 45763, counter)
            assertEquals(cmd.name, expected, frame.joinToString("") { "%02x".format(it) })
            counter = ZhijiaV0.nextCounter(counter)
        }
    }

    @Test fun zhijiaV0() = checkFrames(
        "f90849b2ce2c384312e876c42e45c789",
        "f90849b2ce2c443f6e940db82e39fc0a",
        "f90849b2ce2c453e6f950db92e38ac50"
    )
}
