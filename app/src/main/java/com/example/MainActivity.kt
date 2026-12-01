package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SsccScannerScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SsccScannerScreen() {
    val context = LocalContext.current
    val activity = context as? Activity

    // 1. State for the 4 Required Data Fields
    var poNumber by remember { mutableStateOf("") }
    var ssccNumber by remember { mutableStateOf("") }
    var scanTimestamp by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("Normal") }

    // UI States
    var conditionExpanded by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    val conditionOptions = listOf("Normal", "Damaged")

    // Configure Google ML Kit Barcode Scanner (Auto-zoom enabled for small carton labels)
    val scannerOptions = remember {
        GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_CODE_128, // Standard for GS1-128 / SSCC
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_QR_CODE
            )
            .enableAutoZoom()
            .build()
    }
    val scanner = remember { GmsBarcodeScanning.getClient(context, scannerOptions) }

    // Helper: Get current device local date and time
    fun getCurrentLocalTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }

    // Helper: Build XML String from the 4 fields
    fun generateXmlPayload(): String {
        // Escape basic XML special characters in PO number
        val safePo = poNumber.trim()
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <CartonScan>
                <PONumber>$safePo</PONumber>
                <SSCCNumber>${ssccNumber.trim()}</SSCCNumber>
                <ScanTimestamp>$scanTimestamp</ScanTimestamp>
                <Condition>$condition</Condition>
            </CartonScan>
        """.trimIndent()
    }

    // Trigger Barcode Camera Scanner
    fun startBarcodeScan() {
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val rawValue = barcode.rawValue ?: ""
                // Strip GS1 FNC1/AI (00) prefix if present, or keep raw value
                ssccNumber = rawValue
                scanTimestamp = getCurrentLocalTimestamp()
                showSuccessDialog = true
            }
            .addOnCanceledListener {
                Toast.makeText(context, "Scan cancelled", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Scanner error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }

    // Function 1: Pop-up Confirmation Dialog ("Scanning is successful")
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(40.dp)
                )
            },
            title = { Text("Scanning is successful", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SSCC: $ssccNumber", fontWeight = FontWeight.SemiBold)
                    Text("Time: $scanTimestamp", fontSize = 13.sp, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(onClick = { showSuccessDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Carton SSCC Scanner", fontWeight = FontWeight.Bold) },
                actions = {
                    // Exit Button in Top Bar
                    TextButton(onClick = { activity?.finishAffinity() }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Exit", tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Exit", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // FIELD 1: PO Number / Reference Number
            OutlinedTextField(
                value = poNumber,
                onValueChange = { poNumber = it },
                label = { Text("1. PO Number / Reference Number") },
                placeholder = { Text("Enter PO or Ref #") },
                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // FIELD 2: SSCC Number + Scan Button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ssccNumber,
                    onValueChange = {
                        ssccNumber = it
                        // Auto-fill timestamp if typed manually and timestamp is blank
                        if (scanTimestamp.isEmpty() && it.isNotEmpty()) {
                            scanTimestamp = getCurrentLocalTimestamp()
                        }
                    },
                    label = { Text("2. SSCC Number") },
                    placeholder = { Text("Scan barcode or type 18-digit SSCC") },
                    leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { startBarcodeScan() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Scan")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Carton SSCC Barcode", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // FIELD 3: Date and Time of Scanning (Local Device Time)
            OutlinedTextField(
                value = scanTimestamp,
                onValueChange = {},
                readOnly = true,
                label = { Text("3. Date & Time of Scanning (Local)") },
                placeholder = { Text("Auto-captured upon scan") },
                leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            // FIELD 4: Condition List Box (Normal or Damaged)
            ExposedDropdownMenuBox(
                expanded = conditionExpanded,
                onExpandedChange = { conditionExpanded = !conditionExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = condition,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("4. Condition") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = conditionExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = conditionExpanded,
                    onDismissRequest = { conditionExpanded = false }
                ) {
                    conditionOptions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    color = if (option == "Damaged") Color(0xFFC62828) else Color.Unspecified,
                                    fontWeight = if (option == "Damaged") FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                condition = option
                                conditionExpanded = false
                            }
                        )
                    }
                }
            }

            // Live XML Preview Box (Helpful for verification before transmitting)
            if (ssccNumber.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "XML Payload Preview:",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = generateXmlPayload(),
                            color = Color(0xFF38BDF8),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // ACTION BUTTONS: Transmit & Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // FUNCTION 2: Transmit XML to Another Application
                Button(
                    onClick = {
                        if (poNumber.isBlank() || ssccNumber.isBlank()) {
                            Toast.makeText(context, "Please enter PO Number and scan SSCC first.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val xmlData = generateXmlPayload()

                        // Transmit XML via Android Intent to any receiving app (WMS, Email, ERP, Messaging, etc.)
                        val transmitIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/xml"
                            putExtra(Intent.EXTRA_SUBJECT, "SSCC Scan - PO: $poNumber - SSCC: $ssccNumber")
                            putExtra(Intent.EXTRA_TEXT, xmlData)
                        }
                        val chooser = Intent.createChooser(transmitIntent, "Transmit XML Data To...")
                        try {
                            context.startActivity(chooser)
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, "No app available to receive XML", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Transmit")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Transmit", fontWeight = FontWeight.Bold)
                }

                // FUNCTION 3: Next Carton Box
                OutlinedButton(
                    onClick = {
                        // Keep PO Number so worker doesn't retype it for the same shipment!
                        ssccNumber = ""
                        scanTimestamp = ""
                        condition = "Normal"
                        Toast.makeText(context, "Ready for next carton", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Next", fontWeight = FontWeight.Bold)
                }
            }

            // Bottom Exit Button
            OutlinedButton(
                onClick = { activity?.finishAffinity() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = "Exit App")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Exit Application", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}