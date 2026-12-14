package io.github.reechaardoom.gigleft

/** Ein erkanntes System: Pixel-Icon und Anzeigename. */
data class Konsole(val icon: Int, val name: String)

/**
 * Ordnername → System. Groß-/Kleinschreibung, Leer- und Sonderzeichen
 * werden ignoriert: "PS2", "ps2", "PlayStation 2" und "playstation_2" sind gleich.
 *
 * Nur Ordner, die hier stehen, werden angezeigt. Alles andere (themes, bios,
 * downloaded_media, eigene Ordner …) blendet GigLeft aus.
 * Die Namen decken die üblichen Ordner von ES-DE, RetroArch, Daijisho, Cocoon & Co. ab.
 */
object Systeme {

    private val g = R.drawable.ic_sys_generic

    private val bekannt: List<Pair<Konsole, List<String>>> = listOf(
        // ---- mit eigenem Pixel-Icon ----
        Konsole(R.drawable.ic_sys_gb, "Game Boy") to listOf("gb", "gameboy", "dmg"),
        Konsole(R.drawable.ic_sys_gbc, "GBC") to listOf("gbc", "gameboycolor", "cgb"),
        Konsole(R.drawable.ic_sys_gba, "GBA") to listOf("gba", "gameboyadvance", "agb"),
        Konsole(R.drawable.ic_sys_nds, "DS") to listOf("nds", "ds", "nintendods", "ndsi", "dsi"),
        Konsole(R.drawable.ic_sys_3ds, "3DS") to listOf("3ds", "n3ds", "nintendo3ds", "new3ds"),
        Konsole(R.drawable.ic_sys_psp, "PSP") to listOf("psp", "playstationportable"),
        Konsole(R.drawable.ic_sys_nes, "NES") to listOf("nes", "famicom", "fc", "nintendo", "nintendoentertainmentsystem"),
        Konsole(R.drawable.ic_sys_snes, "SNES") to listOf("snes", "sfc", "superfamicom", "supernintendo", "supernes", "snesna"),
        Konsole(R.drawable.ic_sys_n64, "N64") to listOf("n64", "nintendo64"),
        Konsole(R.drawable.ic_sys_gc, "GameCube") to listOf("gc", "gamecube", "ngc", "nintendogamecube"),
        Konsole(R.drawable.ic_sys_wii, "Wii") to listOf("wii", "nintendowii"),
        Konsole(R.drawable.ic_sys_wiiu, "Wii U") to listOf("wiiu", "nintendowiiu"),
        Konsole(R.drawable.ic_sys_switch, "Switch") to listOf("switch", "nsw", "ns", "nintendoswitch"),
        Konsole(R.drawable.ic_sys_ps1, "PS1") to listOf("ps1", "psx", "ps", "playstation", "playstation1"),
        Konsole(R.drawable.ic_sys_ps2, "PS2") to listOf("ps2", "playstation2"),

        // ---- Nintendo (Controller-Icon) ----
        Konsole(g, "Famicom Disk") to listOf("fds", "famicomdisksystem"),
        Konsole(g, "Satellaview") to listOf("satellaview", "bsx"),
        Konsole(g, "Sufami Turbo") to listOf("sufami", "sufamiturbo"),
        Konsole(g, "N64DD") to listOf("n64dd"),
        Konsole(g, "Virtual Boy") to listOf("virtualboy", "vb"),
        Konsole(g, "Pokémon mini") to listOf("pokemini", "pokemonmini"),
        Konsole(g, "Game & Watch") to listOf("gameandwatch", "gw", "gamewatch"),

        // ---- Sony ----
        Konsole(g, "PS3") to listOf("ps3", "playstation3"),
        Konsole(g, "PS Vita") to listOf("psvita", "vita", "playstationvita"),

        // ---- Microsoft ----
        Konsole(g, "Xbox") to listOf("xbox"),
        Konsole(g, "Xbox 360") to listOf("xbox360", "x360"),

        // ---- Sega ----
        Konsole(g, "Mega Drive") to listOf("megadrive", "genesis", "md", "segagenesis", "segamegadrive"),
        Konsole(g, "Master System") to listOf("mastersystem", "sms", "segamastersystem"),
        Konsole(g, "Game Gear") to listOf("gamegear", "gg", "segagamegear"),
        Konsole(g, "Mega CD") to listOf("megacd", "segacd", "mcd"),
        Konsole(g, "32X") to listOf("sega32x", "32x"),
        Konsole(g, "Saturn") to listOf("saturn", "segasaturn"),
        Konsole(g, "Dreamcast") to listOf("dreamcast", "dc", "segadreamcast"),
        Konsole(g, "SG-1000") to listOf("sg1000", "sg"),
        Konsole(g, "Naomi") to listOf("naomi", "naomi2", "naomigd"),
        Konsole(g, "Atomiswave") to listOf("atomiswave"),
        Konsole(g, "Model 2") to listOf("model2", "segamodel2"),
        Konsole(g, "Model 3") to listOf("model3", "segamodel3"),

        // ---- NEC / SNK / Bandai ----
        Konsole(g, "PC Engine") to listOf("pcengine", "pce", "tg16", "turbografx16", "turbografx", "tg"),
        Konsole(g, "PC Engine CD") to listOf("pcenginecd", "pcecd", "tgcd", "turbografxcd"),
        Konsole(g, "SuperGrafx") to listOf("supergrafx", "sgfx"),
        Konsole(g, "PC-FX") to listOf("pcfx"),
        Konsole(g, "Neo Geo") to listOf("neogeo", "ng", "aes", "mvs"),
        Konsole(g, "Neo Geo CD") to listOf("neogeocd", "ngcd"),
        Konsole(g, "Neo Geo Pocket") to listOf("ngp", "neogeopocket"),
        Konsole(g, "NGP Color") to listOf("ngpc", "neogeopocketcolor"),
        Konsole(g, "WonderSwan") to listOf("wonderswan", "ws", "wswan"),
        Konsole(g, "WonderSwan Color") to listOf("wonderswancolor", "wsc", "wswanc"),

        // ---- Atari ----
        Konsole(g, "Atari 2600") to listOf("atari2600", "a2600", "2600"),
        Konsole(g, "Atari 5200") to listOf("atari5200", "a5200", "5200"),
        Konsole(g, "Atari 7800") to listOf("atari7800", "a7800", "7800"),
        Konsole(g, "Atari 800") to listOf("atari800", "atari8bit", "atarixe"),
        Konsole(g, "Atari Lynx") to listOf("atarilynx", "lynx"),
        Konsole(g, "Atari Jaguar") to listOf("atarijaguar", "jaguar"),
        Konsole(g, "Jaguar CD") to listOf("atarijaguarcd", "jaguarcd"),
        Konsole(g, "Atari ST") to listOf("atarist", "st"),

        // ---- Arcade ----
        Konsole(g, "Arcade") to listOf("arcade", "mame", "mame2003", "mame2003plus", "mame2010", "fbneo", "fba", "finalburn", "finalburnneo"),
        Konsole(g, "CPS1") to listOf("cps1", "cps"),
        Konsole(g, "CPS2") to listOf("cps2"),
        Konsole(g, "CPS3") to listOf("cps3"),
        Konsole(g, "Daphne") to listOf("daphne", "laserdisc"),

        // ---- Computer ----
        Konsole(g, "DOS") to listOf("dos", "msdos", "pc", "dosbox"),
        Konsole(g, "Windows") to listOf("windows", "win", "winlator"),
        Konsole(g, "ScummVM") to listOf("scummvm"),
        Konsole(g, "Amiga") to listOf("amiga", "amiga500", "amiga600", "amiga1200", "amigacd32", "cd32", "cdtv"),
        Konsole(g, "C64") to listOf("c64", "commodore64"),
        Konsole(g, "C128") to listOf("c128"),
        Konsole(g, "VIC-20") to listOf("vic20"),
        Konsole(g, "Amstrad CPC") to listOf("amstradcpc", "cpc"),
        Konsole(g, "ZX Spectrum") to listOf("zxspectrum", "zxs", "spectrum"),
        Konsole(g, "ZX81") to listOf("zx81"),
        Konsole(g, "MSX") to listOf("msx", "msx1", "msx2", "msx2plus", "msxturbor"),
        Konsole(g, "X68000") to listOf("x68000", "x68k"),
        Konsole(g, "PC-88") to listOf("pc88", "pc8800"),
        Konsole(g, "PC-98") to listOf("pc98", "pc9800"),
        Konsole(g, "Apple II") to listOf("apple2", "appleii", "apple2gs"),

        // ---- weitere Konsolen ----
        Konsole(g, "3DO") to listOf("3do", "panasonic3do"),
        Konsole(g, "CD-i") to listOf("cdi", "cdimono1", "philipscdi"),
        Konsole(g, "ColecoVision") to listOf("coleco", "colecovision"),
        Konsole(g, "Intellivision") to listOf("intellivision", "intv"),
        Konsole(g, "Vectrex") to listOf("vectrex"),
        Konsole(g, "Odyssey²") to listOf("odyssey2", "videopac", "o2em"),
        Konsole(g, "Channel F") to listOf("channelf", "fairchildchannelf"),
        Konsole(g, "Supervision") to listOf("supervision"),
        Konsole(g, "Arduboy") to listOf("arduboy"),

        // ---- Fantasy-Konsolen & Ports ----
        Konsole(g, "PICO-8") to listOf("pico8"),
        Konsole(g, "TIC-80") to listOf("tic80"),
        Konsole(g, "Lutro") to listOf("lutro"),
        Konsole(g, "EasyRPG") to listOf("easyrpg", "rpgmaker"),
        Konsole(g, "Ports") to listOf("ports", "port"),
    )

    private val nachAlias: Map<String, Konsole> =
        bekannt.flatMap { (k, aliase) -> aliase.map { it to k } }.toMap()

    private fun normalisieren(name: String): String =
        name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

    /** Das System zu einem Ordnernamen, oder null, wenn der Ordner kein bekanntes System ist. */
    fun erkennen(ordnerName: String): Konsole? = nachAlias[normalisieren(ordnerName)]

    /**
     * Anzeige für eine ganze Liste: Gibt es dasselbe System mehrmals (z. B. "nes" und
     * "famicom"), bekommt jeder Eintrag seinen Ordnernamen dazu: "NES (famicom)".
     */
    fun anzeigen(liste: List<RomEintrag>): List<Konsole> {
        val konsolen = liste.map { erkennen(it.ordner) ?: Konsole(g, it.ordner) }
        val doppelt = konsolen.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
        return konsolen.mapIndexed { i, k ->
            if (k.name in doppelt) k.copy(name = "${k.name} (${liste[i].ordner})") else k
        }
    }
}
