package com.glucoguard.shared

enum class Language(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    IRISH("ga", "Gaeilge");

    val strings: Strings get() = if (this == IRISH) Irish else English

    companion object {
        fun fromCode(code: String?): Language = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

/**
 * Every piece of text both apps show, in one place. Each language must provide
 * all of it, so the compiler catches a missing translation.
 */
abstract class Strings {
    // Glucose levels and trends
    abstract fun status(s: GlucoseStatus): String
    abstract fun trend(t: Trend): String
    abstract fun scenario(s: Scenario): String

    // Advice: (title, message)
    abstract val adviceUrgentLow: Pair<String, String>
    abstract val adviceLow: Pair<String, String>
    abstract val adviceDropping: Pair<String, String>
    abstract val adviceSnackFirst: Pair<String, String>
    abstract val adviceWalk: Pair<String, String>
    abstract val adviceHigh: Pair<String, String>
    abstract val adviceVeryHigh: Pair<String, String>
    abstract val disclaimer: String

    // Tabs and common
    abstract val tabToday: String
    abstract val tabMedicines: String
    abstract val tabDiet: String
    abstract val tabFamily: String
    abstract val tabMap: String
    abstract val add: String
    abstract val cancel: String
    abstract val remove: String
    abstract val language: String

    // Today screen
    abstract val sugarNow: String
    abstract val waitingForSensor: String
    abstract val last4Hours: String
    abstract val targetBand: String
    abstract val demoTitle: String
    abstract val demoSubtitle: String
    abstract val activitySafe: String
    abstract val activityRest: String

    // Medicines
    abstract val todaysMedicines: String
    abstract val taken: String
    abstract val takenToday: String
    abstract val remind: String
    abstract val medsFootnote: String
    abstract val addMedicine: String
    abstract val medName: String
    abstract val medDose: String
    abstract val medTime: String
    abstract fun timeFor(med: String): String

    // Diet
    abstract val dietTitle: String
    abstract val nextPrefix: String
    abstract val avoidTitle: String
    abstract val lowRescueTitle: String
    abstract val dietDisclaimer: String
    abstract val mealNames: List<String>
    abstract val mealItems: List<List<String>>
    abstract val avoidItems: List<String>
    abstract val rescueItems: List<String>

    // Family SOS
    abstract val familyTitle: String
    abstract fun familyIntro(seconds: Int): String
    abstract val patientName: String
    abstract val addContact: String
    abstract val sendTestSms: String
    abstract val noContacts: String
    abstract val sosHistory: String
    abstract val addFamilyContact: String
    abstract val contactName: String
    abstract val mobileNumber: String
    abstract val areYouOk: String
    abstract val imOk: String
    abstract fun sosCountdown(mgDl: Int, seconds: Long): String
    abstract val youSaidOk: String
    abstract val familyAlerted: String
    abstract val sosNotSent: String
    abstract val sosNotSentHelp: String
    abstract fun smsSentTo(names: String, withLocation: Boolean): String
    abstract fun sosNotificationTitle(mgDl: Int): String
    abstract fun sosNotificationText(seconds: Int): String
    abstract fun familyAlertedIn(seconds: Int): String
    abstract val familyAlertedWatch: String

    // SMS
    abstract fun sosSms(name: String?, mgDl: Int, seconds: Int, locationLine: String): String
    abstract fun locationLine(url: String?): String
    abstract fun testSms(name: String?): String

    // Watch
    abstract fun takeMedicine(name: String): String
    abstract val tapWhenTaken: String
    abstract val startWalk: String
    abstract fun walking(clock: String): String
    abstract val tapToStop: String
    abstract val goodForSugar: String
    abstract val demoNoPhone: String
    abstract val waitingForSugar: String

    // Map
    abstract val mapTitle: String
    abstract val patientWatch: String
    abstract val thisPhone: String
    abstract val waitingForWatchLocation: String
    abstract fun lastSeen(time: String): String
    abstract val allowLocation: String
    abstract val yourLocation: String
    abstract val sharingLocation: String

    // App lock
    abstract val lockedTitle: String
    abstract val unlock: String
    abstract val unlockSubtitle: String
    abstract val needScreenLock: String
    abstract val openSecuritySettings: String

    // Professional design (v2)
    abstract fun greeting(hour: Int): String
    abstract val timeInRange: String
    abstract val average: String
    abstract val readingsLabel: String
    abstract val updatedNow: String
    abstract fun medsProgress(taken: Int, total: Int): String
    abstract val allTaken: String
    abstract val target: String
    abstract val healthAdvice: String

    // Security centre
    abstract val protectedLabel: String
    abstract val checkSecurity: String
    abstract val securityTitle: String
    abstract val securityIntro: String
    abstract fun check(kind: SecurityCheckKind): String
    abstract fun checkDetail(kind: SecurityCheckKind, state: CheckState): String
    abstract val lockNow: String
    abstract val blockedTitle: String
    abstract val blockedText: String
    abstract val debugBuildNote: String
    abstract val back: String
    abstract val watchNoLock: String
    abstract val autoLockInfo: String

    // Family SMS check-in (STATUS)
    abstract fun statusSugarLine(mgDl: Int, status: String, trend: String, minutesAgo: Long): String
    abstract val statusNoSugar: String
    abstract fun statusSms(name: String?, sugarLine: String, meds: String, locationLine: String): String
    abstract val checkInTitle: String
    abstract val checkInInfo: String

    // Missed-medicine alert
    abstract fun missedNudge(med: String): String
    abstract fun missedDoseSms(name: String?, med: String, dose: String, time: String): String
    abstract val remindedAgain: String
    abstract val familyTold: String
    abstract fun missedInfo(nudgeSeconds: Int, familySeconds: Int): String

    // Spoken alerts
    abstract val spokenAlerts: String
    abstract fun spokenGlucose(mgDl: Int, status: String, advice: String): String
    abstract fun spokenSos(seconds: Int): String
    abstract fun spokenMed(name: String, dose: String): String
    abstract fun spokenMissed(name: String): String

    // Fasting / festival mode
    abstract fun fastingName(mode: FastingMode): String
    abstract val fastingTitle: String
    abstract val fastingIntro: String
    abstract val fastingRules: List<String>
    abstract fun fastingPill(mode: FastingMode): String
    abstract fun fastMedWarning(med: String): String
    abstract val fastMedGeneral: String
    abstract fun fastMealNames(mode: FastingMode): List<String>
    abstract fun fastMealItems(mode: FastingMode): List<List<String>>
    abstract val fastBreakLow: Pair<String, String>
    abstract val fastBreakHigh: Pair<String, String>
    abstract val fastRecheck: Pair<String, String>
    abstract val fastRest: Pair<String, String>
}

object English : Strings() {
    override fun status(s: GlucoseStatus) = when (s) {
        GlucoseStatus.URGENT_LOW -> "Urgent low"
        GlucoseStatus.LOW -> "Low"
        GlucoseStatus.IN_RANGE -> "In range"
        GlucoseStatus.HIGH -> "High"
        GlucoseStatus.VERY_HIGH -> "Very high"
    }
    override fun trend(t: Trend) = when (t) {
        Trend.RISING_FAST -> "Rising fast"
        Trend.RISING -> "Rising"
        Trend.STEADY -> "Steady"
        Trend.FALLING -> "Falling"
        Trend.FALLING_FAST -> "Falling fast"
    }
    override fun scenario(s: Scenario) = when (s) {
        Scenario.NORMAL -> "Normal"
        Scenario.AFTER_MEAL -> "After meal"
        Scenario.GOING_LOW -> "Going low"
        Scenario.GOING_HIGH -> "Going high"
    }

    override val adviceUrgentLow = "Eat sugar NOW" to
        "Take 15 g fast sugar now: 4 glucose tablets, 150 ml fruit juice, or 1 tablespoon sugar. " +
        "Sit down. Do not exercise. Recheck in 15 minutes. If you feel confused or drowsy, call for help."
    override val adviceLow = "Low sugar – eat now" to
        "Take 15 g fast sugar: 4 glucose tablets, 150 ml fruit juice, or 1 tablespoon sugar. " +
        "Do not exercise. Recheck in 15 minutes."
    override val adviceDropping = "Sugar is dropping" to
        "Have a small snack (a fruit or 2 biscuits) before any activity."
    override val adviceSnackFirst = "Snack before walking" to
        "Sugar is in range but on the lower side. Eat a small snack before a walk."
    override val adviceWalk = "Good time to walk" to
        "Sugar is in range. A 15-minute walk after meals helps keep it steady."
    override val adviceHigh = "Take a light walk" to
        "Sugar is above target. Drink a glass of water and take a 10–15 minute light walk. Avoid sweets."
    override val adviceVeryHigh = "Very high sugar" to
        "Drink water and take your medicine as prescribed. Avoid hard exercise. If it stays above 250 " +
        "or you feel unwell (vomiting, great thirst, confusion), contact your doctor."
    override val disclaimer =
        "GlucoGuard gives general guidance only. It is not a medical device and does not replace " +
            "your doctor. In an emergency, call 112."

    override val tabToday = "Today"
    override val tabMedicines = "Medicines"
    override val tabDiet = "Diet"
    override val tabFamily = "Family"
    override val tabMap = "Map"
    override val add = "Add"
    override val cancel = "Cancel"
    override val remove = "Remove"
    override val language = "Language"

    override val sugarNow = "Sugar now"
    override val waitingForSensor = "Waiting for sensor…"
    override val last4Hours = "Last 4 hours"
    override val targetBand = "Green band = target range 70–180 mg/dL"
    override val demoTitle = "Demo: simulate the sensor"
    override val demoSubtitle = "Pick a situation to see how the phone and watch react."
    override val activitySafe = "Activity: safe to walk now"
    override val activityRest = "Activity: rest for now"

    override val todaysMedicines = "Today's medicines"
    override val taken = "Taken"
    override val takenToday = "✓ Taken today"
    override val remind = "Remind"
    override val medsFootnote =
        "Reminders show on the phone and the watch at the scheduled time. Tap “Remind” to test one now."
    override val addMedicine = "Add medicine"
    override val medName = "Name (e.g. Metformin)"
    override val medDose = "Dose (e.g. 500 mg)"
    override val medTime = "Time, 24-hour (e.g. 20:30)"
    override fun timeFor(med: String) = "Time for $med"

    override val dietTitle = "Diet chart"
    override val nextPrefix = "NEXT · "
    override val avoidTitle = "Avoid or limit"
    override val lowRescueTitle = "If sugar is LOW, take one of these"
    override val dietDisclaimer =
        "General healthy-eating guidance. Follow the diet your doctor or dietitian gives you."
    override val mealNames = listOf("Early morning", "Breakfast", "Mid-morning", "Lunch", "Evening", "Dinner")
    override val mealItems = listOf(
        listOf("Warm water or methi (fenugreek) water", "5–6 soaked almonds"),
        listOf("2 ragi dosa or 1 cup vegetable oats upma", "Sambar or mint chutney", "Tea or coffee without sugar"),
        listOf("1 guava or 1 small apple", "Buttermilk (no sugar)"),
        listOf("1 cup brown rice or 2 millet chapati", "Dal or sambar", "Vegetable poriyal", "Cucumber and onion salad", "Curd"),
        listOf("Roasted chana or sundal", "Green tea"),
        listOf("2 chapati or 1 cup millet", "Vegetable curry, or grilled fish or paneer", "Salad"),
    )
    override val avoidItems = listOf(
        "Sugar, sweets and large amounts of jaggery",
        "Big portions of white rice",
        "Maida items: parotta, white bread, bakery snacks",
        "Fried snacks: samosa, bajji, murukku",
        "Sweetened drinks and packaged juices",
    )
    override val rescueItems = listOf("4 glucose tablets", "150 ml fruit juice", "1 tablespoon sugar or honey")

    override val familyTitle = "Family SOS"
    override fun familyIntro(seconds: Int) =
        "If sugar drops below 70 and there is no \"I'm OK\" within $seconds seconds, these people get " +
            "an SMS with the sugar level and location."
    override val patientName = "Patient's name"
    override val addContact = "Add contact"
    override val sendTestSms = "Send test SMS"
    override val noContacts = "No family contacts yet. Add at least one."
    override val sosHistory = "Alert history"
    override val addFamilyContact = "Add family contact"
    override val contactName = "Name (e.g. Son – Arun)"
    override val mobileNumber = "Mobile number"
    override val areYouOk = "Are you OK?"
    override val imOk = "I'm OK"
    override fun sosCountdown(mgDl: Int, seconds: Long) =
        "Sugar is $mgDl mg/dL. Eat sugar now.\nFamily will be alerted in $seconds s if you don't respond."
    override val youSaidOk = "You said you're OK. Eat 15 g sugar and recheck in 15 minutes."
    override val familyAlerted = "Family alerted"
    override val sosNotSent = "SOS could not be sent"
    override val sosNotSentHelp = "Add family contacts in the Family tab and allow SMS."
    override fun smsSentTo(names: String, withLocation: Boolean) =
        "SMS ${if (withLocation) "with location " else ""}sent to $names."
    override fun sosNotificationTitle(mgDl: Int) = "Low sugar $mgDl mg/dL. Are you OK?"
    override fun sosNotificationText(seconds: Int) =
        "Eat sugar now. Family will be alerted in $seconds s if you don't respond."
    override fun familyAlertedIn(seconds: Int) = "Family alerted in $seconds s"
    override val familyAlertedWatch = "Family alerted by SMS.\nEat sugar and sit down."

    override fun sosSms(name: String?, mgDl: Int, seconds: Int, locationLine: String) =
        "GlucoGuard SOS: ${if (name == null) "The patient's" else "$name's"} sugar is LOW ($mgDl mg/dL) " +
            "and there was no response for $seconds seconds. Please call or check on them now. " +
            "If you cannot reach them, call 112.\n$locationLine"
    override fun locationLine(url: String?) = if (url == null) "Location: not available" else "Location: $url"
    override fun testSms(name: String?) =
        "GlucoGuard test: you are saved as an emergency contact for ${name ?: "the patient"}. You will get " +
            "an SMS like this if their sugar goes dangerously low and they do not respond."

    override fun takeMedicine(name: String) = "Take $name"
    override val tapWhenTaken = "tap when taken"
    override val startWalk = "Start 10-min walk"
    override fun walking(clock: String) = "Walking… $clock"
    override val tapToStop = "Tap to stop"
    override val goodForSugar = "Good for your sugar"
    override val demoNoPhone = "Demo mode: no phone connected"
    override val waitingForSugar = "Waiting for sugar data…"

    override val mapTitle = "Where is the patient?"
    override val patientWatch = "Patient's watch"
    override val thisPhone = "This phone"
    override val waitingForWatchLocation = "Waiting for the watch's location…"
    override fun lastSeen(time: String) = "Last seen at $time"
    override val allowLocation = "Allow location to use the map."
    override val yourLocation = "Your location"
    override val sharingLocation = "Sharing location with your phone"

    override val lockedTitle = "GlucoGuard is locked"
    override val unlock = "Unlock"
    override val unlockSubtitle = "This protects the patient's health data"
    override val needScreenLock = "Set a screen lock (PIN, pattern or fingerprint) to protect the patient's data."
    override val openSecuritySettings = "Open security settings"

    override fun greeting(hour: Int) = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    override val timeInRange = "Time in range"
    override val average = "Average"
    override val readingsLabel = "Readings"
    override val updatedNow = "Live"
    override fun medsProgress(taken: Int, total: Int) = "$taken of $total taken today"
    override val allTaken = "All medicines taken. Well done!"
    override val target = "Target 70–180"
    override val healthAdvice = "Health advice"

    override val protectedLabel = "Protected"
    override val checkSecurity = "Check security"
    override val securityTitle = "Security Centre"
    override val securityIntro = "Live checks that keep the patient's health data private. They run every time the app opens."
    override fun check(kind: SecurityCheckKind) = when (kind) {
        SecurityCheckKind.SCREEN_LOCK -> "Phone screen lock"
        SecurityCheckKind.HARDWARE_KEY -> "Encryption key in secure hardware"
        SecurityCheckKind.DATA_ENCRYPTED -> "Patient data encrypted (AES-256-GCM)"
        SecurityCheckKind.GENUINE_APP -> "Genuine app (signature check)"
        SecurityCheckKind.NOT_ROOTED -> "Phone not rooted"
        SecurityCheckKind.NO_HACKING_TOOLS -> "No hacking tools (Frida, Xposed)"
        SecurityCheckKind.NO_DEBUGGER -> "No debugger attached"
        SecurityCheckKind.OVERLAY_BLOCKED -> "Fake-overlay attacks blocked"
        SecurityCheckKind.SCREEN_CAPTURE_BLOCKED -> "Screenshots and recording blocked"
        SecurityCheckKind.NO_CLOUD_BACKUP -> "No cloud backup of health data"
        SecurityCheckKind.ENCRYPTED_NETWORK -> "Encrypted connections only"
        SecurityCheckKind.AUTO_LOCK -> "Auto-lock"
        SecurityCheckKind.REAL_DEVICE -> "Real device"
    }
    override fun checkDetail(kind: SecurityCheckKind, state: CheckState) = when (kind) {
        SecurityCheckKind.SCREEN_LOCK -> if (state == CheckState.PASS) "PIN, pattern or biometrics are set" else "Set a screen lock"
        SecurityCheckKind.HARDWARE_KEY -> when (state) {
            CheckState.PASS -> "Key cannot be copied off this phone"
            else -> "This phone has no secure chip; key is software-protected"
        }
        SecurityCheckKind.DATA_ENCRYPTED -> if (state == CheckState.PASS) "Contacts, name and settings are unreadable outside the app" else "Encryption failed"
        SecurityCheckKind.GENUINE_APP -> if (state == CheckState.PASS) "Signed by the real developer" else "This copy of the app was modified"
        SecurityCheckKind.NOT_ROOTED -> if (state == CheckState.PASS) "No root access found" else "Rooted phones let other apps read private data"
        SecurityCheckKind.NO_HACKING_TOOLS -> if (state == CheckState.PASS) "Nothing is hooking into the app" else "A tool is trying to read the app's memory"
        SecurityCheckKind.NO_DEBUGGER -> if (state == CheckState.PASS) "Nobody is inspecting the app" else "A debugger is connected"
        SecurityCheckKind.OVERLAY_BLOCKED -> "Other apps cannot draw over GlucoGuard or steal taps"
        SecurityCheckKind.SCREEN_CAPTURE_BLOCKED -> if (state == CheckState.PASS) "Also hidden in the recent-apps view" else "Allowed in this test build only"
        SecurityCheckKind.NO_CLOUD_BACKUP -> "Data never leaves the phone and watch"
        SecurityCheckKind.ENCRYPTED_NETWORK -> "Plain HTTP is blocked"
        SecurityCheckKind.AUTO_LOCK -> "Locks when the screen turns off, after 5 min idle or 1 min away"
        SecurityCheckKind.REAL_DEVICE -> if (state == CheckState.PASS) "Running on a real phone" else "Running on an emulator (fine for testing)"
    }
    override val lockNow = "Lock now"
    override val blockedTitle = "This device is not safe"
    override val blockedText = "GlucoGuard found a hacking tool, a debugger or a modified copy of the app, so it is hiding all health data. Low-sugar alerts and the family SOS keep working. Reinstall GlucoGuard from the official store."
    override val debugBuildNote = "Test build: screenshots are allowed and the debugger check is relaxed so the app can be developed."
    override val back = "Back"
    override val watchNoLock = "Set a screen lock on the watch to protect health data"
    override val autoLockInfo = "Locked automatically to protect health data"

    override fun statusSugarLine(mgDl: Int, status: String, trend: String, minutesAgo: Long) =
        "Sugar: $mgDl mg/dL ($status, $trend), ${if (minutesAgo == 0L) "just now" else "$minutesAgo min ago"}."
    override val statusNoSugar = "Sugar: no reading yet."
    override fun statusSms(name: String?, sugarLine: String, meds: String, locationLine: String) =
        "GlucoGuard status for ${name ?: "the patient"}:\n$sugarLine\nMedicines: $meds.\n$locationLine"
    override val checkInTitle = "Family check-in by SMS"
    override val checkInInfo =
        "Family members saved below can text STATUS to this phone at any time. They get an automatic reply " +
            "with the latest sugar level, today's medicines and a map link. Texts from other numbers are ignored."

    override fun missedNudge(med: String) = "Still need to take $med"
    override fun missedDoseSms(name: String?, med: String, dose: String, time: String) =
        "GlucoGuard: ${name ?: "The patient"} has not marked $med ($dose, due $time) as taken, even after " +
            "two reminders. Please give them a call to check."
    override val remindedAgain = "Reminded again"
    override val familyTold = "Family told"
    override fun missedInfo(nudgeSeconds: Int, familySeconds: Int) =
        "If a dose is not marked Taken, GlucoGuard reminds again after $nudgeSeconds s and texts the family " +
            "after $familySeconds s. (Demo timings; a real product would use 30 and 60 minutes.)"

    override val spokenAlerts = "Spoken alerts"
    override fun spokenGlucose(mgDl: Int, status: String, advice: String) = "$status. Your sugar is $mgDl. $advice."
    override fun spokenSos(seconds: Int) =
        "Are you OK? Tap I'm OK. Otherwise your family will be told in $seconds seconds."
    override fun spokenMed(name: String, dose: String) = "Time to take $name. $dose."
    override fun spokenMissed(name: String) = "Reminder. You still need to take $name."

    override fun fastingName(mode: FastingMode) = when (mode) {
        FastingMode.OFF -> "Off"
        FastingMode.EKADASHI -> "Ekadashi"
        FastingMode.NAVRATRI -> "Navratri"
        FastingMode.RAMADAN -> "Ramadan"
    }
    override val fastingTitle = "Fasting / festival mode"
    override val fastingIntro =
        "Choose a fast to get a matching meal plan and safer alerts. The rules follow the IDF-DAR fasting guidelines."
    override val fastingRules = listOf(
        "Break the fast at once if sugar is below 70 or above 300 mg/dL.",
        "If sugar is 70–90, recheck within an hour. GlucoGuard warns you early.",
        "Walks are suggested only when sugar is above 120.",
        "Ask your doctor before fasting: some medicines need a new dose or time.",
    )
    override fun fastingPill(mode: FastingMode) = "Fasting · ${fastingName(mode)}"
    override fun fastMedWarning(med: String) =
        "$med can cause low sugar while fasting. Ask your doctor about the dose before you fast."
    override val fastMedGeneral = "Ask your doctor about medicine times and doses before you fast."
    override fun fastMealNames(mode: FastingMode) = when (mode) {
        FastingMode.EKADASHI -> listOf("Morning", "Midday", "Evening", "Night")
        FastingMode.NAVRATRI -> listOf("Breakfast", "Lunch", "Evening", "Dinner")
        FastingMode.RAMADAN -> listOf("Sehri (before dawn)", "Iftar (sunset)", "Dinner")
        FastingMode.OFF -> emptyList()
    }
    override fun fastMealItems(mode: FastingMode) = when (mode) {
        FastingMode.EKADASHI -> listOf(
            listOf("Milk or buttermilk (no sugar)", "1 fruit: guava, apple or papaya"),
            listOf("Small bowl of samai (little millet) or sabudana with peanuts", "Cucumber or curd"),
            listOf("Roasted makhana (fox nuts) or a handful of nuts", "Green tea"),
            listOf("Boiled sweet potato or rajgira roti", "Vegetable curry", "Curd"),
        )
        FastingMode.NAVRATRI -> listOf(
            listOf("Kuttu (buckwheat) or rajgira cheela", "Tea without sugar"),
            listOf("Samak (barnyard millet) rice with lauki curry", "Curd raita"),
            listOf("Roasted makhana", "1 fruit"),
            listOf("Kuttu roti", "Paneer and vegetables", "Salad"),
        )
        FastingMode.RAMADAN -> listOf(
            listOf("Ragi or oats porridge, or 2 chapati (slow release)", "Eggs, paneer or dal", "Plenty of water"),
            listOf("1–2 dates only", "Water, then lentil soup", "No sweet drinks or fried snacks"),
            listOf("Brown rice or chapati with dal or chicken curry", "Vegetables and salad", "Water through the evening"),
        )
        FastingMode.OFF -> emptyList()
    }
    override val fastBreakLow = "Break your fast now" to
        "Sugar is below 70. Breaking the fast is allowed for your health: take 15 g fast sugar " +
        "(4 glucose tablets or 150 ml juice) and recheck in 15 minutes."
    override val fastBreakHigh = "Break your fast: sugar very high" to
        "Sugar is above 300. Stop fasting, drink water, take your medicine as prescribed and contact " +
        "your doctor if it stays high."
    override val fastRecheck = "Close to low while fasting" to
        "Sugar is under 90 or falling. Sit and rest, and recheck within an hour. If it goes below 70, break your fast."
    override val fastRest = "Rest while fasting" to
        "Sugar is fine, but walking while fasting can make it drop. Save your walk for after you eat."
}

/** Gaeilge. Have a native speaker review before real-world use. */
object Irish : Strings() {
    override fun status(s: GlucoseStatus) = when (s) {
        GlucoseStatus.URGENT_LOW -> "Íseal práinneach"
        GlucoseStatus.LOW -> "Íseal"
        GlucoseStatus.IN_RANGE -> "Sa raon"
        GlucoseStatus.HIGH -> "Ard"
        GlucoseStatus.VERY_HIGH -> "An-ard"
    }
    override fun trend(t: Trend) = when (t) {
        Trend.RISING_FAST -> "Ag ardú go tapa"
        Trend.RISING -> "Ag ardú"
        Trend.STEADY -> "Seasta"
        Trend.FALLING -> "Ag titim"
        Trend.FALLING_FAST -> "Ag titim go tapa"
    }
    override fun scenario(s: Scenario) = when (s) {
        Scenario.NORMAL -> "Gnáth"
        Scenario.AFTER_MEAL -> "Tar éis béile"
        Scenario.GOING_LOW -> "Ag dul íseal"
        Scenario.GOING_HIGH -> "Ag dul ard"
    }

    override val adviceUrgentLow = "Ith siúcra ANOIS" to
        "Glac 15 g siúcra tapa anois: 4 thaibléad glúcóis, 150 ml sú torthaí, nó spúnóg bhoird siúcra. " +
        "Suigh síos. Ná déan aclaíocht. Seiceáil arís i gceann 15 nóiméad. Má bhraitheann tú mearbhall " +
        "nó codladh ort, iarr cabhair."
    override val adviceLow = "Siúcra íseal – ith anois" to
        "Glac 15 g siúcra tapa: 4 thaibléad glúcóis, 150 ml sú torthaí, nó spúnóg bhoird siúcra. " +
        "Ná déan aclaíocht. Seiceáil arís i gceann 15 nóiméad."
    override val adviceDropping = "Tá an siúcra ag titim" to
        "Ith sneaic beag (toradh nó 2 bhriosca) roimh aon ghníomhaíocht."
    override val adviceSnackFirst = "Sneaic roimh shiúlóid" to
        "Tá an siúcra sa raon ach ar an taobh íseal. Ith sneaic beag roimh shiúlóid."
    override val adviceWalk = "Am maith le siúl" to
        "Tá an siúcra sa raon. Cabhraíonn siúlóid 15 nóiméad tar éis béilí é a choinneáil seasta."
    override val adviceHigh = "Déan siúlóid éadrom" to
        "Tá an siúcra os cionn na sprice. Ól gloine uisce agus déan siúlóid éadrom 10–15 nóiméad. Seachain milseáin."
    override val adviceVeryHigh = "Siúcra an-ard" to
        "Ól uisce agus glac do chógas mar a ordaíodh. Seachain aclaíocht dhian. Má fhanann sé os cionn 250 " +
        "nó má bhraitheann tú tinn (urlacan, tart mór, mearbhall), déan teagmháil le do dhochtúir."
    override val disclaimer =
        "Treoir ghinearálta amháin a thugann GlucoGuard. Ní gléas leighis é agus ní thagann sé in áit " +
            "do dhochtúra. In éigeandáil, glaoigh ar 112."

    override val tabToday = "Inniu"
    override val tabMedicines = "Cógais"
    override val tabDiet = "Bia"
    override val tabFamily = "Teaghlach"
    override val tabMap = "Léarscáil"
    override val add = "Cuir leis"
    override val cancel = "Cealaigh"
    override val remove = "Bain"
    override val language = "Teanga"

    override val sugarNow = "Siúcra anois"
    override val waitingForSensor = "Ag fanacht leis an mbraiteoir…"
    override val last4Hours = "Na 4 huaire an chloig seo caite"
    override val targetBand = "Banda glas = raon sprice 70–180 mg/dL"
    override val demoTitle = "Taispeántas: ionsamhail an bhraiteora"
    override val demoSubtitle = "Roghnaigh cás chun féachaint conas a fhreagraíonn an fón agus an uaireadóir."
    override val activitySafe = "Gníomhaíocht: tá sé sábháilte siúl anois"
    override val activityRest = "Gníomhaíocht: déan do scíth anois"

    override val todaysMedicines = "Cógais an lae inniu"
    override val taken = "Glactha"
    override val takenToday = "✓ Glactha inniu"
    override val remind = "Meabhraigh"
    override val medsFootnote =
        "Taispeántar meabhrúcháin ar an bhfón agus ar an uaireadóir ag an am sceidealaithe. " +
            "Tapáil “Meabhraigh” chun ceann a thástáil anois."
    override val addMedicine = "Cuir cógas leis"
    override val medName = "Ainm (m.sh. Metformin)"
    override val medDose = "Dáileog (m.sh. 500 mg)"
    override val medTime = "Am, 24 uair (m.sh. 20:30)"
    override fun timeFor(med: String) = "Am do $med"

    override val dietTitle = "Plean aiste bia"
    override val nextPrefix = "CHUGAINN · "
    override val avoidTitle = "Seachain nó laghdaigh"
    override val lowRescueTitle = "Má tá an siúcra ÍSEAL, glac ceann díobh seo"
    override val dietDisclaimer =
        "Treoir ghinearálta faoi ithe sláintiúil. Lean an aiste bia a thugann do dhochtúir nó do dhiaitéiteach duit."
    override val mealNames = listOf("Go moch ar maidin", "Bricfeasta", "Lár na maidine", "Lón", "Tráthnóna", "Dinnéar")
    override val mealItems = listOf(
        listOf("Uisce te nó uisce methi (fionnghréige)", "5–6 almóinn sáithithe"),
        listOf("2 dosa ragi nó 1 chupán upma coirce le glasraí", "Sambar nó chutney mismín", "Tae nó caife gan siúcra"),
        listOf("1 guava nó 1 úll beag", "Bláthach (gan siúcra)"),
        listOf("1 chupán ríse donn nó 2 chapati muiléid", "Dal nó sambar", "Poriyal glasraí", "Sailéad cúcamair agus oinniúin", "Iógart"),
        listOf("Chana rósta nó sundal", "Tae glas"),
        listOf("2 chapati nó 1 chupán muiléid", "Curaí glasraí, nó iasc nó paneer gríosctha", "Sailéad"),
    )
    override val avoidItems = listOf(
        "Siúcra, milseáin agus an iomarca jaggery",
        "Cuid mhór ríse bháin",
        "Bia maida: parotta, arán bán, sneaiceanna bácúis",
        "Sneaiceanna friochta: samosa, bajji, murukku",
        "Deochanna milsithe agus súnna pacáistithe",
    )
    override val rescueItems = listOf("4 thaibléad glúcóis", "150 ml sú torthaí", "1 spúnóg bhoird siúcra nó meala")

    override val familyTitle = "SOS Teaghlaigh"
    override fun familyIntro(seconds: Int) =
        "Má thiteann an siúcra faoi 70 agus mura dtapáiltear “Tá mé ceart go leor” laistigh de $seconds " +
            "soicind, gheobhaidh na daoine seo SMS leis an leibhéal siúcra agus an suíomh."
    override val patientName = "Ainm an othair"
    override val addContact = "Cuir teagmhálaí leis"
    override val sendTestSms = "Seol SMS tástála"
    override val noContacts = "Níl aon teagmhálaí teaghlaigh fós. Cuir duine amháin ar a laghad leis."
    override val sosHistory = "Stair foláireamh"
    override val addFamilyContact = "Cuir teagmhálaí teaghlaigh leis"
    override val contactName = "Ainm (m.sh. Mac – Arun)"
    override val mobileNumber = "Uimhir fóin póca"
    override val areYouOk = "An bhfuil tú ceart go leor?"
    override val imOk = "Tá mé ceart go leor"
    override fun sosCountdown(mgDl: Int, seconds: Long) =
        "Tá an siúcra ag $mgDl mg/dL. Ith siúcra anois.\nCuirfear an teaghlach ar an eolas i gceann " +
            "$seconds soic. mura bhfreagraíonn tú."
    override val youSaidOk =
        "Dúirt tú go bhfuil tú ceart go leor. Ith 15 g siúcra agus seiceáil arís i gceann 15 nóiméad."
    override val familyAlerted = "Cuireadh an teaghlach ar an eolas"
    override val sosNotSent = "Níorbh fhéidir an SOS a sheoladh"
    override val sosNotSentHelp = "Cuir teagmhálaithe leis sa chluaisín Teaghlach agus ceadaigh SMS."
    override fun smsSentTo(names: String, withLocation: Boolean) =
        "Seoladh SMS${if (withLocation) " leis an suíomh" else ""} chuig $names."
    override fun sosNotificationTitle(mgDl: Int) = "Siúcra íseal $mgDl mg/dL. An bhfuil tú ceart go leor?"
    override fun sosNotificationText(seconds: Int) =
        "Ith siúcra anois. Cuirfear an teaghlach ar an eolas i gceann $seconds soic. mura bhfreagraíonn tú."
    override fun familyAlertedIn(seconds: Int) = "Teaghlach ar an eolas i gceann $seconds s"
    override val familyAlertedWatch = "Cuireadh an teaghlach ar an eolas trí SMS.\nIth siúcra agus suigh síos."

    override fun sosSms(name: String?, mgDl: Int, seconds: Int, locationLine: String) =
        "SOS GlucoGuard: Tá siúcra ${name ?: "an othair"} ÍSEAL ($mgDl mg/dL) agus ní bhfuarthas freagra " +
            "le $seconds soicind. Glaoigh orthu nó seiceáil orthu anois. Mura féidir teacht orthu, " +
            "glaoigh ar 112.\n$locationLine"
    override fun locationLine(url: String?) = if (url == null) "Suíomh: níl sé ar fáil" else "Suíomh: $url"
    override fun testSms(name: String?) =
        "Tástáil GlucoGuard: tá tú sábháilte mar theagmhálaí éigeandála do ${name ?: "an othar"}. " +
            "Gheobhaidh tú SMS mar seo má thiteann an siúcra go contúirteach íseal agus mura bhfreagraítear."

    override fun takeMedicine(name: String) = "Glac $name"
    override val tapWhenTaken = "tapáil nuair a ghlactar é"
    override val startWalk = "Tosaigh siúlóid 10 nóim."
    override fun walking(clock: String) = "Ag siúl… $clock"
    override val tapToStop = "Tapáil chun stopadh"
    override val goodForSugar = "Maith do do shiúcra"
    override val demoNoPhone = "Mód taispeántais: níl aon fhón ceangailte"
    override val waitingForSugar = "Ag fanacht le sonraí siúcra…"

    override val mapTitle = "Cá bhfuil an t-othar?"
    override val patientWatch = "Uaireadóir an othair"
    override val thisPhone = "An fón seo"
    override val waitingForWatchLocation = "Ag fanacht le suíomh an uaireadóra…"
    override fun lastSeen(time: String) = "Feicthe go deireanach ag $time"
    override val allowLocation = "Ceadaigh suíomh chun an léarscáil a úsáid."
    override val yourLocation = "Do shuíomh"
    override val sharingLocation = "Suíomh á roinnt le d'fhón"

    override val lockedTitle = "Tá GlucoGuard faoi ghlas"
    override val unlock = "Díghlasáil"
    override val unlockSubtitle = "Cosnaíonn sé seo sonraí sláinte an othair"
    override val needScreenLock =
        "Socraigh glas scáileáin (UAP, patrún nó méarlorg) chun sonraí an othair a chosaint."
    override val openSecuritySettings = "Oscail socruithe slándála"

    override fun greeting(hour: Int) = when (hour) {
        in 5..11 -> "Maidin mhaith"
        in 12..17 -> "Tráthnóna maith"
        else -> "Oíche mhaith"
    }
    override val timeInRange = "Am sa raon"
    override val average = "Meán"
    override val readingsLabel = "Léamha"
    override val updatedNow = "Beo"
    override fun medsProgress(taken: Int, total: Int) = "$taken as $total glactha inniu"
    override val allTaken = "Gach cógas glactha. Maith thú!"
    override val target = "Sprioc 70–180"
    override val healthAdvice = "Comhairle sláinte"

    override val protectedLabel = "Cosanta"
    override val checkSecurity = "Seiceáil slándáil"
    override val securityTitle = "Ionad Slándála"
    override val securityIntro = "Seiceálacha beo a choinníonn sonraí sláinte an othair príobháideach. Ritheann siad gach uair a osclaítear an aip."
    override fun check(kind: SecurityCheckKind) = when (kind) {
        SecurityCheckKind.SCREEN_LOCK -> "Glas scáileáin an fhóin"
        SecurityCheckKind.HARDWARE_KEY -> "Eochair chriptithe i gcrua-earraí slána"
        SecurityCheckKind.DATA_ENCRYPTED -> "Sonraí othair criptithe (AES-256-GCM)"
        SecurityCheckKind.GENUINE_APP -> "Aip bhunúsach (seiceáil sínithe)"
        SecurityCheckKind.NOT_ROOTED -> "Níl an fón fréamhaithe"
        SecurityCheckKind.NO_HACKING_TOOLS -> "Gan uirlisí haiceála (Frida, Xposed)"
        SecurityCheckKind.NO_DEBUGGER -> "Gan dífhabhtóir ceangailte"
        SecurityCheckKind.OVERLAY_BLOCKED -> "Ionsaithe forleagain bréige blocáilte"
        SecurityCheckKind.SCREEN_CAPTURE_BLOCKED -> "Gabhálacha scáileáin blocáilte"
        SecurityCheckKind.NO_CLOUD_BACKUP -> "Gan cúltaca néil de shonraí sláinte"
        SecurityCheckKind.ENCRYPTED_NETWORK -> "Naisc chriptithe amháin"
        SecurityCheckKind.AUTO_LOCK -> "Uathghlasáil"
        SecurityCheckKind.REAL_DEVICE -> "Gléas fíor"
    }
    override fun checkDetail(kind: SecurityCheckKind, state: CheckState) = when (kind) {
        SecurityCheckKind.SCREEN_LOCK -> if (state == CheckState.PASS) "UAP, patrún nó bithmhéadracht socraithe" else "Socraigh glas scáileáin"
        SecurityCheckKind.HARDWARE_KEY -> when (state) {
            CheckState.PASS -> "Ní féidir an eochair a chóipeáil den fhón seo"
            else -> "Níl sliseanna slán ar an bhfón seo; cosnaítear an eochair i mbogearraí"
        }
        SecurityCheckKind.DATA_ENCRYPTED -> if (state == CheckState.PASS) "Ní féidir teagmhálaithe, ainm ná socruithe a léamh lasmuigh den aip" else "Theip ar an gcriptiú"
        SecurityCheckKind.GENUINE_APP -> if (state == CheckState.PASS) "Sínithe ag an bhforbróir ceart" else "Athraíodh an cóip seo den aip"
        SecurityCheckKind.NOT_ROOTED -> if (state == CheckState.PASS) "Níor aimsíodh rochtain fréimhe" else "Ligeann fóin fhréamhaithe d'aipeanna eile sonraí príobháideacha a léamh"
        SecurityCheckKind.NO_HACKING_TOOLS -> if (state == CheckState.PASS) "Níl aon rud ag crúcáil isteach san aip" else "Tá uirlis ag iarraidh cuimhne na haipe a léamh"
        SecurityCheckKind.NO_DEBUGGER -> if (state == CheckState.PASS) "Níl aon duine ag iniúchadh na haipe" else "Tá dífhabhtóir ceangailte"
        SecurityCheckKind.OVERLAY_BLOCKED -> "Ní féidir le haipeanna eile tarraingt thar GlucoGuard"
        SecurityCheckKind.SCREEN_CAPTURE_BLOCKED -> if (state == CheckState.PASS) "I bhfolach san amharc aipeanna le déanaí freisin" else "Ceadaithe sa leagan tástála seo amháin"
        SecurityCheckKind.NO_CLOUD_BACKUP -> "Ní fhágann na sonraí an fón ná an t-uaireadóir riamh"
        SecurityCheckKind.ENCRYPTED_NETWORK -> "Tá HTTP simplí blocáilte"
        SecurityCheckKind.AUTO_LOCK -> "Glasálann nuair a mhúchtar an scáileán, tar éis 5 nóim díomhaoin nó 1 nóim ar shiúl"
        SecurityCheckKind.REAL_DEVICE -> if (state == CheckState.PASS) "Ag rith ar fhón fíor" else "Ag rith ar aithriseoir (ceart go leor le haghaidh tástála)"
    }
    override val lockNow = "Glasáil anois"
    override val blockedTitle = "Níl an gléas seo slán"
    override val blockedText = "D'aimsigh GlucoGuard uirlis haiceála, dífhabhtóir nó cóip athraithe den aip, mar sin tá na sonraí sláinte go léir i bhfolach. Leanann foláirimh siúcra íseal agus SOS an teaghlaigh ar aghaidh. Athshuiteáil GlucoGuard ón siopa oifigiúil."
    override val debugBuildNote = "Leagan tástála: ceadaítear gabhálacha scáileáin agus tá an tseiceáil dífhabhtóra scaoilte."
    override val back = "Siar"
    override val watchNoLock = "Socraigh glas scáileáin ar an uaireadóir chun sonraí sláinte a chosaint"
    override val autoLockInfo = "Glasáilte go huathoibríoch chun sonraí sláinte a chosaint"

    override fun statusSugarLine(mgDl: Int, status: String, trend: String, minutesAgo: Long) =
        "Siúcra: $mgDl mg/dL ($status, $trend), ${if (minutesAgo == 0L) "díreach anois" else "$minutesAgo nóim ó shin"}."
    override val statusNoSugar = "Siúcra: níl aon léamh fós."
    override fun statusSms(name: String?, sugarLine: String, meds: String, locationLine: String) =
        "Stádas GlucoGuard do ${name ?: "an othar"}:\n$sugarLine\nCógais: $meds.\n$locationLine"
    override val checkInTitle = "Seiceáil teaghlaigh trí SMS"
    override val checkInInfo =
        "Is féidir leis an teaghlach thíos STÁDAS (nó STATUS) a sheoladh chuig an bhfón seo am ar bith. " +
            "Faigheann siad freagra uathoibríoch leis an leibhéal siúcra is déanaí, cógais an lae agus nasc " +
            "léarscáile. Déantar neamhaird de theachtaireachtaí ó uimhreacha eile."

    override fun missedNudge(med: String) = "Fós le glacadh: $med"
    override fun missedDoseSms(name: String?, med: String, dose: String, time: String) =
        "GlucoGuard: Níor mharcáil ${name ?: "an t-othar"} $med ($dose, le glacadh ag $time) mar ghlactha, " +
            "fiú tar éis dhá mheabhrúchán. Glaoigh orthu le do thoil chun seiceáil."
    override val remindedAgain = "Meabhraithe arís"
    override val familyTold = "Teaghlach ar an eolas"
    override fun missedInfo(nudgeSeconds: Int, familySeconds: Int) =
        "Mura marcáiltear dáileog mar Glactha, meabhraíonn GlucoGuard arís tar éis $nudgeSeconds s agus " +
            "seolann sé SMS chuig an teaghlach tar éis $familySeconds s. (Amanna taispeántais; d'úsáidfeadh " +
            "fíortháirge 30 agus 60 nóiméad.)"

    override val spokenAlerts = "Foláirimh labhartha"
    override fun spokenGlucose(mgDl: Int, status: String, advice: String) =
        "$status. Tá do shiúcra ag $mgDl. $advice."
    override fun spokenSos(seconds: Int) =
        "An bhfuil tú ceart go leor? Tapáil Tá mé ceart go leor. Mura ndéanann, cuirfear do theaghlach " +
            "ar an eolas i gceann $seconds soicind."
    override fun spokenMed(name: String, dose: String) = "Am chun $name a ghlacadh. $dose."
    override fun spokenMissed(name: String) = "Meabhrúchán. Tá ort $name a ghlacadh fós."

    override fun fastingName(mode: FastingMode) = when (mode) {
        FastingMode.OFF -> "As"
        FastingMode.EKADASHI -> "Ekadashi"
        FastingMode.NAVRATRI -> "Navratri"
        FastingMode.RAMADAN -> "Ramadán"
    }
    override val fastingTitle = "Mód troscaidh / féile"
    override val fastingIntro =
        "Roghnaigh troscadh chun plean béilí oiriúnach agus foláirimh níos sábháilte a fháil. " +
            "Leanann na rialacha treoirlínte troscaidh IDF-DAR."
    override val fastingRules = listOf(
        "Bris an troscadh láithreach má tá an siúcra faoi 70 nó os cionn 300 mg/dL.",
        "Má tá an siúcra idir 70 agus 90, seiceáil arís laistigh d'uair an chloig. Tugann GlucoGuard rabhadh luath duit.",
        "Ní mholtar siúlóidí ach nuair atá an siúcra os cionn 120.",
        "Labhair le do dhochtúir roimh throscadh: d'fhéadfadh dáileog nó am nua a bheith ag teastáil ó chógais áirithe.",
    )
    override fun fastingPill(mode: FastingMode) = "Troscadh · ${fastingName(mode)}"
    override fun fastMedWarning(med: String) =
        "Is féidir le $med siúcra íseal a chruthú le linn troscaidh. Fiafraigh de do dhochtúir faoin dáileog sula dtroscann tú."
    override val fastMedGeneral = "Fiafraigh de do dhochtúir faoi amanna agus dáileoga do chógas sula dtroscann tú."
    override fun fastMealNames(mode: FastingMode) = when (mode) {
        FastingMode.EKADASHI -> listOf("Maidin", "Meán lae", "Tráthnóna", "Oíche")
        FastingMode.NAVRATRI -> listOf("Bricfeasta", "Lón", "Tráthnóna", "Dinnéar")
        FastingMode.RAMADAN -> listOf("Sehri (roimh bhreacadh an lae)", "Iftar (luí na gréine)", "Dinnéar")
        FastingMode.OFF -> emptyList()
    }
    override fun fastMealItems(mode: FastingMode) = when (mode) {
        FastingMode.EKADASHI -> listOf(
            listOf("Bainne nó bláthach (gan siúcra)", "1 toradh: guava, úll nó papaya"),
            listOf("Babhla beag samai (muiléad beag) nó sabudana le peanuts", "Cúcamar nó iógart"),
            listOf("Makhana rósta nó dornán cnónna", "Tae glas"),
            listOf("Práta milis bruite nó roti rajgira", "Curaí glasraí", "Iógart"),
        )
        FastingMode.NAVRATRI -> listOf(
            listOf("Cheela kuttu (ruán) nó rajgira", "Tae gan siúcra"),
            listOf("Rís samak (muiléad) le curaí lauki", "Raita iógairt"),
            listOf("Makhana rósta", "1 toradh"),
            listOf("Roti kuttu", "Paneer agus glasraí", "Sailéad"),
        )
        FastingMode.RAMADAN -> listOf(
            listOf("Leite ragi nó coirce, nó 2 chapati (scaoileadh mall)", "Uibheacha, paneer nó dal", "Neart uisce"),
            listOf("1–2 dháta amháin", "Uisce, ansin anraith lintile", "Gan deochanna milse ná sneaiceanna friochta"),
            listOf("Rís donn nó chapati le dal nó curaí sicín", "Glasraí agus sailéad", "Uisce i rith an tráthnóna"),
        )
        FastingMode.OFF -> emptyList()
    }
    override val fastBreakLow = "Bris do throscadh anois" to
        "Tá an siúcra faoi 70. Tá cead an troscadh a bhriseadh ar mhaithe le do shláinte: glac 15 g siúcra " +
        "tapa (4 thaibléad glúcóis nó 150 ml sú) agus seiceáil arís i gceann 15 nóiméad."
    override val fastBreakHigh = "Bris do throscadh: siúcra an-ard" to
        "Tá an siúcra os cionn 300. Stop an troscadh, ól uisce, glac do chógas mar a ordaíodh agus déan " +
        "teagmháil le do dhochtúir má fhanann sé ard."
    override val fastRecheck = "Gar d'íseal le linn troscaidh" to
        "Tá an siúcra faoi 90 nó ag titim. Suigh agus déan do scíth, agus seiceáil arís laistigh d'uair an " +
        "chloig. Má théann sé faoi 70, bris do throscadh."
    override val fastRest = "Déan do scíth le linn troscaidh" to
        "Tá an siúcra ceart go leor, ach d'fhéadfadh siúl le linn troscaidh é a ísliú. Coinnigh do shiúlóid " +
        "go dtí tar éis duit ithe."
}
