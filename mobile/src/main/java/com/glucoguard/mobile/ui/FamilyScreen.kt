package com.glucoguard.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.EmergencyContact
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.Sos

@Composable
fun FamilyScreen(repository: GlucoseRepository) {
    val s = LocalStrings.current
    val store = repository.contacts
    val contacts by store.contacts.collectAsStateWithLifecycle()
    val patientName by store.patientName.collectAsStateWithLifecycle()
    val history by repository.sos.history.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(s.familyTitle, subtitle = "SOS")
            GGCard(background = Brand.RedSoft, border = Brand.RedSoft, modifier = Modifier.padding(top = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Sos, Color.White, Brand.Red)
                    Spacer(Modifier.width(14.dp))
                    Text(s.familyIntro(Sos.WAIT_SECONDS), style = MaterialTheme.typography.bodyMedium, color = Brand.Ink)
                }
            }
        }
        item {
            GGCard(background = Brand.TealSoft, border = Brand.TealSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.MarkChatRead, Color.White, Brand.Teal)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(s.checkInTitle, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                        Text(s.checkInInfo, style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = patientName,
                onValueChange = store::setPatientName,
                label = { Text(s.patientName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Rounded.Person, null) },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            )
        }
        items(contacts, key = { it.name + it.phone }) { contact ->
            GGCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Brand.BlueSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(contact.name.take(1).uppercase(), color = Brand.Blue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                        Text(contact.phone, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
                    }
                    IconButton(onClick = { store.remove(contact) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = s.remove, tint = Brand.Muted)
                    }
                }
            }
        }
        if (contacts.isEmpty()) {
            item { Text(s.noContacts, color = Color(0xFFB71C1C)) }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showAdd = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.Teal),
                ) {
                    Icon(Icons.Rounded.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.addContact)
                }
                OutlinedButton(
                    onClick = { status = repository.sos.sendTestSms() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Sms, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.sendTestSms)
                }
            }
            status?.let { Text(it, modifier = Modifier.padding(top = 4.dp)) }
        }
        if (history.isNotEmpty()) {
            item { Text(s.sosHistory, style = MaterialTheme.typography.titleMedium) }
            items(history) { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (showAdd) {
        AddContactDialog(
            onDismiss = { showAdd = false },
            onAdd = {
                store.add(it)
                showAdd = false
            },
        )
    }
}

@Composable
private fun AddContactDialog(onDismiss: () -> Unit, onAdd: (EmergencyContact) -> Unit) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    val phoneValid = phone.trim().matches(Regex("""^\+?[0-9 ]{6,15}$"""))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addFamilyContact) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(s.contactName) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                )
                OutlinedTextField(
                    phone,
                    { phone = it },
                    label = { Text(s.mobileNumber) },
                    singleLine = true,
                    isError = phone.isNotEmpty() && !phoneValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, autoCorrectEnabled = false),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phoneValid,
                onClick = { onAdd(EmergencyContact(name.trim(), phone.replace(" ", "").trim())) },
            ) { Text(s.add) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
