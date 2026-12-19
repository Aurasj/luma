// Adapted from BLE-ADV-for-Humans and ha-ble-adv. See assets/THIRD_PARTY_LICENSES.txt.
package ro.aurasj.luma

enum class Command { PAIR, ON, OFF }

object ZhijiaV0 {
    fun nextCounter(counter: Int) = (counter + 1) % 125

    /** Manufacturer data including the little-endian company ID. Counter is pre-incremented. */
    fun encode(command: Command, id: Int, counter: Int): ByteArray {
        require(id in 1..0xffff)
        val tx = nextCounter(counter)
        val low = id and 255
        val high = id ushr 8
        // Single controller group (index 0), no command arguments.
        val header = bytes(0xf9, 0x08, 0x49)
        val op = when (command) {
            Command.PAIR -> 0xb4
            Command.ON -> 0xb3
            Command.OFF -> 0xb2
        }
        val body = bytes(low, 0, 0, 0, op, high, low xor tx, 0)
        val payload = (bytes(0x33, 0xaa, 0x55) + body.mask(tx)).withCrc()
        return header + payload.whiten(0x7f).whiten(0x37)
    }
}

private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

private fun ByteArray.mask(value: Int) = ByteArray(size) { (this[it].toInt() xor value).toByte() }

private fun ByteArray.withCrc(): ByteArray {
    var crc = 0xffff
    for (byte in this) {
        crc = crc xor (byte.toInt() and 255)
        repeat(8) { crc = if (crc and 1 == 1) (crc ushr 1) xor 0x8408 else crc ushr 1 }
    }
    crc = crc xor 0xffff
    return this + bytes(crc, crc ushr 8)
}

private fun ByteArray.whiten(seed: Int): ByteArray {
    var register = seed
    return ByteArray(size) { i ->
        var value = this[i].toInt()
        repeat(8) { bit ->
            register = register shl 1
            if (register and 0x80 != 0) {
                register = register xor 0x11
                value = value xor (1 shl bit)
            }
            register = register and 0x7f
        }
        value.toByte()
    }
}
