package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatType
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollSheet(
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>, allowMultiple: Boolean) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var allowMultiple by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Nova Enquete", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = question,
                onValueChange = { if (it.length <= 240) question = it },
                label = { Text("Pergunta da enquete") },
                placeholder = { Text("Ex: Qual tema da nossa próxima live HD?") },
                modifier = Modifier.fillMaxWidth().testTag("poll_question_input")
            )
            Spacer(Modifier.height(12.dp))
            options.forEachIndexed { idx, opt ->
                OutlinedTextField(
                    value = opt,
                    onValueChange = { if (it.length <= 80) options[idx] = it },
                    label = { Text("Opção ${idx + 1}") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }
            if (options.size < 6) {
                OutlinedButton(
                    onClick = { options.add("") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar opção (${options.size}/6)")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Permitir múltiplas respostas", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onCreatePoll(question, options.toList(), allowMultiple)
                    onDismiss()
                },
                enabled = question.isNotBlank() && options.count { it.isNotBlank() } >= 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_poll_button")
            ) {
                Text("Enviar Enquete", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventSheet(
    onDismiss: () -> Unit,
    onCreateEvent: (title: String, dateTime: String, location: String, description: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("Sexta, 20:00") }
    var location by remember { mutableStateOf("Chamada de Vídeo HD ZapFlow") }
    var description by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("Criar Evento", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Título do evento") },
                placeholder = { Text("Ex: Encontro da Comunidade 2026") },
                modifier = Modifier.fillMaxWidth().testTag("event_title_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = dateTime,
                onValueChange = { if (it.length <= 80) dateTime = it },
                label = { Text("Data e horário") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = location,
                onValueChange = { if (it.length <= 160) location = it },
                label = { Text("Local ou Link da Chamada HD") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 400) description = it },
                label = { Text("Detalhes (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onCreateEvent(title, dateTime, location, description)
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_event_button")
            ) {
                Text("Publicar Evento com RSVP", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateChatOrSupergroupSheet(
    defaultType: ChatType = ChatType.SUPERGROUP,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        chatType: ChatType,
        emoji: String,
        colorHex: String,
        description: String,
        memberCount: Long,
        maxMembers: Long,
        slowModeSeconds: Long,
        topics: List<String>,
        publishPublic: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(defaultType) }
    var emoji by remember { mutableStateOf(if (defaultType == ChatType.SUPERGROUP) "🚀" else "💬") }
    var capacitySlider by remember { mutableFloatStateOf(2500f) }
    var slowModeSeconds by remember { mutableIntStateOf(0) }
    var publishPublic by remember { mutableStateOf(defaultType == ChatType.SUPERGROUP) }
    var topicsText by remember { mutableStateOf("Geral, Avisos, Mídia, Enquetes") }

    val emojis = listOf("💬", "🚀", "🌐", "🎧", "🎮", "⚡", "🔥", "🏆")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Nova Conversa ou Supergrupo", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedType == ChatType.DIRECT,
                    onClick = { selectedType = ChatType.DIRECT; publishPublic = false; emoji = "💬" },
                    label = { Text("Contato") }
                )
                FilterChip(
                    selected = selectedType == ChatType.SUPERGROUP,
                    onClick = { selectedType = ChatType.SUPERGROUP; emoji = "🚀" },
                    label = { Text("Supergrupo 1k+") }
                )
                FilterChip(
                    selected = selectedType == ChatType.CHANNEL,
                    onClick = { selectedType = ChatType.CHANNEL; emoji = "📢" },
                    label = { Text("Canal") }
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text(if (selectedType == ChatType.DIRECT) "Nome do contato" else "Nome do grupo / canal") },
                placeholder = { Text("Ex: Comunidade Tech Brasil") },
                modifier = Modifier.fillMaxWidth().testTag("create_chat_title_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 240) description = it },
                label = { Text("Descrição / Regras") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Text("Ícone do grupo", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                emojis.forEach { item ->
                    FilterChip(
                        selected = emoji == item,
                        onClick = { emoji = item },
                        label = { Text(item) }
                    )
                }
            }

            if (selectedType == ChatType.SUPERGROUP || selectedType == ChatType.CHANNEL) {
                val cap = capacitySlider.roundToInt()
                Text(
                    text = "Capacidade do Supergrupo: $cap membros (1.000+ garantido)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = capacitySlider,
                    onValueChange = { capacitySlider = it },
                    valueRange = 1000f..10000f,
                    steps = 8
                )
                OutlinedTextField(
                    value = topicsText,
                    onValueChange = { topicsText = it },
                    label = { Text("Tópicos internos (separados por vírgula)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("Modo Lento (Anti-Spam)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 10 to "10s", 30 to "30s", 60 to "1m").forEach { (sec, lbl) ->
                        FilterChip(
                            selected = slowModeSeconds == sec,
                            onClick = { slowModeSeconds = sec },
                            label = { Text(lbl) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Supergrupo Público em Tempo Real", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Permite outros usuários entrarem e interagirem ao vivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = publishPublic, onCheckedChange = { publishPublic = it })
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val maxCap = if (selectedType == ChatType.DIRECT) 2L else capacitySlider.roundToInt().toLong()
                    val initialCount = if (selectedType == ChatType.DIRECT) 2L else 1250L
                    val colorHex = when (selectedType) {
                        ChatType.SUPERGROUP -> "#0EA5E9"
                        ChatType.CHANNEL -> "#F59E0B"
                        else -> "#00A86B"
                    }
                    val topics = topicsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onCreate(
                        title,
                        selectedType,
                        emoji,
                        colorHex,
                        description,
                        initialCount,
                        maxCap,
                        slowModeSeconds.toLong(),
                        topics,
                        publishPublic
                    )
                    onDismiss()
                },
                enabled = title.trim().length >= 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_create_chat_button")
            ) {
                Text("Criar Agora", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleMessageSheet(
    initialText: String,
    onDismiss: () -> Unit,
    onSchedule: (text: String, delayMinutes: Int, viewOnce: Boolean) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var delayMinutes by remember { mutableIntStateOf(5) }
    var viewOnce by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ScheduleSend, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Agendar & Visualização Única", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Mensagem") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text("Enviar em:", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                listOf(1 to "1 min", 5 to "5 min", 30 to "30 min", 60 to "1 hora").forEach { (min, label) ->
                    FilterChip(
                        selected = delayMinutes == min,
                        onClick = { delayMinutes = min },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Modo Visualização Única (1x)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = viewOnce, onCheckedChange = { viewOnce = it })
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSchedule(text, delayMinutes, viewOnce)
                    onDismiss()
                },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Agendar Envio", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
