// Adapted from Brands3.kt and ha-ble-adv zhijia.py / zhimei.py. See assets/THIRD_PARTY_LICENSES.txt.
package ro.aurasj.luma

internal object Zhijia {
    /** Raw manufacturer data, including the little-endian company ID. All commands use group 0. */
    fun encode(
        profile: Profile, command: Command, id: Int, counter: Int, brightness: Int, warmth: Int
    ): ByteArray {
        val tx = profile.nextCounter(counter)
        val guang = profile.family == Family.GUANG
        val mei = profile == Profile.GUANG_MEI
        val header = bytes(0xf9, 0x08, 0x49)
        val low = id and 255
        val mid = (id ushr 8) and 255
        if (mei || profile == Profile.GUANG_V0 || profile == Profile.JIA_V0) {
            require(id in 1..0xffff)
            val op = when (command) {
                Command.PAIR -> 0xb4
                Command.ON -> 0xb3
                Command.OFF -> 0xb2
                Command.WHITE -> 0xb5
                Command.WARMTH -> 0xb7
            }
            // The Zhimei variant reverses both ID order and the temperature scale.
            val value = when (command) {
                Command.WHITE -> brightness * 10
                Command.WARMTH -> (if (mei) 100 - warmth else warmth) * 10
                else -> 0
            }
            val first = if (mei) mid else low
            val second = if (mei) low else mid
            val arg2 = value and 255
            val body = bytes(first, 0, 0, value ushr 8, op, second, first xor tx, arg2)
            val prefix = if (guang) bytes(0x33, 0xaa, 0x55) else bytes(0x08, 0x80, 0x98)
            val payload = (prefix + body.mask(tx xor arg2)).withCrc()
            return if (mei) header + payload.whiten(0x48) + ByteArray(10) { (0x10 + it).toByte() }
            else header + payload.whiten(0x7f).whiten(0x37)
        }

        require(id in 1..0xffffff)
        val high = id ushr 16
        val op = when (command) {
            Command.PAIR -> 0xa2
            Command.ON -> 0xa5
            Command.OFF -> 0xa6
            Command.WHITE -> 0xad
            Command.WARMTH -> 0xae
        }
        val arg = when (command) {
            Command.WHITE -> brightness * 250 / 100
            Command.WARMTH -> warmth * 250 / 100
            else -> 0
        }
        val mac = if (guang) intArrayOf(0x20, 0x03, 0x05) else intArrayOf(0x19, 0x01, 0x10)
        val key = op xor arg xor low xor mid xor high xor tx xor mac[0] xor mac[1] xor mac[2]
        val body = intArrayOf(
            arg, key, low, 0, tx, 0, 0, mac[0], 0, op, mac[1], 0,
            mid xor low, mac[2] xor tx, 0, high xor op, 0
        )
        if (profile == Profile.GUANG_V1 || profile == Profile.JIA_V1) {
            body[14] = mac[0]
            val prefix = if (guang) bytes(0xa0, 0xc0, 4, 4) else bytes(0x55, 0x08, 0x80, 0x98)
            return header + (prefix + body.pivot(2, 4, 9, 12, 13, 15)).withCrc().whiten(0x37)
        }
        require(profile == Profile.GUANG_V2 || profile == Profile.JIA_V2)
        body[1] = key xor op
        body[8] = low xor tx xor mac[0]
        body[14] = low xor tx xor op
        val payload = body.pivot(3, 7, 11, 12, 13, 15) + ByteArray(5)
        return bytes(0x22, 0x9d) + (payload.whiten(0xd3) + ByteArray(2)).whiten(0x6f)
    }
}

private fun IntArray.pivot(vararg indices: Int): ByteArray {
    val value = indices.fold(0) { acc, i -> acc xor this[i] }
    return bytes(*this).mask(if (value and 1 == 0) value xor 255 else value)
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
