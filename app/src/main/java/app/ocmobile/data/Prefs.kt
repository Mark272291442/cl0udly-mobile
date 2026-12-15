package app.ocmobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.SecureRandom
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** App settings. Each field is Compose state stored in SharedPreferences. */
class Prefs(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("oc", Context.MODE_PRIVATE)

    init {
        // chat background, quick replies, borrowed looks and the mascot's own vibration are gone: drop what they kept
        // the side menu starts short (Remote devices, Memory, Mini game; Settings sits at the top): a menu nobody
        // rearranged goes to the new set, one somebody arranged by hand stays
        if (!sp.getBoolean("menu_2026_12", false)) runCatching {
            val was = sp.getString("drawer_sections", null)?.split(',')?.filter { it.isNotBlank() }?.toSet()
            val old = setOf("scheduled", "devices", "projects", "artifacts", "memory", "mascot", "settings")
            if (was != null && (was == old || was == old + "reflect")) sp.edit().remove("drawer_sections").apply()
            sp.edit().putBoolean("menu_2026_12", true).apply()
        }
        if (!sp.getBoolean("trimmed_2026_12b", false)) runCatching {
            sp.getString("chat_background", "")?.takeIf { it.isNotBlank() }?.let { runCatching { java.io.File(it).delete() } }
            val gone = listOf("chat_background", "chat_bg_dim", "quick_on", "quick_phrases", "reflect_period", "reflect_offered", "mascot_haptics") // i18n-ignore
            sp.edit().apply { gone.forEach { remove(it) } }.putBoolean("trimmed_2026_12b", true).apply()
        }
    }

    private fun str(key: String, def: String) = object : ReadWriteProperty<Any?, String> {
        var s by mutableStateOf(sp.getString(key, def) ?: def)
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) {
            s = value; sp.edit().putString(key, value).apply()
        }
    }

    private fun bool(key: String, def: Boolean) = object : ReadWriteProperty<Any?, Boolean> {
        var s by mutableStateOf(sp.getBoolean(key, def))
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
            s = value; sp.edit().putBoolean(key, value).apply()
        }
    }

    private fun lng(key: String, def: Long) = object : ReadWriteProperty<Any?, Long> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = sp.getLong(key, def)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Long) { sp.edit().putLong(key, value).apply() }
    }
    private fun dbl(key: String, def: Double) = object : ReadWriteProperty<Any?, Double> {
        var s by mutableStateOf(sp.getFloat(key, def.toFloat()).toDouble())
        override fun getValue(thisRef: Any?, property: KProperty<*>) = s
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Double) {
            s = value; sp.edit().putFloat(key, value.toFloat()).apply()
        }
    }

    // Side menu: its sections in order (hidden ones are left out), then what the chat list shows
    var drawerSections by str("drawer_sections", "devices,memory,mascot")
    // the last 12, then "Show more" under them, like the Claude app
    var drawerRecent by str("drawer_recent", "12")
    var drawerByDay by bool("drawer_by_day", true)
    var replyCards by bool("reply_cards", true)
    var winterIcons by bool("winter_icons", true)        // the winter set of icons
    var winterFrost by bool("winter_frost", true)        // frost round the input while the agent works
    var winterSnowfall by bool("winter_snowfall", true)  // snow falling on the home screen
    var winterCountdown by bool("winter_countdown", true) // the New Year countdown, then a day of fireworks
    var winterFlake by bool("winter_flake", true)        // the turning snowflake by the chosen model
    var winter by bool("winter", true)                  // snow, frost and the New Year countdown, 1 Dec to 15 Jan           // a reply split into cards at its headings, like in Claude
    var drawerPinned by bool("drawer_pinned", true)
    var drawerChatIcons by bool("drawer_chat_icons", true)
    var drawerHelpers by bool("drawer_helpers", true)
    var drawerStatus by bool("drawer_status", true)
    var drawerCompact by bool("drawer_compact", false)
    var drawerSearch by bool("drawer_search", true)
    var drawerHeader by bool("drawer_header", true)

    // Layout (Settings → Layout): each piece taken from the new Claude app can be turned off or changed
    var tabBar by bool("tab_bar", false)                  // tabs at the bottom of the main screens, off unless turned on in Appearance
    var tabs by str("tabs", "chats,projects,code,files")  // which tabs, in order
    var tabsInChat by bool("tabs_in_chat", false)         // false: a chat takes the whole screen
    var listGroup by str("list_group", "")                // day | status | folder | none; "" follows drawerByDay
    var plusStyle by str("plus_style", "popover")         // popover | sheet
    var replyFiles by bool("reply_files", true)           // "Files, 3" under a reply that changed files
    var composerChips by bool("composer_chips", true)     // folder · branch above the input in a code chat
    var micHold by bool("mic_hold", true)                 // hold the mic to dictate, let go to insert
    var searchProjects by bool("search_projects", true)   // search finds projects too
    var diffSigns by bool("diff_signs", true)             // + and − at the start of diff lines
    var codeSize by str("code_size", "12")                // text size in code and diffs
    fun group() = listGroup.ifBlank { if (drawerByDay) "day" else "none" }

    // Appearance
    /** Providers hidden from the model menus (comma-separated); they stay connected and in Settings. */
    var hiddenProviders by str("hidden_providers", "")
    /** Single models hidden from the model menus ("provider/model", comma-separated): a key that can't use one, a list too long. */
    var hiddenModels by str("hidden_models", "")
    fun modelHidden(provider: String, model: String) = "$provider/$model" in hiddenModels.split(',')
    fun setModelHidden(provider: String, model: String, hide: Boolean) {
        val l = hiddenModels.split(',').filter { it.isNotBlank() && it != "$provider/$model" }
        hiddenModels = (if (hide) l + "$provider/$model" else l).joinToString(",")
    }
    fun providerHidden(id: String) = id.isNotBlank() && id in hiddenProviders.split(',')
    fun hideProvider(id: String, hide: Boolean) {
        val l = hiddenProviders.split(',').filter { it.isNotBlank() && it != id }
        hiddenProviders = (if (hide) l + id else l).joinToString(",")
    }
    var customInstructions by str("custom_instructions", "")  // the first version's single text; moved into a set (Instructions)
    var instructionSets by str("instruction_sets", "")        // JSON list of named sets
    var activeInstructions by str("active_instructions", "")  // id of the set in use
    var instructionsOn by bool("instructions_on", true)
    var instructionsReplacePersona by bool("instructions_replace_persona", false)
    /** Models pinned to the top of the model panel by a long press, provider/model, in the order pinned. */
    var pinnedModels by str("pinned_models", "")
    fun modelPinned(provider: String, model: String) = "$provider/$model" in pinnedModels.split(',')
    fun setModelPinned(provider: String, model: String, pin: Boolean) {
        val l = pinnedModels.split(',').filter { it.isNotBlank() && it != "$provider/$model" }
        pinnedModels = (if (pin) l + "$provider/$model" else l).joinToString(",")
    }
    var recentModels by str("recent_models", "")      // provider/model, comma-separated, most recent first
    /** The interface: only cl0udly's own looks stay; one borrowed from another app reads as cl0udly. */
    var edition: String
        get() = editionStored.takeIf { it == "cloud" } ?: "cloud"
        set(v) { editionStored = v }
    private var editionStored by str("edition", "cloud")
    /** cl0udly's design: "new" (paper and ink, flat) or "classic" (night sky and pixel clouds). */
    var cloudStyle by str("cloud_style", "new")
    var colorMode by str("color_mode", "system")      // system | light | dark
    /** Dark theme on pure black, for OLED screens. */
    var amoled by bool("amoled", false)
    /** "" keeps the look's own accent, else #RRGGBB. */
    var accentColor by str("accent_color", "")
    /** Replies: "" the look's font, or sans | serif | mono. */
    var replyFont by str("reply_font", "")
    /** Line spacing of replies: "" normal, tight or loose. */
    var lineSpacing by str("line_spacing", "")
    /** Space between messages: "" normal, compact or roomy. */
    var chatDensity by str("chat_density", "")
    var fontStyle by str("font_style", "default")     // default | system
    var textSize by str("text_size", "medium")        // small | medium | large
    var codeFont by str("code_font", "mono")          // mono | system
    var wrapLines by bool("wrap_lines", false)
    var haptics by bool("haptics", true)

    // Mega search (beta), see MegaSearch
    var megaEnabled by bool("mega_enabled", false)     // shows it in the model menu
    var megaArmed by bool("mega_armed", false)         // picked in the menu: the next message starts one
    var megaModel by str("mega_model", "")             // provider/model; "" = the chat's model
    var megaTime by str("mega_time", "30")             // minutes, 0 = no limit
    var megaSites by str("mega_sites", "40")
    var megaTokens by str("mega_tokens", "400")        // thousands, 0 = no limit
    var megaParallel by str("mega_parallel", "3")
    var megaActions by str("mega_actions", "read")     // read | download | code
    var megaAskLinks by bool("mega_ask_links", true)
    var megaBlock by str("mega_block", "pinterest.com\nquora.com")
    var megaPrefer by str("mega_prefer", "")
    var megaReport by str("mega_report", "detailed")   // short | detailed | table
    var megaSaveFile by bool("mega_save_file", false)
    var megaSaveMemory by bool("mega_save_memory", false)
    var megaAnim by str("mega_anim", "full")           // full | reduced | off
    var megaNotify by bool("mega_notify", true)
    var megaConsent by bool("mega_consent", false)     // the risk notice was accepted
    var megaIds by str("mega_ids", "")                 // chats that ran one: id@start,…
    var limitWarned by str("limit_warned", "")       // the window already warned about, "5-hour@<reset>"
    var language by str("language", "system")         // system | en | ru: the app's own words
    var accessBannerHidden by bool("access_banner_hidden", false)  // dismissed the hint about background work and notifications
    // the cl0udly mascot: the "cl0udly" tab in settings
    var mascotOn by bool("mascot_on", true)
    /** The mascot follows the app's own vibration switch. */
    val mascotHaptics: Boolean get() = haptics
    var mascotSensors by bool("mascot_sensors", true)        // shake, tilt, upside down
    var mascotBattery by bool("mascot_battery", true)        // charging and low battery
    var mascotSleepy by bool("mascot_sleepy", true)          // dozes off if left alone for long
    var mascotMorning by bool("mascot_morning", true)
    var mascotSeasonal by bool("mascot_seasonal", true)      // snow, leaves, confetti, sneezes
    var mascotOutfit by str("mascot_outfit", "auto")        // auto, off or a holiday name
    var mascotPersona by bool("mascot_persona", true)       // the agent introduces itself as the cl0udly cloud
    var petCount by str("pet_count", "0")             // how many times the mascot was petted
    var lastMorning by str("last_morning", "")         // the day the mascot already did its morning stretch
    var pongLevel by str("pong_level", "normal")       // easy, normal, hard: how quick the mascot is at ping-pong
    var pongBest by str("pong_best", "0")              // best ping-pong rally with the mascot
    var chessGame by str("chess_game", "")            // the chess game in progress with its settings, as JSON
    var navStack by str("nav_stack", "")               // time|screens: bring the user back where they were
    var teamMode by str("team_mode", "off")             // off | manual | auto
    var teamMembers by str("team_members", "[]")        // JSON: [{name, role, provider, model}]
    var teamPool by str("team_pool", "")                // auto: models, comma-separated, provider/model
    var teamFileLast by str("team_file_last", "")      // the team file as the app last wrote it
    var teamMax by str("team_max", "3")                 // auto: the most helpers allowed
    var teamAlways by str("team_always", "")            // provider/model per line: helpers that never ask first
    var brainStyle by bool("brain_style", true)         // brief replies, every step checked (cl0udly-brain plugin)
    var brainPrune by str("brain_prune", "8000")       // tool output cut to head and tail above this many characters; 0 keeps it
    var updateAuto by bool("update_auto", true)          // check GitHub releases on launch
    var autoResume by bool("auto_resume", false)          // a task cut off by a stopped server continues by itself
    var phoneTools by bool("phone_tools", true)          // "phone" MCP: the agent can act on this phone
    var phoneToken by str("phone_token", "")
    var phoneToolsOff by str("phone_tools_off", "")      // disabled tools, comma-separated
    var liveNotify by bool("live_notify", true)          // notification with work progress and permission buttons
    var busyIds by str("busy_ids", "")                   // sessions that were running at the last known state
    var interruptedIds by str("interrupted_ids", "")     // tasks cut off by a server stop
    var updateCheckedAt by lng("update_checked_at", 0L)
    var updateSkipped by str("update_skipped", "")       // tag of the version the user asked to skip
    var appIcon by str("app_icon", "look_cloud")
    var uiScale by str("ui_scale", "100")             // 90 | 100 | 110 | 120
    var incognitoIds by str("incognito_ids", "")
    var devicesJson by str("devices", "[]")
    var memoryEnabled by bool("memory_enabled", true)
    var memoryCustom by str("memory_custom", "")
    /** Save on its own (true) or only when asked to "remember". */
    var memoryAuto by bool("memory_auto", true)
    /** Sync chats and memory with paired computers on the same network; when it last worked; per-device chat times seen then. */
    var syncHome by bool("sync_home", true)
    var syncLast by lng("sync_last", 0L)
    var syncLedger by str("sync_ledger", "{}")
    /** ask | auto | off: offer facts as "Remember this?" cards, save them on its own, or only when asked. */
    var memorySave by str("memory_save", "")
    val memoryMode get() = memorySave.ifBlank { if (memoryAuto) "ask" else "off" }
    /** Answers to "Remember this?" cards: callID:y|n, newest last. */
    var memoryAnswers by str("memory_answers", "")
    fun memoryAnswer(call: String) = memoryAnswers.split(',').firstOrNull { it.startsWith("$call:") }?.substringAfter(':')
    fun answerMemory(call: String, yes: Boolean) {
        memoryAnswers = (memoryAnswers.split(',').filter { it.isNotBlank() && !it.startsWith("$call:") } + "$call:${if (yes) "y" else "n"}").takeLast(300).joinToString(",")
    }
    /** Intro animation on launch. */
    var introEnabled by bool("intro_enabled", true)
    /** Shelf topics, comma-separated; empty means any. */
    var memoryTopics by str("memory_topics", "")
    var signedIn by str("signed_in", "")          // github | google | email | key | ""
    var loginSeen by bool("login_seen", false)
    var githubLogin by str("github_login", "")           // GitHub sign-in inside the environment (gh holds the token)
    var githubName by str("github_name", "")
    var githubAvatar by str("github_avatar", "")
    var designOffered by bool("design_offered", false)   // the update card offered the new design once
    var seenVersion by str("seen_version", "")         // the version whose "what's new" was shown
    var onboarded by bool("onboarded", false)          // first launch done
    var welcomeOffered by bool("welcome_offered", false) // a phone without a local server was given the welcome once
    var scheduledJson by str("scheduled", "[]")
    var activeDevice by str("active_device", "")

    // Profile
    var userName by str("user_name", "")
    /** Language for speech recognition and read-aloud: "" means the phone's language. */
    var speechLang by str("speech_lang", "")
    /** The reading voice by its engine name; empty picks the most natural one for the language. */
    var ttsVoice by str("tts_voice", "")
    var avatarPath by str("avatar_path", "")

    // Server
    var serverPort by str("server_port", if (app.ocmobile.BuildConfig.DEBUG) "4196" else "4096")
    var keepAwake by bool("keep_awake", true)
    /** OpenCode's undo history (snapshots of the project before each edit); off saves gigabytes, edits can't be undone then. */
    var undoHistory by bool("undo_history", true)
    /** When dev tools and compilers were last installed or updated: "Update" runs at most once a day. */
    var devToolsUpdated by lng("dev_tools_updated", 0L)
    var compilersUpdated by lng("compilers_updated", 0L)
    /** The app version and time the space was last counted (StorageCheck). */
    var storageCheckedVersion by lng("storage_checked_version", 0L)
    var storageCheckedAt by lng("storage_checked_at", 0L)
    var autoStartServer by bool("auto_start", true)
    var noSeccomp by bool("no_seccomp", false)
    var runtimeReady by bool("runtime_ready", false)
    var opencodeVersion by str("opencode_version", "")
    /** OpenCode updates: when GitHub was last asked, the version kept to go back to, a version that failed its test, why, and a note for the user. */
    var ocChecked by lng("oc_checked", 0L)
    var ocPrevVersion by str("oc_prev_version", "")
    /** When the current OpenCode took over; the previous one is deleted a few days after. */
    var ocSwitched by lng("oc_switched", 0L)
    var ocSkip by str("oc_skip", "")
    var ocUpdateError by str("oc_update_error", "")
    var ocNotice by str("oc_notice", "")

    // Model / mode selection
    var providerId by str("model_provider", "")
    var modelId by str("model_id", "")
    var variant by str("model_variant", "")
    /** Each chat remembers its model (ChatModels); off: one model for all chats. */
    var modelPerChat by bool("model_per_chat", true)
    var autoContinue by bool("auto_continue", true)
    /** The model picked last, provider<tab>model<tab>variant: what a new chat starts with. */
    var defaultModel by str("default_model", "")
    var agent by str("agent", "build")
    /** Saved setups (Profiles): name, provider, model, variant, agent, permission mode; tab-separated, one per line. */
    var profiles by str("profiles", "")
    var permissionMode by str("permission_mode", "auto")  // ask | edits | auto
    var currentDir by str("current_dir", "/root/work")
    var pinned by str("pinned", "")
    var memoryOff by str("memory_off", "")               // chats where memory is off while it's on for the rest

    // Subscription limits (in dollars). Default: the published OpenCode Go limits.
    var limit5h by dbl("limit_5h", 12.0)
    var limitWeek by dbl("limit_week", 30.0)
    var limitMonth by dbl("limit_month", 60.0)
    var limitProviders by str("limit_providers", "opencode-go")

    val serverPassword: String
        get() {
            var p = sp.getString("server_password", null)
            if (p == null) {
                val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                val r = SecureRandom()
                p = (1..32).map { chars[r.nextInt(chars.length)] }.joinToString("")
                sp.edit().putString("server_password", p).apply()
            }
            return p
        }

    fun pinnedSet(): Set<String> = pinned.split(',').filter { it.isNotBlank() }.toSet()

    /** Memory is read and written in this chat: on in general and not turned off for it. */
    fun memoryOn(sessionId: String?) = memoryEnabled && (sessionId == null || sessionId !in memoryOff.split(','))
    fun setChatMemory(sessionId: String, on: Boolean) {
        val s = memoryOff.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (on) s.remove(sessionId) else s.add(sessionId)
        memoryOff = s.joinToString(",")
    }
    fun togglePin(id: String) {
        val s = pinnedSet().toMutableSet()
        if (!s.add(id)) s.remove(id)
        pinned = s.joinToString(",")
    }

    /** What you were typing in a chat, kept until you send it or erase it. */
    fun chatModel(sessionId: String): String = sp.getString("chat_model_$sessionId", null).orEmpty()
    fun setChatModel(sessionId: String, k: String) { sp.edit().putString("chat_model_$sessionId", k).apply() }

    fun draft(sessionId: String): String = sp.getString("draft_$sessionId", null).orEmpty()
    fun setDraft(sessionId: String, text: String) {
        sp.edit().apply { if (text.isBlank()) remove("draft_$sessionId") else putString("draft_$sessionId", text) }.apply()
    }

    /** Chapters pinned in a chat, "messageId<tab>title" per line. */
    fun chapters(sessionId: String): String = sp.getString("chapters_$sessionId", null).orEmpty()
    fun setChapters(sessionId: String, text: String) {
        sp.edit().apply { if (text.isBlank()) remove("chapters_$sessionId") else putString("chapters_$sessionId", text) }.apply()
    }

    fun setDir(deviceId: String, dir: String) { sp.edit().putString("dir_$deviceId", dir).apply() }
    fun getDir(deviceId: String): String? = sp.getString("dir_$deviceId", null)

    // Marvy bridge credentials are app-private and never exposed to the Minecraft client.
    var marvyPairCode by str("marvy_pair_code", "")
    var marvyPairExpiresAt by lng("marvy_pair_expires_at", 0L)
    var marvyBearerToken by str("marvy_bearer_token", "")
    var marvySessionId by str("marvy_session_id", "")

    val hasModel get() = providerId.isNotBlank() && modelId.isNotBlank()
}
