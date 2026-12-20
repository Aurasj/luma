// Adapted from BLE-ADV-for-Humans (FanLampCodecs, Bits, LampCommands, codec_specs)
// and ha-ble-adv (fanlamp.py). MIT notices in assets/THIRD_PARTY_LICENSES.txt.
package ro.aurasj.luma

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

/** Raw AD type 0x03 payload, a list of thirteen little-endian 16-bit UUIDs. */
internal object FanLamp {
    fun encode(
        profile: Profile, command: Command, id: Int, counter: Int,
        brightness: Int, warmth: Int, seed: Int? = null, index: Int = 0
    ): ByteArray {
        val smart = profile.family == Family.SMART
        val tx = profile.nextCounter(counter)
        val nonce = seed ?: Random.nextInt(1, 65526)
        val op = when (command) {
            Command.PAIR -> 0x28
            Command.ON -> 0x10
            Command.OFF -> 0x11
            Command.WHITE, Command.WARMTH -> 0x21
        }
        // Full intensity on both channels at neutral white, taper one towards either end.
        val level = if (op == 0x21) brightness.coerceIn(1, 100) * 255 / 100 else 0
        val cold = level * (200 - 2 * warmth).coerceIn(0, 100) / 100
        val warm = level * (2 * warmth).coerceIn(0, 100) / 100
        return when (profile) {
            Profile.FAN_V1, Profile.SMART_V1 -> legacy(smart, id, index, tx, nonce, op, cold, warm)
            Profile.FAN_V2, Profile.SMART_V2 -> modern(smart, false, id, index, tx, nonce, op, cold, warm)
            Profile.FAN_V3, Profile.SMART_V3 -> modern(smart, true, id, index, tx, nonce, op, cold, warm)
            else -> error("Unsupported codec: ${profile.codec}")
        }
    }

    private fun legacy(
        smart: Boolean, id: Int, index: Int, tx: Int, seed: Int, op: Int, cold: Int, warm: Int
    ): ByteArray {
        val pairing = op == 0x28
        val high = (id ushr 8) and 0xf0
        val arg2 = if (!smart) 0x83 else if (pairing) 0x81 else 0
        val data = bytes(
            op, id, high or index, if (pairing) id else cold, if (pairing) high else warm,
            arg2, tx, 0, seed xor (id ushr 16), seed, seed ushr 8, seed
        )
        val inner = crc(data, seed xor 0xffff)
        val checked = data + bytes(inner ushr 8, inner)
        val outer = crc(checked, 0xa5be)
        val payload = checked + bytes(outer ushr 8, outer)
        var register = 0x0c
        for (i in payload.indices) {
            var value = Integer.reverse(payload[i].toInt()) ushr 24
            repeat(8) { bit ->
                register = register shl 1
                if (register and 0x80 != 0) {
                    register = register xor 0x11
                    value = value xor (1 shl bit)
                }
                register = register and 0x7f
            }
            payload[i] = value.toByte()
        }
        return bytes(0x77, 0xf8, 0xb6, 0x5f, 0x2b, 0x5e, 0, 0xfc, 0x31, 0x51) + payload
    }

    // Both versions use the upstream V2 codec. V3 adds a brand prefix and signature.
    private fun modern(
        smart: Boolean, signed: Boolean, id: Int, index: Int, tx: Int, seed: Int,
        op: Int, cold: Int, warm: Int
    ): ByteArray {
        val prefix = if (!signed) 0x10 else if (smart) 0x30 else 0x20
        val data = bytes(
            prefix, 0x80, 0, tx, 0, if (smart) 1 else 4,
            id, id ushr 8, id ushr 16, id ushr 24, index, op, 0, 0, 0, cold, warm,
            0, 0, 0, seed, seed ushr 8
        )
        if (signed) {
            val key = bytes(seed, seed ushr 8, tx, 0x0d, 0xbf, 0xe6, 0x42, 0x68,
                0x41, 0x99, 0x2d, 0x0f, 0xb0, 0x54, 0xbb, 0x16)
            val cipher = Cipher.getInstance("AES/ECB/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
            val tag = cipher.doFinal(data, 1, 16)
            if (tag[0].toInt() == 0 && tag[1].toInt() == 0) {
                tag[0] = -1
                tag[1] = -1
            }
            tag.copyInto(data, 17, 0, 2)
        }
        for (i in 2 until 20) {
            val mask = boxes[(seed + i + 7) and 31] xor seed
            data[i] = (data[i].toInt() xor mask).toByte()
        }
        val checksum = crc(data, seed xor 0xffff)
        return bytes(0xf0, 0x08) + data + bytes(checksum, checksum ushr 8)
    }

    private val boxes = intArrayOf(
        0xb7, 0xfd, 0x93, 0x26, 0x36, 0x3f, 0xf7, 0xcc, 0x34, 0xa5, 0xe5, 0xf1, 0x71, 0xd8, 0x31, 0x15,
        0x04, 0xc7, 0x23, 0xc3, 0x18, 0x96, 0x05, 0x9a, 0x07, 0x12, 0x80, 0xe2, 0xeb, 0x27, 0xb2, 0x75
    )

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun crc(data: ByteArray, initial: Int): Int {
        var value = initial
        for (b in data) {
            value = value xor ((b.toInt() and 255) shl 8)
            repeat(8) {
                value = if (value and 0x8000 != 0) (value shl 1) xor 0x1021 else value shl 1
                value = value and 0xffff
            }
        }
        return value
    }
}
