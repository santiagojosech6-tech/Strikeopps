package com.example.game.model

enum class CharacterCategory(val title: String) {
    VENEZUELA("VENEZUELA"),
    ANIME("ANIME"),
    LEYENDAS("LEYENDAS"),
    TACTICO("TÁCTICO")
}

enum class HeadgearStyle {
    BERET,
    MUSTACHE_CAP,
    BICORNE,
    VISOR_SPORT,
    BLINDFOLD_WHITE_HAIR,
    SPIKY_MARKINGS,
    HORSE_EARS_CAP,
    HORSE_EARS_RIBBON,
    SPIKY_HAIR_GI,
    SPIKY_SAIYAN_ARMOR,
    HELMET_SPECOPS,
    NINJA_HEADBAND,
    STRAW_HAT,
    SOCCER_JERSEY,
    CYBER_HOOD
}

enum class CharacterId {
    CHAVEZ,
    MADURO,
    BOLIVAR,
    YULIMAR,
    GOJO,
    SUKUNA,
    GOLD_SHIP,
    TOKAI_TEIO,
    MAMBO_UMA,
    GOKU,
    VEGETA,
    NARUTO,
    LUFFY,
    RONALDO,
    MESSI,
    GHOST_OPS,
    VIPER_OPS,
    ETHAN_ZERO
}

data class CharacterSpec(
    val id: CharacterId,
    val name: String,
    val title: String,
    val category: CharacterCategory,
    val originTag: String,
    val quote: String,
    val voiceLine: String,
    val voicePitch: Float,
    val voiceRate: Float,
    val headgear: HeadgearStyle,
    val skinColor: FloatArray,
    val outfitColor: FloatArray,
    val accentColor: FloatArray,
    val hairOrHatColor: FloatArray,
    val visorColor: FloatArray
) {
    override fun equals(other: Any?): Boolean = (other as? CharacterSpec)?.id == id
    override fun hashCode(): Int = id.hashCode()
}

object CharacterVoiceHelper {
    fun googleTtsLang(character: CharacterSpec): String = when (character.id) {
        CharacterId.GOJO, CharacterId.SUKUNA, CharacterId.GOKU, CharacterId.VEGETA,
        CharacterId.GOLD_SHIP, CharacterId.TOKAI_TEIO, CharacterId.MAMBO_UMA,
        CharacterId.NARUTO, CharacterId.LUFFY -> "ja"
        else -> "es-US"
    }

    fun googleIntroPhrase(character: CharacterSpec): String = when (character.id) {
        CharacterId.GOJO -> "Daijobu desho. Datte kimi yowai mo. Ryoiki Tenkai!"
        CharacterId.SUKUNA -> "Bure mono ga. Watashi no Ryoiki ni haire!"
        CharacterId.GOKU -> "Ossu! Ora Goku! Ikkuzo, Kamehameha!"
        CharacterId.VEGETA -> "Ore wa Saiyajin no ouji Bejita da! Kakatte koi!"
        CharacterId.GOLD_SHIP -> "Gorushi toujou! Zensoku zenshin da!"
        CharacterId.TOKAI_TEIO -> "Boku no Teio suteppu ni tsuite korareru ka na?"
        CharacterId.MAMBO_UMA -> "Mambo! Matikanetannhauser ikimasu yo!"
        CharacterId.NARUTO -> "Ore wa Uzumaki Naruto dattebayo! Rasengan!"
        CharacterId.LUFFY -> "Kaizoku-ou ni ore wa naru! Gia Fifusu!"
        else -> character.voiceLine
    }

    fun powerCalloutText(character: CharacterSpec, power: AnimePower): String {
        return when (power) {
            AnimePower.VACIO_PURPURA -> if (character.id == CharacterId.GOJO) {
                "¡Expansión de Dominio: Vacío Púrpura!"
            } else {
                "¡${character.name}: Poder Vacío Púrpura!"
            }
            AnimePower.SANTUARIO_MALDITO -> if (character.id == CharacterId.SUKUNA) {
                "¡Expansión de Dominio: Santuario Maldito!"
            } else {
                "¡${character.name}: Santuario Maldito!"
            }
            AnimePower.KAMEHAMEHA -> if (character.id == CharacterId.NARUTO) {
                "¡Rasengan al máximo, Dattebayo!"
            } else {
                "¡Ka... me... ha... me... HAAA!"
            }
            AnimePower.SUPER_SAIYAJIN -> if (character.id == CharacterId.LUFFY) {
                "¡Gear 5: Modo Liberación!"
            } else {
                "¡Despierta el Super Saiyajin!"
            }
            AnimePower.TURBO_UMAMUSUME -> if (character.id == CharacterId.MAMBO_UMA) {
                "¡Mambo Turbo a máxima velocidad!"
            } else {
                "¡Turbo Triple Corona al máximo!"
            }
        }
    }

    fun powerCalloutGoogleAudioText(character: CharacterSpec, power: AnimePower): Pair<String, String> {
        return when (power) {
            AnimePower.VACIO_PURPURA -> if (character.id == CharacterId.GOJO) {
                "ja" to "Ryoiki Tenkai! Muryo Kusho! Kyoshiki Murasaki!"
            } else {
                "es-US" to "Activando Vacio Purpura!"
            }
            AnimePower.SANTUARIO_MALDITO -> if (character.id == CharacterId.SUKUNA) {
                "ja" to "Ryoiki Tenkai! Fukuma Mizushi!"
            } else {
                "es-US" to "Activando Santuario Maldito!"
            }
            AnimePower.KAMEHAMEHA -> if (character.id == CharacterId.NARUTO) {
                "ja" to "Rasengan! Dattebayo!"
            } else {
                "ja" to "Ka me ha me HAAA!"
            }
            AnimePower.SUPER_SAIYAJIN -> if (character.id == CharacterId.LUFFY) {
                "ja" to "Gia Fifusu! Gomu Gomu no!"
            } else {
                "ja" to "Supa Saiyajin! Fainaru Furasshu!"
            }
            AnimePower.TURBO_UMAMUSUME -> if (character.id == CharacterId.MAMBO_UMA) {
                "ja" to "Mambo! Zenryoku zenshin!"
            } else {
                "ja" to "Sankan no chikara! Zensoku zenshin!"
            }
        }
    }
}

object CharacterRoster {
    val all: List<CharacterSpec> = listOf(
        // === ICONOS DE VENEZUELA ===
        CharacterSpec(
            id = CharacterId.CHAVEZ,
            name = "Comandante Chávez",
            title = "Boina Roja Táctica",
            category = CharacterCategory.VENEZUELA,
            originTag = "VENEZUELA",
            quote = "Patria táctica y pulso firme en el campo.",
            voiceLine = "¡Por ahora y para siempre, unidad batalla y victoria en el mapa!",
            voicePitch = 0.78f,
            voiceRate = 0.96f,
            headgear = HeadgearStyle.BERET,
            skinColor = floatArrayOf(0.76f, 0.56f, 0.42f),
            outfitColor = floatArrayOf(0.24f, 0.34f, 0.20f),
            accentColor = floatArrayOf(0.86f, 0.14f, 0.14f),
            hairOrHatColor = floatArrayOf(0.84f, 0.10f, 0.10f),
            visorColor = floatArrayOf(1.0f, 0.82f, 0.18f)
        ),
        CharacterSpec(
            id = CharacterId.MADURO,
            name = "Nicolás Maduro",
            title = "Operador Miraflores",
            category = CharacterCategory.VENEZUELA,
            originTag = "VENEZUELA",
            quote = "Modo combate activado con chaleco tricolor.",
            voiceLine = "¡Activado el combo táctico, nadie se rinde en esta partida!",
            voicePitch = 0.82f,
            voiceRate = 0.95f,
            headgear = HeadgearStyle.MUSTACHE_CAP,
            skinColor = floatArrayOf(0.78f, 0.58f, 0.44f),
            outfitColor = floatArrayOf(0.16f, 0.26f, 0.52f),
            accentColor = floatArrayOf(0.95f, 0.78f, 0.12f),
            hairOrHatColor = floatArrayOf(0.14f, 0.14f, 0.16f),
            visorColor = floatArrayOf(0.95f, 0.22f, 0.20f)
        ),
        CharacterSpec(
            id = CharacterId.BOLIVAR,
            name = "Simón Bolívar",
            title = "El Libertador",
            category = CharacterCategory.VENEZUELA,
            originTag = "VENEZUELA",
            quote = "La victoria táctica exige precisión y coraje.",
            voiceLine = "¡La gloria no consiste en ser grande, sino en ser preciso y valiente!",
            voicePitch = 0.88f,
            voiceRate = 1.0f,
            headgear = HeadgearStyle.BICORNE,
            skinColor = floatArrayOf(0.84f, 0.66f, 0.52f),
            outfitColor = floatArrayOf(0.12f, 0.20f, 0.48f),
            accentColor = floatArrayOf(0.96f, 0.76f, 0.16f),
            hairOrHatColor = floatArrayOf(0.12f, 0.14f, 0.20f),
            visorColor = floatArrayOf(1.0f, 0.85f, 0.25f)
        ),
        CharacterSpec(
            id = CharacterId.YULIMAR,
            name = "Yulimar Strike",
            title = "Salto Vinotinto",
            category = CharacterCategory.VENEZUELA,
            originTag = "VENEZUELA",
            quote = "Velocidad aérea récord en cada salto.",
            voiceLine = "¡Récord mundial y pura energía vinotinto en cada salto!",
            voicePitch = 1.24f,
            voiceRate = 1.08f,
            headgear = HeadgearStyle.VISOR_SPORT,
            skinColor = floatArrayOf(0.48f, 0.30f, 0.20f),
            outfitColor = floatArrayOf(0.46f, 0.08f, 0.18f),
            accentColor = floatArrayOf(0.98f, 0.78f, 0.18f),
            hairOrHatColor = floatArrayOf(0.92f, 0.38f, 0.20f),
            visorColor = floatArrayOf(0.0f, 0.92f, 1.0f)
        ),

        // === PERSONAJES DE ANIME ===
        CharacterSpec(
            id = CharacterId.GOJO,
            name = "Satoru Gojo",
            title = "Hechicero Infinito",
            category = CharacterCategory.ANIME,
            originTag = "JUJUTSU KAISEN",
            quote = "Entre el cielo y el mapa, soy el más preciso.",
            voiceLine = "Tranquilo, soy el más fuerte. Expansión de dominio: Vacío Infinito.",
            voicePitch = 1.05f,
            voiceRate = 1.05f,
            headgear = HeadgearStyle.BLINDFOLD_WHITE_HAIR,
            skinColor = floatArrayOf(0.92f, 0.78f, 0.68f),
            outfitColor = floatArrayOf(0.10f, 0.12f, 0.18f),
            accentColor = floatArrayOf(0.0f, 0.88f, 1.0f),
            hairOrHatColor = floatArrayOf(0.94f, 0.96f, 1.0f),
            visorColor = floatArrayOf(0.05f, 0.90f, 1.0f)
        ),
        CharacterSpec(
            id = CharacterId.SUKUNA,
            name = "Ryomen Sukuna",
            title = "Rey de Maldiciones",
            category = CharacterCategory.ANIME,
            originTag = "JUJUTSU KAISEN",
            quote = "Santuario abierto. Ningún rival queda en pie.",
            voiceLine = "Conoce tu lugar, insensato. ¡Santuario Maldito!",
            voicePitch = 0.72f,
            voiceRate = 0.92f,
            headgear = HeadgearStyle.SPIKY_MARKINGS,
            skinColor = floatArrayOf(0.88f, 0.72f, 0.64f),
            outfitColor = floatArrayOf(0.85f, 0.82f, 0.78f),
            accentColor = floatArrayOf(0.76f, 0.10f, 0.18f),
            hairOrHatColor = floatArrayOf(0.92f, 0.45f, 0.52f),
            visorColor = floatArrayOf(1.0f, 0.14f, 0.22f)
        ),
        CharacterSpec(
            id = CharacterId.GOLD_SHIP,
            name = "Gold Ship",
            title = "Corredora Caótica",
            category = CharacterCategory.ANIME,
            originTag = "UMAMUSUME",
            quote = "¡A toda velocidad por el centro del mapa!",
            voiceLine = "¡Golshi al ataque! ¡Agárrense que vamos a toda velocidad!",
            voicePitch = 1.32f,
            voiceRate = 1.12f,
            headgear = HeadgearStyle.HORSE_EARS_CAP,
            skinColor = floatArrayOf(0.94f, 0.80f, 0.72f),
            outfitColor = floatArrayOf(0.82f, 0.14f, 0.20f),
            accentColor = floatArrayOf(0.98f, 0.80f, 0.18f),
            hairOrHatColor = floatArrayOf(0.90f, 0.92f, 0.95f),
            visorColor = floatArrayOf(1.0f, 0.76f, 0.16f)
        ),
        CharacterSpec(
            id = CharacterId.TOKAI_TEIO,
            name = "Tokai Teio",
            title = "Monarca de Pista",
            category = CharacterCategory.ANIME,
            originTag = "UMAMUSUME",
            quote = "Paso imparable hacia la triple corona.",
            voiceLine = "¡Nadie puede alcanzar mi paso Teio! ¡Por la triple corona!",
            voicePitch = 1.36f,
            voiceRate = 1.10f,
            headgear = HeadgearStyle.HORSE_EARS_RIBBON,
            skinColor = floatArrayOf(0.93f, 0.79f, 0.70f),
            outfitColor = floatArrayOf(0.14f, 0.34f, 0.76f),
            accentColor = floatArrayOf(0.98f, 0.82f, 0.26f),
            hairOrHatColor = floatArrayOf(0.42f, 0.26f, 0.18f),
            visorColor = floatArrayOf(0.30f, 0.80f, 1.0f)
        ),
        CharacterSpec(
            id = CharacterId.GOKU,
            name = "Son Goku",
            title = "Guerrero Z",
            category = CharacterCategory.ANIME,
            originTag = "DRAGON BALL",
            quote = "¡Esto se pone emocionante! ¡Vamos con todo!",
            voiceLine = "¡Hola, soy Goku! ¡Prepárate para un Kamehameha a máxima potencia!",
            voicePitch = 1.12f,
            voiceRate = 1.08f,
            headgear = HeadgearStyle.SPIKY_HAIR_GI,
            skinColor = floatArrayOf(0.90f, 0.70f, 0.56f),
            outfitColor = floatArrayOf(0.96f, 0.42f, 0.08f),
            accentColor = floatArrayOf(0.10f, 0.24f, 0.72f),
            hairOrHatColor = floatArrayOf(0.08f, 0.08f, 0.10f),
            visorColor = floatArrayOf(1.0f, 0.86f, 0.18f)
        ),
        CharacterSpec(
            id = CharacterId.VEGETA,
            name = "Vegeta",
            title = "Príncipe Saiyajin",
            category = CharacterCategory.ANIME,
            originTag = "DRAGON BALL",
            quote = "Insectos... nadie supera mi puntería.",
            voiceLine = "¡Soy el príncipe de los saiyajin! ¡Mi poder supera los nueve mil!",
            voicePitch = 0.84f,
            voiceRate = 1.04f,
            headgear = HeadgearStyle.SPIKY_SAIYAN_ARMOR,
            skinColor = floatArrayOf(0.90f, 0.72f, 0.58f),
            outfitColor = floatArrayOf(0.12f, 0.26f, 0.68f),
            accentColor = floatArrayOf(0.96f, 0.96f, 0.98f),
            hairOrHatColor = floatArrayOf(0.09f, 0.09f, 0.12f),
            visorColor = floatArrayOf(0.95f, 0.25f, 0.35f)
        ),

        // === OPERADORES TÁCTICOS ===
        CharacterSpec(
            id = CharacterId.GHOST_OPS,
            name = "Ghost Recon",
            title = "Fuerza Especial",
            category = CharacterCategory.TACTICO,
            originTag = "STRIKE OPS",
            quote = "Silencio en la mira, impacto asegurado.",
            voiceLine = "Bravo Seis entrando en posición. Silencio táctico activado.",
            voicePitch = 0.80f,
            voiceRate = 0.98f,
            headgear = HeadgearStyle.HELMET_SPECOPS,
            skinColor = floatArrayOf(0.84f, 0.68f, 0.56f),
            outfitColor = floatArrayOf(0.18f, 0.22f, 0.28f),
            accentColor = floatArrayOf(0.0f, 0.88f, 1.0f),
            hairOrHatColor = floatArrayOf(0.14f, 0.16f, 0.20f),
            visorColor = floatArrayOf(0.0f, 0.90f, 1.0f)
        ),
        CharacterSpec(
            id = CharacterId.VIPER_OPS,
            name = "Viper Crimson",
            title = "Asalto Urbano",
            category = CharacterCategory.TACTICO,
            originTag = "STRIKE OPS",
            quote = "Avance rápido por flanco izquierdo.",
            voiceLine = "Objetivo en la mira. Avanzando a toda velocidad por el flanco.",
            voicePitch = 1.15f,
            voiceRate = 1.04f,
            headgear = HeadgearStyle.HELMET_SPECOPS,
            skinColor = floatArrayOf(0.82f, 0.65f, 0.52f),
            outfitColor = floatArrayOf(0.28f, 0.14f, 0.16f),
            accentColor = floatArrayOf(1.0f, 0.38f, 0.14f),
            hairOrHatColor = floatArrayOf(0.16f, 0.14f, 0.16f),
            visorColor = floatArrayOf(1.0f, 0.35f, 0.15f)
        ),
        CharacterSpec(
            id = CharacterId.MAMBO_UMA,
            name = "Mambo Tannhauser",
            title = "Ídolo Umamusume",
            category = CharacterCategory.ANIME,
            originTag = "UMAMUSUME",
            quote = "¡Mambo! ¡Cantando y corriendo a toda mecha!",
            voiceLine = "¡Mambo! ¡Mambo! ¡Omatsuri Mambo en el campo de batalla!",
            voicePitch = 1.38f,
            voiceRate = 1.12f,
            headgear = HeadgearStyle.HORSE_EARS_CAP,
            skinColor = floatArrayOf(0.95f, 0.82f, 0.74f),
            outfitColor = floatArrayOf(0.18f, 0.28f, 0.62f),
            accentColor = floatArrayOf(0.98f, 0.42f, 0.68f),
            hairOrHatColor = floatArrayOf(0.56f, 0.34f, 0.24f),
            visorColor = floatArrayOf(1.0f, 0.54f, 0.78f)
        ),
        CharacterSpec(
            id = CharacterId.NARUTO,
            name = "Naruto Uzumaki",
            title = "Séptimo Hokage",
            category = CharacterCategory.ANIME,
            originTag = "NARUTO SHIPPUDEN",
            quote = "¡Ese es mi camino ninja, Dattebayo!",
            voiceLine = "¡De veras! ¡Prepárate para mi Rasengan, Dattebayo!",
            voicePitch = 1.14f,
            voiceRate = 1.08f,
            headgear = HeadgearStyle.NINJA_HEADBAND,
            skinColor = floatArrayOf(0.92f, 0.76f, 0.62f),
            outfitColor = floatArrayOf(0.96f, 0.42f, 0.08f),
            accentColor = floatArrayOf(0.10f, 0.12f, 0.16f),
            hairOrHatColor = floatArrayOf(0.98f, 0.84f, 0.18f),
            visorColor = floatArrayOf(0.18f, 0.76f, 1.0f)
        ),
        CharacterSpec(
            id = CharacterId.LUFFY,
            name = "Monkey D. Luffy",
            title = "Gear 5 Emperador",
            category = CharacterCategory.ANIME,
            originTag = "ONE PIECE",
            quote = "¡Seré el Rey de los Piratas en este mapa!",
            voiceLine = "¡Gomu Gomu no! ¡Voy a convertirme en el Rey de los Piratas!",
            voicePitch = 1.18f,
            voiceRate = 1.10f,
            headgear = HeadgearStyle.STRAW_HAT,
            skinColor = floatArrayOf(0.90f, 0.72f, 0.58f),
            outfitColor = floatArrayOf(0.86f, 0.14f, 0.18f),
            accentColor = floatArrayOf(0.96f, 0.80f, 0.16f),
            hairOrHatColor = floatArrayOf(0.94f, 0.78f, 0.28f),
            visorColor = floatArrayOf(1.0f, 0.96f, 0.82f)
        ),
        CharacterSpec(
            id = CharacterId.RONALDO,
            name = "Cristiano Ronaldo",
            title = "Comandante CR7",
            category = CharacterCategory.LEYENDAS,
            originTag = "CR7 LEYENDA",
            quote = "Mentalidad ganadora. ¡SIIIUUU en cada baja!",
            voiceLine = "¡SIIIIUUU! ¡Nadie trabaja ni dispara más duro que yo!",
            voicePitch = 0.86f,
            voiceRate = 1.02f,
            headgear = HeadgearStyle.SOCCER_JERSEY,
            skinColor = floatArrayOf(0.84f, 0.64f, 0.50f),
            outfitColor = floatArrayOf(0.76f, 0.10f, 0.16f),
            accentColor = floatArrayOf(0.12f, 0.54f, 0.24f),
            hairOrHatColor = floatArrayOf(0.10f, 0.10f, 0.12f),
            visorColor = floatArrayOf(1.0f, 0.84f, 0.18f)
        ),
        CharacterSpec(
            id = CharacterId.MESSI,
            name = "Lionel Messi",
            title = "La Pulga 10",
            category = CharacterCategory.LEYENDAS,
            originTag = "LA PULGA 10",
            quote = "Precisión milimétrica al ángulo del arco.",
            voiceLine = "¿Qué mirás, bobo? ¡Andá pa' allá que ya te ganamos!",
            voicePitch = 0.96f,
            voiceRate = 1.00f,
            headgear = HeadgearStyle.SOCCER_JERSEY,
            skinColor = floatArrayOf(0.88f, 0.70f, 0.58f),
            outfitColor = floatArrayOf(0.28f, 0.74f, 0.96f),
            accentColor = floatArrayOf(0.96f, 0.97f, 1.0f),
            hairOrHatColor = floatArrayOf(0.18f, 0.14f, 0.12f),
            visorColor = floatArrayOf(0.98f, 0.84f, 0.24f)
        ),
        CharacterSpec(
            id = CharacterId.ETHAN_ZERO,
            name = "Ethan Zero",
            title = "Striker Sangre Fría",
            category = CharacterCategory.TACTICO,
            originTag = "BLOOD STRIKE",
            quote = "Deslizamiento, placa y ejecución sin piedad.",
            voiceLine = "¡Activando protocolo Blood Strike! Placas listas y avance rápido.",
            voicePitch = 0.76f,
            voiceRate = 1.00f,
            headgear = HeadgearStyle.CYBER_HOOD,
            skinColor = floatArrayOf(0.82f, 0.66f, 0.54f),
            outfitColor = floatArrayOf(0.12f, 0.14f, 0.20f),
            accentColor = floatArrayOf(0.98f, 0.18f, 0.26f),
            hairOrHatColor = floatArrayOf(0.08f, 0.10f, 0.14f),
            visorColor = floatArrayOf(1.0f, 0.22f, 0.30f)
        )
    )

    fun byId(id: CharacterId): CharacterSpec = all.first { it.id == id }
}
