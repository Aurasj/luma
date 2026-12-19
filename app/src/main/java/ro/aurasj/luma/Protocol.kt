// Adapted from BLE-ADV-for-Humans and ha-ble-adv. See assets/THIRD_PARTY_LICENSES.txt.
package ro.aurasj.luma

enum class Command { PAIR, ON, OFF }

enum class Protocol(val label: String, val step: Int) {
    ZHIJIA_V2("Zhijia v2", 2),
    ZHIJIA_V1("Zhijia v1", 2),
    ZHIJIA_V0("Zhijia v0", 1),
    ZHIMEI_V2("Zhimei v2", 1);

    fun nextCounter(counter: Int) = (counter + step) % 125

    /** Manufacturer data including the little-endian company ID. Counter is pre-incremented. */
    fun encode(command: Command, id: Int, counter: Int): ByteArray {
        require(id in 1..0xffff)
        val tx = nextCounter(counter)
        val low = id and 255
        val high = id ushr 8
        // Single controller group (index 0), no command arguments.
        val header = bytes(0xf9, 0x08, 0x49)
        if (this == ZHIJIA_V0 || this == ZHIMEI_V2) {
            val op = when (command) {
                Command.PAIR -> 0xb4
                Command.ON -> 0xb3
                Command.OFF -> 0xb2
            }
            val first = if (this == ZHIJIA_V0) low else high
            val second = if (this == ZHIJIA_V0) high else low
            val body = bytes(first, 0, 0, 0, op, second, first xor tx, 0)
            val payload = (bytes(0x33, 0xaa, 0x55) + body.mask(tx)).withCrc()
            return if (this == ZHIJIA_V0) header + payload.whiten(0x7f).whiten(0x37)
            else header + payload.whiten(0x48) + ByteArray(10) { (0x10 + it).toByte() }
        }

        // Zhijia v1/v2 use a 24-bit ID. Keep its top byte zero to share the 16-bit ID.
        val op = when (command) {
            Command.PAIR -> 0xa2
            Command.ON -> 0xa5
            Command.OFF -> 0xa6
        }
        val key = op xor low xor high xor tx xor 0x20 xor 0x03 xor 0x05
        val body = intArrayOf(
            0, key, low, 0, tx, 0, 0, 0x20, 0, op, 0x03, 0,
            high xor low, 0x05 xor tx, 0, op, 0
        )
        if (this == ZHIJIA_V1) {
            body[14] = body[7]
            val payload = bytes(0xa0, 0xc0, 4, 4) + body.pivot(2, 4, 9, 12, 13, 15)
            return header + payload.withCrc().whiten(0x37)
        }
        body[1] = key xor op
        body[8] = low xor tx xor 0x20
        body[14] = low xor tx xor op
        val payload = body.pivot(3, 7, 11, 12, 13, 15) + ByteArray(5)
        return bytes(0x22, 0x9d) + (payload.whiten(0xd3) + ByteArray(2)).whiten(0x6f)
    }
}

private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

private fun ByteArray.mask(value: Int) = ByteArray(size) { (this[it].toInt() xor value).toByte() }

private fun IntArray.pivot(vararg indices: Int): ByteArray {
    val value = indices.fold(0) { acc, i -> acc xor this[i] }
    return bytes(*this).mask(if (value and 1 == 0) value xor 255 else value)
}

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
