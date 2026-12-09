package com.ntmreader.international

/**
 * On-device book language detection (own code, no third-party model): the script narrows the candidates,
 * then frequent function words decide between languages that share a script. Works on whole books, not on short phrases.
 */
internal object LanguageDetector {
    /** Most frequent short words per language (lower case). Diacritics make many Latin languages easy to separate. */
    private val words: Map<String, Set<String>> = mapOf(
        "en" to "the and of to a in that is was he for it with as his on be at by i had not are but from or have an they which you were her she there".w(),
        "de" to "der die und in den von zu das mit sich des auf für ist im dem nicht ein eine als auch es an werden aus er hat dass sie nach wird bei".w(),
        "fr" to "le de la et les des en un une du que est pour qui dans par plus pas au sur ne se il elle sont avec ce son mais nous vous".w(),
        "es" to "de la que el en y los del se las por un para con no una su al lo como más pero sus le ya o este sí porque esta entre cuando".w(),
        "it" to "di e il la che in a per un è non una del con si da sono le gli al della ma come anche più ho nel questo lo io".w(),
        "pt" to "de a o que e do da em um para é com não uma os no se na por mais as dos como mas foi ao ele das tem à seu sua ou".w(),
        "nl" to "de en van het een in is dat op te zijn voor met die niet aan er als ook maar om dan bij door wordt zo nog ze hij".w(),
        "da" to "og i at det en den til er som på de med han af for ikke der var mig sig men et har om vi min havde ham hun nu over".w(),
        "nb" to "og i det som på er en til å av for med at har de ikke den han var seg men om et vi meg hun kan etter skal ble".w(),
        "sv" to "och i att det som en på är av för med till den har de inte om ett han men var jag sig från vi så kan när".w(),
        "is" to "og að í á er sem það um við hann ekki var en til með hún af þá þeir eru ég frá þegar eða".w(),
        "fi" to "ja on ei että se oli hän olla kun mutta niin myös ovat jo tai sen kuin mitä vain nyt ole voi minä".w(),
        "et" to "ja on ei et see oli ta kui mis aga nii ka siis veel või oma mida seda ning pole kõik nagu".w(),
        "hu" to "a az és hogy nem is egy meg de csak volt van már még ha mint ki mi el azt ez akkor pedig minden".w(),
        "pl" to "i w nie się na że z do to jest jak co ale o tak po od za jego już przez tylko jej był może są".w(),
        "cs" to "a se v na je že to s z do o i jsem jak by ale za jeho není tak co jako už jsou bylo pro".w(),
        "sk" to "a sa v na je že to s z do o ako by ale za jeho nie tak čo už sú bolo pre som aj".w(),
        "sl" to "in je se v na da so za z ne pa kot to bi tudi ki od do ali sem še smo pri le".w(),
        "hr" to "i je u se na da su za od a ne što to kao s iz bi koji ili sam li će ali".w(),
        "bs" to "i je u se na da su za od a ne što to kao s iz bi koji ili sam li će ali kako".w(),
        "sr" to "i je u se na da su za od a ne što to kao s iz bi koji ili sam li će ali".w(),
        "ro" to "și de în a la cu nu se că pe o un din ce mai este sau care fi să ca dar lui".w(),
        "lt" to "ir į kad tai su yra jis o bet iš ne buvo kaip jo už apie tik dar arba bus".w(),
        "lv" to "un ir ka par no uz ar tas bet viņš ko kā arī vai jau nav to tā es mēs".w(),
        "sq" to "dhe të në një që për me nga është nuk se do ka i e por si edhe mund".w(),
        "tr" to "ve bir bu da de için ile ne çok o gibi daha ama ki ben sonra kadar var olarak".w(),
        "id" to "yang dan di itu dengan untuk tidak ini dari dalam akan pada juga ke karena ada mereka saya".w(),
        "ca" to "de la i el que a en un per les els del amb una no es és al com més però".w(),
        "ga" to "an agus na ar a i is ag ach go le bhí sé sí do ní mé seo sin".w(),
        "mt" to "il u l li ta fl għal ma minn biex jew kien din dan huwa hija ukoll".w(),
        "lb" to "an der de a vun ze mat ass net déi och ech et si dat fir hien".w(),
        "la" to "et in est non ad cum quod qui ut sed quae esse sunt enim nec atque per ab".w(),
        "ru" to "и в не на что я с он как это по но из к его все она так же было от".w(),
        "uk" to "і в не на що я з він як це по але з до його все вона так же було від та".w(),
        "be" to "і ў не на што я з ён як гэта па але да яго ўсё яна так было ад".w(),
        "bg" to "и в на не да се е че с за от това по като но той тя са съм ще".w(),
        "mk" to "и во на не да се е дека со за од тоа по како но тој таа се ќе".w(),
    )

    private fun String.w() = split(' ').filter(String::isNotBlank).toSet()

    /** BCP-47 base code of the detected language, or null when the text is too short or unclear. */
    fun detect(text: String): String? {
        val sample = text.take(60_000)
        val letters = sample.count(Char::isLetter)
        if (letters < 40) return null
        fun share(range: IntRange) = sample.count { it.code in range }.toDouble() / letters
        when {
            share(0x0600..0x06FF) > .3 -> return if (sample.any { it in "ٹڈڑںےۓہۂھ" }) "ur" else "ar"
            share(0x0980..0x09FF) > .3 -> return "bn"
            share(0x0900..0x097F) > .3 -> return "hi"
            share(0x4E00..0x9FFF) > .2 -> return "zh"
            share(0x0370..0x03FF) > .3 -> return "el"
        }
        val cyrillic = share(0x0400..0x04FF) > .3
        val tokens = WORD.allMatches(sample.take(20_000).lowercase()).map { it.second }.take(12_000)
        if (tokens.isEmpty()) return null
        val counts = tokens.groupingBy { it }.eachCount()
        val candidates = words.filterKeys { (it in CYRILLIC) == cyrillic }
        val scored = candidates.mapValues { (_, list) -> list.sumOf { counts[it] ?: 0 }.toDouble() / tokens.size }
        var best = scored.maxByOrNull { it.value } ?: return null
        if (best.value < .05) return null
        // Letters that only one of several close languages uses break near ties.
        val letterHints = mapOf("uk" to "їєґі", "be" to "ўі", "bg" to "ъщ", "mk" to "ѓќѕљњџ", "sr" to "ђћљњџ", "ru" to "ыэё",
            "sk" to "ôäĺŕ", "cs" to "ěůř", "is" to "þð", "da" to "æø", "nb" to "æø", "ro" to "țș", "lv" to "ļņģķ", "lt" to "ėųįū",
            "hu" to "őű", "pl" to "łąęńśźż", "tr" to "ğış", "mt" to "ħġż", "et" to "õ", "sq" to "ë", "ca" to "·òï", "es" to "ñ¿¡", "pt" to "ãõç", "hr" to "đ")
        val close = scored.filter { it.value > best.value * .8 }
        if (close.size > 1) {
            best = close.maxByOrNull { (code, score) ->
                score + (letterHints[code]?.sumOf { c -> sample.count { it.lowercaseChar() == c } }?.toDouble()?.div(letters) ?: 0.0) * 5
            } ?: best
        }
        return best.key
    }

    private val WORD = Regex("""\p{L}+""")
    private val CYRILLIC = setOf("ru", "uk", "be", "bg", "mk", "sr")
}
