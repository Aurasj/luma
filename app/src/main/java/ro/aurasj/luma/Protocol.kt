package ro.aurasj.luma

enum class Command { PAIR, ON, OFF, WHITE, WARMTH }

enum class Family(val title: String, val hint: String, val uuidList: Boolean = false) {
    GUANG("Zhi Guang", "Încearcă întâi Zhijia v0 pentru lampa LMX. Pentru Zhi Guang 2 încearcă Zhimei v2."),
    JIA("Zhi Jia", "Alege versiunea din aplicația Zhi Jia. Dacă nu o cunoști, începe cu v2 și continuă cu v1 sau v0."),
    SMART("LampSmart Pro", "Începe cu v3. Apasă Asociază în primele 5 secunde de la pornire. Dacă nu răspunde, încearcă v2 sau v1.", true),
    FAN("FanLamp Pro", "Începe cu v3, apoi încearcă v2 sau v1 la o nouă pornire. Comenzile vizează lumina principală.", true)
}

enum class Profile(val codec: String, val family: Family, val label: String, val step: Int = 1) {
    GUANG_V0("zhiguang_v0", Family.GUANG, "Zhijia v0"),
    GUANG_V1("zhiguang_v1", Family.GUANG, "Zhijia v1", 2),
    GUANG_V2("zhiguang_v2", Family.GUANG, "Zhijia v2", 2),
    GUANG_MEI("zhiguang2_v2", Family.GUANG, "Zhimei v2"),
    JIA_V2("zhijia_v2", Family.JIA, "v2", 2),
    JIA_V1("zhijia_v1", Family.JIA, "v1", 2),
    JIA_V0("zhijia_v0", Family.JIA, "v0"),
    SMART_V3("lampsmart_pro_v3", Family.SMART, "v3"),
    SMART_V2("lampsmart_pro_v2", Family.SMART, "v2"),
    SMART_V1("lampsmart_pro_v1", Family.SMART, "v1"),
    FAN_V3("fanlamp_pro_v3", Family.FAN, "v3"),
    FAN_V2("fanlamp_pro_v2", Family.FAN, "v2"),
    FAN_V1("fanlamp_pro_v1", Family.FAN, "v1");

    val title get() = "${family.title} · $label"
    // Reuse the keys from the first Zhi Guang releases.
    val storageKey get() = when (this) {
        GUANG_V0 -> "ZHIJIA_V0"
        GUANG_V1 -> "ZHIJIA_V1"
        GUANG_V2 -> "ZHIJIA_V2"
        GUANG_MEI -> "ZHIMEI_V2"
        else -> codec
    }
    fun nextCounter(counter: Int) = (counter + step) % 125

    fun encode(command: Command, id: Int, counter: Int, light: Light = Light()): ByteArray =
        if (family.uuidList) FanLamp.encode(this, command, id, counter, light.brightness, light.warmth)
        else Zhijia.encode(this, command, id, counter, light.brightness, light.warmth)

    fun adjustments(brightness: Boolean, warmth: Boolean): List<Command> = buildList {
        if (warmth && !family.uuidList) add(Command.WARMTH)
        // Some Zhimei receivers reset the brightness during a temperature change.
        if (brightness || (warmth && (family.uuidList || this@Profile == GUANG_MEI))) add(Command.WHITE)
    }
}

data class Light(val brightness: Int = 100, val warmth: Int = 50) {
    init {
        require(brightness in 1..100 && warmth in 0..100)
    }
}
