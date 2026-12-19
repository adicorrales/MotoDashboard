package adco.motodashboard.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import adco.motodashboard.widgets.MediaNotificationListener
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import adco.motodashboard.data.DashboardSettings
import adco.motodashboard.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    settings: DashboardSettings,
    onAccentColorChanged: (Int) -> Unit,
    onWidgetToggled: (String, Boolean) -> Unit,
    onSpeedDialChanged: (Int, String, String) -> Unit,
    onCompassModeChanged: (String) -> Unit,
    onCompassOffsetChanged: (Int) -> Unit,
    onWeatherPopRefreshChanged: (Int) -> Unit,
    onHibernationToggled: (Boolean) -> Unit,
    onMotoBtChanged: (String?) -> Unit,
    onMapZoomChanged: (Int) -> Unit,
    onForceServiceStart: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Widgets", "Theme", "Speed Dials", "Connection", "Navigation")

    val widgetNames = mapOf(
        "speedometer" to "Speedometer & Trip Meter",
        "map" to "GPS Map & Waypoint",
        "media" to "Media Player Controls",
        "clock" to "Big Digital Clock & Ride Timer",
        "weather" to "Weather & Altitude",
        "compass" to "Heading Compass & G-Force",
        "battery" to "Vehicle & Phone Battery Status",
        "speed_dial" to "Emergency Speed Dial",
        "rider_info" to "Rider Profile & Trip Stats"
    )

    val widgetIcons = mapOf(
        "speedometer" to Icons.Rounded.Speed,
        "map" to Icons.Rounded.Map,
        "media" to Icons.Rounded.PlayArrow,
        "clock" to Icons.Rounded.Schedule,
        "weather" to Icons.Rounded.WbSunny,
        "compass" to Icons.Rounded.Explore,
        "battery" to Icons.Rounded.BatteryFull,
        "speed_dial" to Icons.Rounded.Phone,
        "rider_info" to Icons.Rounded.Person
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Moto Dashboard Hub", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        icon = {
                            when (index) {
                                0 -> Icon(Icons.Rounded.Dashboard, contentDescription = title)
                                1 -> Icon(Icons.Rounded.Palette, contentDescription = title)
                                2 -> Icon(Icons.Rounded.Phone, contentDescription = title)
                                3 -> Icon(Icons.Rounded.Bluetooth, contentDescription = title)
                                else -> Icon(Icons.Rounded.Explore, contentDescription = title)
                            }
                        },
                        label = { Text(title) },
                        selected = selectedTab == index,
                        onClick = { selectedTab = index }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                0 -> WidgetsTab(settings, widgetNames, widgetIcons, onWidgetToggled)
                1 -> ThemeTab(settings.accentColor, onAccentColorChanged)
                2 -> SpeedDialTab(settings, onSpeedDialChanged)
                3 -> ConnectionTab(settings, onHibernationToggled, onMotoBtChanged, onForceServiceStart)
                4 -> NavigationTab(settings, onCompassModeChanged, onCompassOffsetChanged, onMapZoomChanged)
            }
        }
    }
}

@Composable
fun WidgetsTab(
    settings: DashboardSettings,
    widgetNames: Map<String, String>,
    widgetIcons: Map<String, ImageVector>,
    onWidgetToggled: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Configure 10 Dashboard Widgets",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Enable or disable individual modules on your chopper dashboard layout.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(settings.widgetsEnabled.entries.toList()) { (id, enabled) ->
            val name = widgetNames[id] ?: id
            val icon = widgetIcons[id] ?: Icons.Rounded.Widgets

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (enabled) "Active on Dashboard" else "Hidden",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onWidgetToggled(id, it) }
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeTab(currentAccent: Int, onAccentColorChanged: (Int) -> Unit) {
    val colors = listOf(
        Pair("Electric Blue", 0xFF00D2FF.toInt()),
        Pair("Neon Orange", 0xFFFF6B00.toInt()),
        Pair("Neon Amber", 0xFFFFB300.toInt()),
        Pair("Toxic Green", 0xFF10B981.toInt()),
        Pair("Hot Pink", 0xFFEC4899.toInt()),
        Pair("Electric Violet", 0xFF8B5CF6.toInt())
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Theme and accent color",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Select your ride's accent illumination. The app maintains a sleek midnight charcoal finish with high-contrast glowing accents.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(colors) { (name, colorInt) ->
            val isSelected = currentAccent == colorInt
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAccentColorChanged(colorInt) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(colorInt))
                                .border(2.dp, Color.White, CircleShape)
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedDialTab(settings: DashboardSettings, onSpeedDialChanged: (Int, String, String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Emergency Speed Dial Contacts",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Configure up to 3 quick-call contacts for emergency roadside or riding buddy access.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(settings.speedDialContacts) { contact ->
            var name by remember(contact.name) { mutableStateOf(contact.name) }
            var phone by remember(contact.phone) { mutableStateOf(contact.phone) }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Speed Dial Slot ${contact.name.lastOrNull() ?: contact.hashCode()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            onSpeedDialChanged(contact.hashCode(), name, phone)
                        },
                        label = { Text("Contact Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            onSpeedDialChanged(contact.hashCode(), name, phone)
                        },
                        label = { Text("Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        }
    }
}

@Composable
fun NavigationTab(
    settings: DashboardSettings,
    onCompassModeChanged: (String) -> Unit,
    onCompassOffsetChanged: (Int) -> Unit,
    onMapZoomChanged: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Navigation",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Compass and map settings. The compass assumes the phone screen faces you while riding (the bike's forward direction is the back of the phone).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Display mode
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Display mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf(
                            "cardinal" to "Cardinal (N/NE)",
                            "degrees" to "Degrees (0–359)"
                        ).forEach { (mode, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable { onCompassModeChanged(mode) }
                            ) {
                                RadioButton(
                                    selected = settings.compassDisplayMode == mode,
                                    onClick = { onCompassModeChanged(mode) }
                                )
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Manual calibration offset
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Manual calibration offset",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Current correction: ${settings.compassOffsetDegrees}°",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = settings.compassOffsetDegrees.toFloat(),
                        onValueChange = { onCompassOffsetChanged(it.roundToInt()) },
                        valueRange = -180f..180f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("-180°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("0°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+180°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-5, -1, 1, 5).forEach { step ->
                            OutlinedButton(
                                onClick = { onCompassOffsetChanged((settings.compassOffsetDegrees + step).coerceIn(-180, 180)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (step > 0) "+$step°" else "$step°")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onCompassOffsetChanged(0) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset to 0°")
                    }
                }
            }
        }

        // Map tile zoom level
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Map Tile Zoom",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Detail level of the map tiles (not the widget size)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val zoomLevels = listOf(
                        13 to "City (13)",
                        14 to "Neighborhood (14)",
                        15 to "Streets (15)",
                        16 to "Detailed (16)",
                        17 to "Very detailed (17)",
                        18 to "Maximum (18)"
                    )
                    zoomLevels.forEach { (zoom, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMapZoomChanged(zoom) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = settings.mapZoomLevel == zoom,
                                onClick = { onMapZoomChanged(zoom) }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionTab(
    settings: DashboardSettings,
    onHibernationToggled: (Boolean) -> Unit,
    onMotoBtChanged: (String?) -> Unit,
    onForceServiceStart: () -> Unit = {}
) {
    val context = LocalContext.current
    val bluetoothAdapter = remember {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager)
            ?.adapter
    }
    val pairedDevices = remember {
        try { bluetoothAdapter?.bondedDevices?.toList() ?: emptyList() } catch (_: SecurityException) { emptyList() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Moto Connection",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Configure when the dashboard activates. The service auto-starts when your motorcycle Bluetooth is connected AND the device is charging. It stops completely when either condition is lost, ensuring zero battery drain when not riding.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Hibernation toggle
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-start Dashboard",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.hibernationEnabled)
                                "Starts when BT + charging, stops when either is lost"
                            else
                                "Manual control only (no auto-start/stop)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.hibernationEnabled,
                        onCheckedChange = { onHibernationToggled(it) }
                    )
                }
            }
        }

        // Force service start button
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Button(
                    onClick = { onForceServiceStart() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Force Start Service (Testing)")
                }
            }
        }

        // Battery optimization exemption (Samsung may kill the FGS otherwise)
        item {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val alreadyExempt = pm.isIgnoringBatteryOptimizations(context.packageName)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Keep dashboard alive",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (alreadyExempt)
                            "Background use is unrestricted — the service will keep running while riding."
                        else
                            "Samsung may stop the dashboard in the background, freezing the widgets. Allow unrestricted background use to prevent this.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!alreadyExempt) {
                        Button(
                            onClick = { requestIgnoreBatteryOptimizations(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                Icons.Rounded.BatteryFull,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Disable battery optimization")
                        }
                    }
                }
            }
        }

        // Notification access for now-playing title/artist
        item {
            val accessGranted = isNotificationAccessGranted(context)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Now playing (song & artist)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (accessGranted)
                            "Notification access is enabled — the Media widget will show the current song and artist."
                        else
                            "Grant notification access so the Media widget can show the current song title and artist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (accessGranted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF00FF88),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                "Enabled",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF00FF88)
                            )
                        }
                    } else {
                        Button(
                            onClick = { openNotificationAccess(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grant notification access")
                        }
                    }
                }
            }
        }

        // BT device picker
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Motorcycle Bluetooth",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = settings.motoBtAddress?.let { addr ->
                                    pairedDevices.firstOrNull { it.address == addr }?.name ?: addr
                                } ?: "Not configured",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (settings.hibernationEnabled) {
                        if (pairedDevices.isEmpty()) {
                            Text(
                                text = "No paired devices found. Pair your motorcycle Bluetooth in phone settings first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                text = "Select your motorcycle BT device:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            pairedDevices.forEach { device ->
                                val isSelected = settings.motoBtAddress == device.address
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onMotoBtChanged(device.address) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onMotoBtChanged(device.address) }
                                    )
                                    Column {
                                        Text(
                                            text = device.name ?: "Unknown",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = device.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Status explanation
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "How it works",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• ON: BT communicator connected + device charging → GPS, compass, weather all active, widgets refresh every 30s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• OFF: BT disconnected or charger unplugged → service stops completely, zero battery drain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Widgets always respond to taps (Speed Dial, Tasker, Media, Compass toggle) even when service is off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun requestIgnoreBatteryOptimizations(context: Context) {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    if (pm.isIgnoringBatteryOptimizations(context.packageName)) return
    try {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Fallback: open the generic battery-optimization list.
        try {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (_: Exception) {
        }
    }
}

private fun openNotificationAccess(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        } catch (_: Exception) {
        }
    }
}

private fun isNotificationAccessGranted(context: Context): Boolean {
    val componentName = ComponentName(context, MediaNotificationListener::class.java)
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    return flat.contains(componentName.flattenToString())
}
