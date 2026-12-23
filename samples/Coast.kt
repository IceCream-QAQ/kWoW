package samples

// The same vector layers are parsed by Ui.Svg and painted by the active WowUI backend.
internal fun coast(sunset: Boolean, altitude: Int = 70, boat: Boolean = true, fog: Boolean = false): String {
    val sky = if (fog) "#C6D0D0" else if (sunset) "#FCB587" else "#9FD9E6"
    val sea = if (fog) "#688994" else if (sunset) "#827D9F" else "#2A98A3"
    val far = if (sunset) "#AB717C" else "#5EAAB2"
    val hill = if (sunset) "#594360" else "#196B70"
    val rock = if (sunset) "#322C48" else "#123E4A"
    val sunY = (if (sunset) 143 else 136) - altitude * (if (sunset) 40 else 96) / 100
    val sail = if (boat) """
          <path fill="#FFF8E0" d="M386 195L368 195L386 169Z M389 195V178L401 195Z"/>
          <path fill="$rock" d="M365 198H406L400 203H372Z"/>
    """ else ""
    return """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 480 260">
          <path fill="$sky" d="M0 0H480V260H0Z"/>
          <circle fill="#FFE6AB" cx="327" cy="$sunY" r="42"/>
          <path fill="#FFF4D4" d="M22 62Q27 52 45 54Q53 35 73 42Q84 43 92 55Q113 52 122 62Z M380 88Q391 77 406 80Q418 60 436 74Q441 76 443 81Q454 78 464 88Z"/>
          <path fill="$far" d="M0 120L69 91L144 123L199 97L271 137L324 140L409 118L480 90V166H0Z"/>
          <path fill="$sea" d="M0 142H480V260H0Z"/>
          <path fill="#FFE1A4" d="M285 144H364L350 147H300Z M311 152H352L338 155H298Z M309 161H340L326 164H295Z M320 171H345L343 173H316Z M313 184H340L334 186H312Z"/>
          <path fill="#DCEFD9" d="M208 162H260L246 164H205Z M245 196H303L291 199H247Z M180 218H235L221 221H177Z M346 222H425L401 225H340Z M366 167H393L389 169H363Z M284 239H323L309 242H279Z"/>
          <path fill="$hill" d="M0 96L67 130L101 144L162 139L184 156L219 171L225 183L157 197L75 210L0 242Z M391 158L441 122L480 119V169Z"/>
          <path fill="$rock" d="M0 134L69 154L93 179L134 184L162 219L203 235L214 260H0Z M377 260L404 232L443 221L480 192V260Z"/>
          <path fill="#FFF4DC" d="M118 151L126 81H147L155 151Z"/>
          <path fill="#E65B44" d="M124 103H149L151 119H122Z M118 151L120 136H153L155 151Z M119 79L136 65L154 79Z"/>
          <path fill="$rock" d="M123 79H150V84H123Z M121 97H152V101H121Z M133 131V123H139V131Z M135 60H138V70H135Z"/>
          <path stroke="$rock" stroke-width="2.5" fill="none" d="M126 82V98M136 82V98M147 82V98M213 64Q222 62 230 70Q235 59 246 58M255 45Q262 44 267 48Q273 41 279 42"/>
          $sail
        </svg>
    """.trimIndent()
}
