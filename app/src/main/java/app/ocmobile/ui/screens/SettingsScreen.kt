package app.ocmobile.ui.screens

import app.ocmobile.ui.theme.screenBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.imePadding
import app.ocmobile.ui.components.tap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.ocmobile.Graph
import app.ocmobile.runtime.RuntimeState
import app.ocmobile.ui.Nav
import app.ocmobile.ui.Route
import app.ocmobile.ui.components.ChoiceRow
import app.ocmobile.ui.components.Chip
import app.ocmobile.ui.components.Ico
import app.ocmobile.ui.components.IconBtn
import app.ocmobile.ui.components.ModelSheet
import app.ocmobile.ui.components.OcSwitch
import app.ocmobile.ui.components.OcTextField
import app.ocmobile.ui.components.OcDialog
import app.ocmobile.ui.components.Pill
import app.ocmobile.ui.components.SectionLabel
import app.ocmobile.ui.components.SettingsGroup
import app.ocmobile.ui.components.SettingsRow
import app.ocmobile.ui.components.TopBar
import app.ocmobile.ui.components.Txt
import app.ocmobile.ui.theme.AppIcons
import app.ocmobile.ui.theme.Ic
import app.ocmobile.ui.theme.Oc

@Composable
fun ChoiceDialog(title: String, options: List<Triple<String, String, ImageVector?>>, selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val c = Oc.c
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(Oc.round(32.dp)).background(c.bg).border(1.dp, c.border, Oc.round(32.dp)).heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            Txt(title, Modifier.padding(start = 24.dp, top = 16.dp, bottom = 10.dp), size = 22.sp)
            options.forEach { (k, l, ic) -> ChoiceRow(l, k == selected, { onSelect(k); onDismiss() }, icon = ic) }
        }
    }
}

@Composable
fun SettingsScreen(nav: Nav, onMenu: () -> Unit) {
    val c = Oc.c
    val prefs = Graph.prefs
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val rt by Graph.runtime.state.collectAsState()
    val providers by Graph.catalog.providers.collectAsState()
    var dialog by remember { mutableStateOf<String?>(null) }
    var modelSheet by remember { mutableStateOf(false) }
    var iconSheet by remember { mutableStateOf(false) }
    var marvyCode by remember { mutableStateOf("") }
    val hasGo = providers.any { it.id == "opencode-go" }
    val modelLabel = Graph.catalog.selectedLabel()
    val serverText = when (rt) {
        is RuntimeState.Running -> "Running, OpenCode ${(rt as RuntimeState.Running).version}"
        is RuntimeState.Starting -> "Starting…"
        is RuntimeState.Crashed -> "Crashed"
        else -> "Stopped"
    }

    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen1")) {
        TopBar("Settings", left = { app.ocmobile.ui.components.MenuBtn(onMenu) }, right = { IconBtn(Ic.Info, { nav.push(Route.About) }) }, serif = true)
        Column(Modifier.weight(1f).verticalScroll(app.ocmobile.ui.components.rememberKeptScroll("SettingsScreen")).navigationBarsPadding().padding(bottom = 32.dp)) {
            // Account card (in Messenger, a profile like in Telegram)
            if (Oc.look.id == "messenger") Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(96.dp) { nav.push(Route.Profile) }
                Spacer(Modifier.height(12.dp))
                Txt(prefs.userName.ifBlank { "OpenCode" }, size = 22.sp, weight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Txt(if (hasGo) "OpenCode Go" else "free models", size = 14.sp, color = c.link, modifier = Modifier.padding(top = 2.dp))
            } else Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(Oc.round(22.dp)).border(1.dp, c.border, Oc.round(22.dp))
                    .clickable { nav.push(if (prefs.signedIn.isBlank()) Route.Login else Route.Providers) }.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // the photo opens Profile, where it can be changed
                app.ocmobile.ui.screens.Avatar(48.dp) { nav.push(Route.Profile) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Txt(prefs.userName.ifBlank { "OpenCode" }, size = 19.sp)
                    Txt(
                        when (prefs.signedIn) { "github" -> "Signed in with GitHub"; "google" -> "Signed in with Google"; "email" -> "Signed in with email"; "key" -> "Using an API key"; else -> "Not signed in" },
                        size = 14.sp, color = c.textDim, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box(Modifier.clip(Oc.pill).background(c.text).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Txt(if (hasGo) "Go" else "Free", size = 14.sp, color = c.bg)
                }
                Spacer(Modifier.width(10.dp)); Ico(Ic.ChevronRight, tint = c.textDim, size = 22.dp)
            }
            if (prefs.signedIn.isBlank()) {
                Column(Modifier.padding(16.dp).fillMaxWidth().clip(Oc.round(22.dp)).border(1.dp, c.border, Oc.round(22.dp)).padding(24.dp)) {
                    Txt("Sign in for more", size = 21.sp)
                    Txt("Free models share a limit per internet connection. Sign in with GitHub or Google for a free allowance of your own.", size = 17.sp, color = c.textDim, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                    Pill("Sign in", { nav.push(Route.Login) })
                }
            } else if (!hasGo) {
                Column(Modifier.padding(16.dp).fillMaxWidth().clip(Oc.round(22.dp)).border(1.dp, c.border, Oc.round(22.dp)).padding(24.dp)) {
                    Txt("Want more models?", size = 21.sp)
                    Txt("Connect OpenCode Go, Zen or any other provider to unlock stronger models.", size = 17.sp, color = c.textDim, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                    Pill("Connect", { nav.push(Route.Providers) })
                }
            }

            // Like in Claude: three short groups, the rest on nested screens. Fonts, sizes, the side menu,
            // winter and the mascot's habits live under Appearance.
            app.ocmobile.ui.components.SectionLabel("Account")
            SettingsGroup {
                SettingsRow("Profile", icon = Ic.User, onClick = { nav.push(Route.Profile) })
                SettingsRow("Usage", subtitle = "Limits and billing", icon = Ic.Chart, onClick = { nav.push(Route.Usage) })
                SettingsRow("GitHub", subtitle = if (app.ocmobile.data.GitHub.signedIn) "@" + prefs.githubLogin else "Let OpenCode work with your repos", icon = Ic.GitHub, onClick = { nav.push(Route.GitHub) })
            }
            app.ocmobile.ui.components.SectionLabel("App")
            SettingsGroup {
                SettingsRow("Capabilities", subtitle = listOfNotNull("Memory".takeIf { prefs.memoryEnabled }, modelLabel.takeIf { it.isNotBlank() }).joinToString(", "), icon = Ic.Sliders, onClick = { nav.push(Route.Capabilities) })
                SettingsRow("Permissions", subtitle = mapOf("ask" to "Ask", "edits" to "Auto-edit", "auto" to "Auto")[prefs.permissionMode], icon = Ic.Shield, onClick = { nav.push(Route.PermissionsCfg) })
                SettingsRow("Phone tools", subtitle = if (prefs.phoneTools) "OpenCode can act on this phone" else "Off", icon = Ic.Phone, onClick = { nav.push(Route.PhoneTools) })
                SettingsRow("Connectors", subtitle = "MCP servers", icon = Ic.Puzzle, onClick = { nav.push(Route.Connectors) })
                SettingsRow("Minecraft · Marvy", subtitle = if (prefs.marvyBearerToken.isNotBlank()) "Paired · loopback only" else "Pair your Minecraft companion", icon = Ic.Bot, onClick = { marvyCode = Graph.marvyBridge.issuePairCode(); dialog = "marvyPair" })
                SettingsRow("OpenCode", subtitle = serverText, icon = Ic.Terminal, onClick = { nav.push(Route.OcSettings) })
                // the language opens in its own small window: three choices, the current one ticked
                var lang by remember { mutableStateOf(prefs.language) }
                var langOpen by remember { mutableStateOf(false) }
                val langName = mapOf("system" to "System", "en" to "English", "ru" to "Русский", "pt" to "Português (Brasil)", "id" to "Bahasa Indonesia")
                SettingsRow("Language", icon = Ic.Globe, trailing = { Txt(langName[lang] ?: "System", size = 16.sp, color = c.textDim) }, chevron = true, onClick = { langOpen = true })
                if (langOpen) app.ocmobile.ui.components.PickerFrame("Language", { langOpen = false }, skipHalf = false) {
                    langName.forEach { (id, name) ->
                        app.ocmobile.ui.components.PickRow(name, { lang = id; prefs.language = id; app.ocmobile.data.I18n.lang = id; langOpen = false },
                            selected = lang == id, subtitle = if (id == "system") "Follows the phone's language" else null)
                    }
                    Txt("Language of the app's own words. The agent answers in the language you write to it.", Modifier.padding(horizontal = 24.dp, vertical = 16.dp), size = 14.sp, color = c.textDim, lineHeight = 20.sp)
                }
                SettingsRow("Notifications", subtitle = if (prefs.liveNotify) "With progress on the lock screen" else null, icon = Ic.Bell, onClick = { dialog = "notify" })
                SettingsRow("Vibration", subtitle = "Taps, sending, the mascot", icon = Ic.Phone, trailing = { var vib by remember { mutableStateOf(prefs.haptics) }; OcSwitch(vib) { vib = it; prefs.haptics = it } })
                SettingsRow("Voice", subtitle = app.ocmobile.data.Speech.label(), icon = Ic.Waveform, onClick = { dialog = "ttsVoice" })
            }
            app.ocmobile.ui.components.SectionLabel("Appearance")
            SettingsGroup {
                ColorModeCards()
                SettingsRow("Appearance", subtitle = "Interface, fonts, side menu, winter, the cloud", icon = Ic.Palette, onClick = { nav.push(Route.Appearance) })
                SettingsRow("App icon", subtitle = AppIcons.all.firstOrNull { it.id == AppIcons.current(prefs.appIcon) }?.label, icon = Ic.Image, onClick = { iconSheet = true })
            }
            Spacer(Modifier.height(16.dp))
            SettingsGroup {
                SettingsRow("Report a bug", subtitle = "Opens an issue on GitHub with the details filled in", icon = Ic.Warning, onClick = { dialog = "bug" })
            }
            if (prefs.signedIn.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                SettingsGroup {
                    SettingsRow("Log out", icon = Ic.External, titleColor = c.danger, onClick = {
                        scope.launch {
                            for (pid in listOf("opencode", "opencode-go", "github-copilot", "google", "groq", "openrouter")) runCatching { Graph.api.removeAuth(pid) }
                            runCatching { Graph.api.disposeAll() }
                            app.ocmobile.data.Vault.forgetAccount()
                            prefs.signedIn = ""; runCatching { Graph.catalog.refresh() }
                        }
                    })
                }
            }
            // as after a fresh install: settings, chats on this phone, memory, keys and the environment all go,
            // and the welcome comes again
            Spacer(Modifier.height(16.dp))
            SettingsGroup {
                SettingsRow("Full reset", subtitle = "Erases everything and starts over, as after installing", icon = Ic.Trash, titleColor = c.danger, onClick = { dialog = "wipe" })
            }
        }
    }

    if (dialog == "wipe") OcDialog("Erase everything?", { dialog = null }, confirmText = "Erase", danger = true, onConfirm = {
        val am = ctx.getSystemService(android.app.ActivityManager::class.java)
        if (am?.clearApplicationUserData() != true) Graph.chats.toasts.tryEmit("Couldn't erase")
    }) {
        Txt("Settings, chats kept on this phone, memory, keys and the OpenCode environment are deleted. The app closes and opens like the first time. This can't be undone.", size = 15.sp, color = c.textDim, lineHeight = 21.sp)
    }

    if (dialog == "bug") BugDialog { dialog = null }
    if (dialog == "marvyPair") OcDialog("Pair Minecraft with Marvy", { dialog = null }, confirmText = "Done", onConfirm = { dialog = null }) {
        Column {
            Txt("Enter this one-time code in the Marvy section of your Minecraft Mod Menu. It expires in 2 minutes.", size = 15.sp, color = c.textDim, lineHeight = 21.sp)
            Txt(marvyCode, Modifier.padding(vertical = 18.dp).fillMaxWidth(), size = 30.sp, weight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                app.ocmobile.ui.components.SmallButton("Copy code", {
                    ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("Marvy pairing code", marvyCode))
                    Graph.chats.toasts.tryEmit("Pairing code copied")
                }, filled = true)
                app.ocmobile.ui.components.SmallButton("Revoke pairing", {
                    Graph.marvyBridge.revokePairing(); marvyCode = ""; dialog = null
                }, danger = true)
            }
            Txt("Bridge: 127.0.0.1:${app.ocmobile.marvy.MarvyBridge.PORT} · No API keys are shared.", Modifier.padding(top = 14.dp), size = 13.sp, color = c.textDim)
        }
    }
    if (dialog == "ttsVoice") VoicePickerDialog(onLanguage = { dialog = "voice" }) { dialog = null }
    when (dialog) {
        "voice" -> ChoiceDialog("Speech language", app.ocmobile.data.Speech.languages.map { Triple(it.first, it.second, null) }, prefs.speechLang, { prefs.speechLang = it }) { dialog = "ttsVoice" }
        "notify" -> OcDialog("Notifications", { dialog = null }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Txt("Progress on lock screen", size = 16.sp, color = c.text)
                        Txt("What the agent is doing, with Allow and Deny buttons", size = 14.sp, color = c.textDim)
                    }
                    Spacer(Modifier.width(12.dp))
                    var live by remember { mutableStateOf(prefs.liveNotify) }
                    OcSwitch(live) { live = it; prefs.liveNotify = it }
                }
                Spacer(Modifier.height(14.dp))
                app.ocmobile.ui.components.SmallButton("System settings", {
                    ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                })
            }
        }
    }
    if (modelSheet) ModelSheet { modelSheet = false }
    if (iconSheet) IconPickerSheet { iconSheet = false }
}

/** "Capabilities": model, memory, agents, skills, what Claude keeps in the section of the same name. */
@Composable
fun CapabilitiesScreen(nav: Nav) {
    val c = Oc.c
    val prefs = Graph.prefs
    var modelSheet by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen2")) {
        TopBar("Capabilities", left = { IconBtn(Ic.Back, { nav.pop() }) }, serif = true)
        Column(Modifier.weight(1f).verticalScroll(app.ocmobile.ui.components.rememberKeptScroll("CapabilitiesScreen")).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Model", subtitle = Graph.catalog.selectedLabel(), icon = Ic.Cpu, onClick = { modelSheet = true })
                SettingsRow("Models & small model", icon = Ic.Sparkle, onClick = { nav.push(Route.Models) })
            }
            Spacer(Modifier.height(16.dp))
            SettingsGroup {
                SettingsRow("Memory", subtitle = if (prefs.memoryEnabled) "${app.ocmobile.data.Memory.shelves().size} shelves" else "Off", icon = Ic.Scroll, onClick = { nav.push(Route.Memory) })
                SettingsRow("Custom instructions", subtitle = app.ocmobile.data.Instructions.active()?.name ?: app.ocmobile.data.I18n.t("Off"), icon = Ic.Edit, onClick = { nav.push(Route.Instructions) })
                SettingsRow("Agents", subtitle = prefs.agent.replaceFirstChar { it.uppercase() }, icon = Ic.Bot, onClick = { nav.push(Route.Agents) })
                SettingsRow("Team", subtitle = when (prefs.teamMode) { "manual" -> "Your team, ${app.ocmobile.data.Team.members.size} helpers"; "auto" -> "Automatic, up to ${app.ocmobile.data.Team.max} helpers"; else -> "Off" }, icon = Ic.Users, onClick = { nav.push(Route.Team) })
                SettingsRow("Mega search", subtitle = if (prefs.megaEnabled) "Beta, in the model menu" else "Beta, off", icon = Ic.Globe, onClick = { nav.push(Route.MegaSettings) })
                SettingsRow("Skills", subtitle = "${app.ocmobile.data.Skills.local().size} skills, type / in a chat", icon = Ic.Scroll, onClick = { nav.push(Route.Skills) })
            }
            // cl0udly: the empty space under the list gets a small cloud with a hint
            if (Oc.look.id == "cloud") Column(Modifier.fillMaxWidth().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                app.ocmobile.ui.components.MiniCloudIcon(56.dp)
                Spacer(Modifier.height(14.dp))
                Txt("Start with Model: the rest can wait.", size = 15.sp, color = c.textDim)
            }
        }
    }
    if (modelSheet) ModelSheet { modelSheet = false }
}

/**
 * Custom instructions, like "personal preferences" in Claude, in named sets: the user's own words that go to the
 * model with every message. One set is active; a switch turns them all off. What a set says is the user's choice
 * and responsibility, and the screen says so; the model and its provider still decide what they answer.
 */
@Composable
fun InstructionsScreen(nav: Nav) {
    val c = Oc.c
    val prefs = Graph.prefs
    val I = app.ocmobile.data.Instructions
    var sets by remember { mutableStateOf(I.sets()) }
    var active by remember { mutableStateOf(prefs.activeInstructions) }
    var on by remember { mutableStateOf(prefs.instructionsOn) }
    var instead by remember { mutableStateOf(prefs.instructionsReplacePersona) }
    var deleting by remember { mutableStateOf<String?>(null) }
    // the open set's text lives here so a file or the clipboard can be added to what is on screen
    var editText by remember { mutableStateOf<Pair<String, String>?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    fun reload() { sets = I.sets(); active = prefs.activeInstructions }
    fun pick(id: String) { prefs.activeInstructions = id; active = id; editText = null }
    fun setText(id: String, t: String) { I.upsert((I.sets().firstOrNull { it.id == id } ?: return).copy(text = t)); editText = id to t; sets = I.sets() }
    // .md, .txt or any text file: a new set named after the file, or (adding) the file's text under the open set's
    var adding by remember { mutableStateOf(false) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes().take(400_000).toByteArray(), Charsets.UTF_8) } }.getOrNull() ?: return@forEach
            val name = app.ocmobile.data.Attachments.describe(ctx, uri).name.substringBeforeLast('.').ifBlank { app.ocmobile.data.I18n.t("Set") }
            if (adding && active.isNotEmpty()) {
                val cur = I.sets().firstOrNull { it.id == active }?.text.orEmpty()
                setText(active, if (cur.isBlank()) text.trim() else cur.trimEnd() + "\n\n" + text.trim())
            } else {
                val n = app.ocmobile.data.Instructions.Set(I.newId(), name, text.trim())
                I.upsert(n); pick(n.id)
            }
        }
        reload()
    }
    Column(Modifier.fillMaxSize().screenBackdrop("InstructionsScreen").imePadding()) {
        TopBar("Custom instructions", left = { IconBtn(Ic.Back, { nav.pop() }) }, serif = true)
        Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Use custom instructions", subtitle = "Sent to the model with every message, in every chat", icon = Ic.Edit, trailing = { OcSwitch(on) { on = it; prefs.instructionsOn = it } })
                SettingsRow("Instead of cl0udly's character", subtitle = "Only your set goes to the model, without the cloud's own personality", icon = Ic.Cloud, trailing = { OcSwitch(instead) { instead = it; prefs.instructionsReplacePersona = it } })
            }
            Txt(
                "You decide what goes here and you are responsible for it. The model and its provider still decide what they answer.",
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp), size = 13.sp, color = c.textDim, lineHeight = 19.sp,
            )
            SectionLabel("Sets")
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sets.forEach { s ->
                    val sel = s.id == active
                    val shape = Oc.round(18.dp)
                    Column(
                        Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, if (sel) c.text.copy(alpha = 0.5f) else c.border, shape)
                            .then(if (sel) Modifier else Modifier.tap(scale = 0.99f) { pick(s.id) }).padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioDot(sel)
                            Spacer(Modifier.width(12.dp))
                            if (sel) {
                                var name by remember(s.id) { mutableStateOf(s.name) }
                                androidx.compose.foundation.text.BasicTextField(
                                    name, { name = it; I.upsert(s.copy(name = it, text = I.sets().firstOrNull { x -> x.id == s.id }?.text ?: s.text)) },
                                    Modifier.weight(1f), singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = Oc.body),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.text),
                                )
                                Txt("Delete", Modifier.clip(Oc.pill).tap { deleting = s.id }.padding(horizontal = 8.dp, vertical = 4.dp), size = 14.sp, color = c.textDim)
                            } else Column(Modifier.weight(1f)) {
                                Txt(s.name, size = 16.sp, weight = FontWeight.Medium, maxLines = 1, raw = true)
                                Txt(s.text.ifBlank { "Empty" }, size = 13.sp, color = c.textDim, maxLines = 2, raw = s.text.isNotBlank())
                            }
                        }
                        if (sel) {
                            Spacer(Modifier.height(12.dp))
                            val text = editText?.takeIf { it.first == s.id }?.second ?: s.text
                            app.ocmobile.ui.components.OcTextField(
                                text, { setText(s.id, it) },
                                placeholder = "Paste a prompt or write your own. For example: answer briefly, in Russian, explain code step by step", singleLine = false, minLines = 8,
                            )
                            // how big it is: every message carries it, so a long set costs tokens each time
                            Txt(
                                "${text.length} " + app.ocmobile.data.I18n.t("characters") + ", ~${(text.length + 3) / 4} " + app.ocmobile.data.I18n.t("tokens with every message"),
                                Modifier.padding(top = 6.dp, start = 4.dp), size = 12.sp, color = c.textDim, raw = true,
                            )
                            Row(Modifier.padding(top = 8.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                app.ocmobile.ui.components.SmallButton("Paste", {
                                    val t = clip.getText()?.text.orEmpty()
                                    if (t.isNotBlank()) setText(s.id, if (text.isBlank()) t.trim() else text.trimEnd() + "\n\n" + t.trim())
                                })
                                app.ocmobile.ui.components.SmallButton("Add from file", { adding = true; picker.launch(arrayOf("text/*", "application/octet-stream")) })
                                app.ocmobile.ui.components.SmallButton("Copy set", {
                                    val n = s.copy(id = I.newId(), name = s.name + " 2", text = text)
                                    I.upsert(n); pick(n.id); reload()
                                })
                                app.ocmobile.ui.components.SmallButton("Share as .md", {
                                    runCatching {
                                        val f = java.io.File(ctx.cacheDir, "view/instructions").apply { mkdirs() }.let { java.io.File(it, s.name.replace(Regex("[/\\\\:*?\"<>|]"), "_").ifBlank { "instructions" } + ".md") }
                                        f.writeText(text)
                                        app.ocmobile.ui.components.OutFiles.share(ctx, f)
                                    }
                                })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Txt(
                        "+ New set", Modifier.clip(Oc.pill).tap {
                            val n = app.ocmobile.data.Instructions.Set(I.newId(), app.ocmobile.data.I18n.t("Set") + " ${sets.size + 1}", "")
                            I.upsert(n); pick(n.id); reload()
                        }.padding(vertical = 8.dp, horizontal = 4.dp),
                        size = 15.sp, color = c.link, weight = FontWeight.Medium,
                    )
                    // a prompt saved as a file (.md, .txt): each file becomes a set named after it
                    Txt(
                        "Import .md or .txt", Modifier.clip(Oc.pill).tap { adding = false; picker.launch(arrayOf("text/*", "application/octet-stream")) }.padding(vertical = 8.dp, horizontal = 4.dp),
                        size = 15.sp, color = c.link, weight = FontWeight.Medium,
                    )
                }
                if (sets.isNotEmpty() && active.isNotEmpty()) Txt(
                    "Use no set", Modifier.clip(Oc.pill).tap { pick("") }.padding(vertical = 4.dp, horizontal = 4.dp), size = 14.sp, color = c.textDim,
                )
            }
        }
    }
    deleting?.let { id ->
        OcDialog("Delete this set?", { deleting = null }, "Delete", { I.remove(id); deleting = null; reload() }, danger = true) {
            Txt("Its text is gone for good.", size = 16.sp, color = c.textDim)
        }
    }
}

/** A round choice mark: a ring, filled in the middle when chosen. */
@Composable
private fun RadioDot(on: Boolean) {
    val c = Oc.c
    Box(Modifier.size(20.dp).clip(androidx.compose.foundation.shape.CircleShape).border(1.5.dp, if (on) c.text else c.textDim.copy(alpha = 0.6f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
        if (on) Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.text))
    }
}

/** "OpenCode": the server on the phone, providers, config, like the Claude Code section in Claude. */
@Composable
fun OcSettingsScreen(nav: Nav) {
    val c = Oc.c
    val rt by Graph.runtime.state.collectAsState()
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen3")) {
        TopBar("OpenCode", left = { IconBtn(Ic.Back, { nav.pop() }) }, serif = true)
        Column(Modifier.weight(1f).verticalScroll(app.ocmobile.ui.components.rememberKeptScroll("OcSettingsScreen")).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                SettingsRow("Providers", subtitle = "Sign-ins, API keys, your own server (Ollama, vLLM)", icon = Ic.Key, onClick = { nav.push(Route.Providers) })
                SettingsRow("Local server", subtitle = when (rt) {
                    is RuntimeState.Running -> "Running, OpenCode ${(rt as RuntimeState.Running).version}"
                    is RuntimeState.Starting -> "Starting…"; is RuntimeState.Crashed -> "Restarting…"; else -> "Stopped"
                }, icon = Ic.Server, onClick = { nav.push(Route.Server) })
                SettingsRow("Config (opencode.json)", icon = Ic.Code, onClick = { nav.push(Route.ConfigEditor) })
                SettingsRow("Backup & move", subtitle = "Everything in one file", icon = Ic.Archive, onClick = { nav.push(Route.Backup) })
            }
        }
    }
}

/** "Appearance": everything that is only taste, out of the way of the main settings, like Claude's own page. */
@Composable
fun AppearanceScreen(nav: Nav) {
    val c = Oc.c
    val prefs = Graph.prefs
    var dialog by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().screenBackdrop("SettingsScreen4")) {
        TopBar("Appearance", left = { IconBtn(Ic.Back, { nav.pop() }) }, serif = true)
        Column(Modifier.weight(1f).verticalScroll(app.ocmobile.ui.components.rememberKeptScroll("AppearanceScreen")).navigationBarsPadding().padding(bottom = 32.dp)) {
            SettingsGroup {
                ColorModeCards()
                SettingsRow("Interface", subtitle = app.ocmobile.ui.theme.Looks.of(prefs.edition).title, icon = Ic.Palette, onClick = { nav.push(Route.Edition) })
                if (prefs.colorMode != "light") SettingsRow("AMOLED black", subtitle = "Pure black in the dark theme", icon = Ic.Moon, trailing = { OcSwitch(prefs.amoled) { prefs.amoled = it } })
                SettingsRow(
                    "Accent color", subtitle = app.ocmobile.ui.theme.ACCENTS.firstOrNull { it.first == prefs.accentColor }?.second ?: "Default",
                    icon = Ic.Palette, onClick = { dialog = "accent" },
                    trailing = { Box(Modifier.size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.accent)) },
                )
            }
            app.ocmobile.ui.components.SectionLabel("Text")
            SettingsGroup {
                SettingsRow("Font", subtitle = if (prefs.fontStyle == "default") "Default (serif replies)" else "System", icon = Ic.FontSize, onClick = { dialog = "font" })
                SettingsRow("Text size", subtitle = TEXT_SIZES.firstOrNull { it.first == prefs.textSize }?.second ?: "Medium", icon = Ic.File, onClick = { dialog = "size" })
                SettingsRow("Display size", subtitle = when (prefs.uiScale) { "90" -> "Compact"; "110" -> "Large"; "120" -> "Extra large"; else -> "Default" }, icon = Ic.Expand, onClick = { dialog = "scale" })
            }
            app.ocmobile.ui.components.SectionLabel("Replies")
            SettingsGroup {
                SettingsRow("Reply font", subtitle = mapOf("sans" to "Sans", "serif" to "Serif", "mono" to "Monospace")[prefs.replyFont] ?: "The look's own", icon = Ic.FontSize, onClick = { dialog = "replyFont" })
                SettingsRow("Line spacing", subtitle = mapOf("tight" to "Tight", "loose" to "Loose")[prefs.lineSpacing] ?: "Normal", icon = Ic.Menu, onClick = { dialog = "lines" })
                SettingsRow("Space between messages", subtitle = mapOf("compact" to "Compact", "roomy" to "Roomy")[prefs.chatDensity] ?: "Normal", icon = Ic.Expand, onClick = { dialog = "density" })
            }
            app.ocmobile.ui.components.SectionLabel("Code")
            SettingsGroup {
                SettingsRow("Code font", subtitle = if (prefs.codeFont == "mono") "Monospace" else "System", icon = Ic.Terminal, onClick = { dialog = "code" })
                SettingsRow("Code text size", subtitle = CODE_SIZES.first { it.first == prefs.codeSize }.second, icon = Ic.FontSize, onClick = { dialog = "codeSize" })
                SettingsRow("Wrap long lines", icon = Ic.Diff, trailing = { OcSwitch(prefs.wrapLines) { prefs.wrapLines = it } })
                SettingsRow("+ and − in changes", icon = Ic.Diff, trailing = { OcSwitch(prefs.diffSigns) { prefs.diffSigns = it } })
            }
            app.ocmobile.ui.components.SectionLabel("More")
            SettingsGroup {
                SettingsRow("Side menu and layout", subtitle = "Sections, tabs, chat groups, the + menu", icon = Ic.Menu, chevron = true, onClick = { nav.push(Route.Layout) })
                SettingsRow("Winter", subtitle = if (prefs.winter) "Snow, frost and the New Year, 1 December to 15 January" else "Off", icon = Ic.Sparkle, chevron = true, onClick = { nav.push(Route.Winter) })
                SettingsRow("cl0udly", subtitle = "How the cloud reacts, outfits", icon = Ic.Cloud, chevron = true, onClick = { nav.push(Route.MascotSettings) })
            }
        }
    }
    when (dialog) {
        "accent" -> ChoiceDialog("Accent color", app.ocmobile.ui.theme.ACCENTS.map { (hex, name) -> Triple(hex, name, null) }, prefs.accentColor, { prefs.accentColor = it }) { dialog = null }
        "font" -> ChoiceDialog("Font", listOf(Triple("default", "Default (serif replies)", null), Triple("system", "System", Ic.Phone)), prefs.fontStyle, { prefs.fontStyle = it }) { dialog = null }
        "size" -> ChoiceDialog("Text size", TEXT_SIZES, prefs.textSize, { prefs.textSize = it }) { dialog = null }
        "scale" -> ChoiceDialog("Display size", listOf(Triple("90", "Compact", null), Triple("100", "Default", null), Triple("110", "Large", null), Triple("120", "Extra large", null)), prefs.uiScale, { prefs.uiScale = it }) { dialog = null }
        "replyFont" -> ChoiceDialog("Reply font", listOf(Triple("", "The look's own", null), Triple("sans", "Sans", null), Triple("serif", "Serif", null), Triple("mono", "Monospace", null)), prefs.replyFont, { prefs.replyFont = it }) { dialog = null }
        "lines" -> ChoiceDialog("Line spacing", listOf(Triple("tight", "Tight", null), Triple("", "Normal", null), Triple("loose", "Loose", null)), prefs.lineSpacing, { prefs.lineSpacing = it }) { dialog = null }
        "density" -> ChoiceDialog("Space between messages", listOf(Triple("compact", "Compact", null), Triple("", "Normal", null), Triple("roomy", "Roomy", null)), prefs.chatDensity, { prefs.chatDensity = it }) { dialog = null }
        "code" -> ChoiceDialog("Code font", listOf(Triple("mono", "Monospace", null), Triple("system", "System", null)), prefs.codeFont, { prefs.codeFont = it }) { dialog = null }
        "codeSize" -> ChoiceDialog("Code text size", CODE_SIZES.map { Triple(it.first, it.second, null) }, prefs.codeSize, { prefs.codeSize = it }) { dialog = null }
    }
}

/** What happened: a couple of lines and, optionally, the tail of the server log; then GitHub opens. */
@Composable
private fun BugDialog(onDismiss: () -> Unit) {
    val c = Oc.c
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var what by remember { mutableStateOf("") }
    var withLog by remember { mutableStateOf(true) }
    OcDialog("Report a bug", onDismiss, confirmText = "Open GitHub", onConfirm = {
        app.ocmobile.data.BugReport.open(ctx, "Bug: " + what.trim().lineSequence().firstOrNull().orEmpty().take(70), what, withLog) // i18n-ignore
        onDismiss()
    }) {
        Column {
            Txt("What did you do, and what went wrong?", size = 15.sp, color = c.textDim)
            Spacer(Modifier.height(10.dp))
            OcTextField(what, { what = it }, Modifier.fillMaxWidth(), placeholder = "The chat froze after…", singleLine = false, minLines = 3)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt("Attach server log", size = 15.sp)
                    Txt("Last lines, passwords and keys removed", size = 13.sp, color = c.textDim)
                }
                OcSwitch(withLog) { withLog = it }
            }
            Spacer(Modifier.height(8.dp))
            Txt("You'll see everything on GitHub before you send it. Needs a GitHub account.", size = 13.sp, color = c.textDim, lineHeight = 18.sp)
        }
    }
}

/** The reading voices installed for the speech language: tap one to hear it, the tick marks the one in use. */
@Composable
private fun VoicePickerDialog(onLanguage: () -> Unit, onDismiss: () -> Unit) {
    val c = Oc.c
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = Graph.prefs
    var tts by remember { mutableStateOf<android.speech.tts.TextToSpeech?>(null) }
    var voices by remember { mutableStateOf<List<android.speech.tts.Voice>>(emptyList()) }
    var picked by remember { mutableStateOf(prefs.ttsVoice) }
    val sample = if (app.ocmobile.data.Speech.tag().startsWith("ru")) "Привет! Так я буду читать ответы вслух." else "Hi! This is how I'll read replies aloud."
    androidx.compose.runtime.DisposableEffect(Unit) {
        var t: android.speech.tts.TextToSpeech? = null
        t = android.speech.tts.TextToSpeech(ctx.applicationContext) { st ->
            if (st == android.speech.tts.TextToSpeech.SUCCESS) { tts = t; voices = app.ocmobile.data.Speech.voicesFor(t!!, app.ocmobile.data.Speech.ttsLocale(sample)) }
        }
        onDispose { t?.stop(); t?.shutdown() }
    }
    fun quality(v: android.speech.tts.Voice) = app.ocmobile.data.I18n.t(when {
        v.quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH -> "Natural"
        v.quality >= android.speech.tts.Voice.QUALITY_HIGH -> "Clear"
        else -> "Basic"
    }) + if (v.isNetworkConnectionRequired) ", " + app.ocmobile.data.I18n.t("online") else ""
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(Oc.round(32.dp)).background(c.bg).border(1.dp, c.border, Oc.round(32.dp)).heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            Txt("Voice", Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp), size = 22.sp)
            SettingsRow("Speech language", subtitle = app.ocmobile.data.Speech.label(), icon = Ic.Mic, onClick = onLanguage)
            Txt("Reading voice", Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp), size = 17.sp)
            Txt("Tap a voice to hear it.", Modifier.padding(start = 24.dp, bottom = 10.dp), size = 14.sp, color = c.textDim)
            ChoiceRow("The most natural one", picked.isBlank(), { picked = ""; prefs.ttsVoice = ""; tts?.let { app.ocmobile.data.Speech.applyVoice(it, sample); it.speak(sample, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "try") } })
            if (tts != null && voices.isEmpty()) Txt("No voices for this language. Install them in Android settings → Text-to-speech.", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), size = 14.sp, color = c.textDim)
            // the most natural voice and two more of the same language, not every voice the phone has
            voices.drop(1).take(2).forEachIndexed { i, v ->
                ChoiceRow("Voice ${i + 2}", picked == v.name, subtitle = quality(v), onClick = {
                    picked = v.name; prefs.ttsVoice = v.name
                    tts?.let { it.voice = v; it.setPitch(1f); it.speak(sample, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "try") }
                })
            }
        }
    }
}

/** Color mode as three small pictures of the app: light, dark and half of each for "system". */
@Composable
private fun ColorModeCards() {
    val c = Oc.c
    val prefs = Graph.prefs
    // the row's own background: in a group the gaps between rows are the line color, and this row is not a band apart
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (k, l) ->
            val on = prefs.colorMode == k
            Column(Modifier.weight(1f), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                val shape = Oc.round(14.dp)
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().height(64.dp).clip(shape)
                        .border(if (on) 2.dp else 1.dp, if (on) c.text else c.border, shape)
                        .clickable { prefs.colorMode = k },
                ) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val light = androidx.compose.ui.graphics.Color(0xFFF6F5F2); val dark = androidx.compose.ui.graphics.Color(0xFF1B1B1D)
                        when (k) {
                            "light" -> drawRect(light)
                            "dark" -> drawRect(dark)
                            else -> {
                                drawRect(light)
                                val p = androidx.compose.ui.graphics.Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                                drawPath(p, dark)
                            }
                        }
                        // two lines of "text" and the input with its button
                        val ink = if (k == "light") androidx.compose.ui.graphics.Color(0x55000000) else androidx.compose.ui.graphics.Color(0x66FFFFFF)
                        val u = size.width / 10
                        drawRoundRect(ink, androidx.compose.ui.geometry.Offset(u, size.height * 0.2f), androidx.compose.ui.geometry.Size(u * 5, 3.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2f))
                        drawRoundRect(ink, androidx.compose.ui.geometry.Offset(u, size.height * 0.33f), androidx.compose.ui.geometry.Size(u * 3.5f, 3.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2f))
                        drawRoundRect(ink, androidx.compose.ui.geometry.Offset(u, size.height * 0.62f), androidx.compose.ui.geometry.Size(u * 8, size.height * 0.22f), androidx.compose.ui.geometry.CornerRadius(8f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                        drawCircle(c.accent, size.height * 0.06f, androidx.compose.ui.geometry.Offset(u * 8.2f, size.height * 0.73f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Txt(l, size = 14.sp, color = if (on) c.text else c.textDim)
            }
        }
    }
}

/** The app's text size, the chat included: three steps were too few to read from arm's length or fit more in. */
private val TEXT_SIZES = listOf(
    Triple("smaller", "Smaller", null), Triple("small", "Small", null), Triple("medium", "Medium", null),
    Triple("large", "Large", null), Triple("larger", "Larger", null), Triple("largest", "Largest", null),
)
