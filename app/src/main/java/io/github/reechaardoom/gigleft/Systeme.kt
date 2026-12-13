package io.github.reechaardoom.gigleft

/** Ein erkanntes System: Pixel-Icon und Anzeigename. */
data class Konsole(val icon: Int, val name: String)

/**
 * Ordnername → System. Groß-/Kleinschreibung, Leer- und Sonderzeichen
 * werden ignoriert: "PS2", "ps2", "PlayStation 2" und "playstation_2" sind gleich.
 * Unbekannte Ordner bekommen das neutrale Controller-Icon und ihren eigenen Namen.
 */
object Systeme {

    private val bekannt: List<Pair<Konsole, List<String>>> = listOf(
        Konsole(R.drawable.ic_sys_gb, "Game Boy") to listOf("gb", "gameboy", "dmg"),
        Konsole(R.drawable.ic_sys_gbc, "GBC") to listOf("gbc", "gameboycolor", "cgb"),
        Konsole(R.drawable.ic_sys_gba, "GBA") to listOf("gba", "gameboyadvance", "agb"),
        Konsole(R.drawable.ic_sys_nds, "DS") to listOf("nds", "ds", "nintendods"),
        Konsole(R.drawable.ic_sys_3ds, "3DS") to listOf("3ds", "n3ds", "nintendo3ds"),
        Konsole(R.drawable.ic_sys_psp, "PSP") to listOf("psp", "playstationportable"),
        Konsole(R.drawable.ic_sys_nes, "NES") to listOf("nes", "famicom", "fc", "nintendo", "nintendoentertainmentsystem"),
        Konsole(R.drawable.ic_sys_snes, "SNES") to listOf("snes", "sfc", "superfamicom", "supernintendo", "supernes"),
        Konsole(R.drawable.ic_sys_n64, "N64") to listOf("n64", "nintendo64"),
        Konsole(R.drawable.ic_sys_gc, "GameCube") to listOf("gc", "gamecube", "ngc", "nintendogamecube"),
        Konsole(R.drawable.ic_sys_wii, "Wii") to listOf("wii", "nintendowii"),
        Konsole(R.drawable.ic_sys_wiiu, "Wii U") to listOf("wiiu", "nintendowiiu"),
        Konsole(R.drawable.ic_sys_switch, "Switch") to listOf("switch", "nsw", "ns", "nintendoswitch"),
        Konsole(R.drawable.ic_sys_ps1, "PS1") to listOf("ps1", "psx", "ps", "playstation", "playstation1"),
        Konsole(R.drawable.ic_sys_ps2, "PS2") to listOf("ps2", "playstation2"),
    )

    private val nachAlias: Map<String, Konsole> =
        bekannt.flatMap { (k, aliase) -> aliase.map { it to k } }.toMap()

    private fun normalisieren(name: String): String =
        name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

    fun erkennen(ordnerName: String): Konsole =
        nachAlias[normalisieren(ordnerName)]
            ?: Konsole(R.drawable.ic_sys_generic, ordnerName)
}
