package ru.gr05307.kareta05307

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun App(viewModel: GraphicsUI) {
    val blueTheme = lightColorScheme(
        primary = Color(0xFF1B6FC6),
        onPrimary = Color.White,
        secondary = Color(0xFF5FA9E6),
        onSecondary = Color(0xFF08243F),
        surface = Color(0xFFF8FCFF),
        onSurface = Color(0xFF12344F),
        surfaceVariant = Color(0xFFE8F2FF),
        onSurfaceVariant = Color(0xFF335A7D),
        outline = Color(0xFF9EC6EE),
    )

    MaterialTheme(colorScheme = blueTheme) {
        if (viewModel.showDialog){
            AlertDialog(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                text = {
                    Column(verticalArrangement = spacedBy(8.dp)) {
                        OutlinedTextField(
                            viewModel.nameText,
                            {
                                viewModel.nameText = it
                            },
                            singleLine = true,
                            modifier = Modifier.onPreviewKeyEvent {
                                if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                    true
                                } else {
                                    false
                                }
                            },
                            label = { Text("Логин") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF5FAFF),
                                unfocusedContainerColor = Color(0xFFF5FAFF),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                        OutlinedTextField(
                            viewModel.passwordText,
                            {
                                viewModel.passwordText = it
                            },
                            singleLine = true,
                            label = { Text("Пароль") },
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF5FAFF),
                                unfocusedContainerColor = Color(0xFFF5FAFF),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                    }
                },
                onDismissRequest = {
                    viewModel.exit()
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.login(viewModel.nameText.trim(), viewModel.passwordText) }) {
                            Text("Авторизироваться")
                        }
                        Button(onClick = { viewModel.register(viewModel.nameText.trim(), viewModel.passwordText) }) {
                            Text("Зарегистрироваться")
                        }
                    }
                },
                title = {
                    Text(viewModel.dialogMessage)
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFF2F8FF), Color(0xFFE9F3FF), Color(0xFFDEEEFF))
                    )
                )
                .padding(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFFFCFEFF),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 220.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)),
                        color = Color(0xFFF1F7FF),
                        shadowElevation = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Пользователи",
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF1E4E7A),
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = spacedBy(4.dp),
                            ) {
                                // Removed general chat — only private conversations remain
                                items(viewModel.connectedUsers) { user ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp)),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (viewModel.selectedUser == user) Color(0xFF1B6FC6) else Color(0xFFDCEBFF),
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                                .clickable(enabled = user != viewModel.currentUsername) { viewModel.selectUser(user) },
                                            horizontalArrangement = spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = user,
                                                color = if (viewModel.selectedUser == user) Color.White else Color(0xFF143653),
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (viewModel.getUnreadCount(user) > 0) {
                                                Text(
                                                    text = "●",
                                                    color = Color.Red,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .weight(1f)
                    ) {
                        Column {
                            Text(
                                text = "Карета ${viewModel.currentUsername ?: ""}",
                                modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF1E4E7A),
                            )
                            Text(
                                text = when (viewModel.selectedUser) {
                                    null -> "Чат"
                                    else -> "Чат с ${viewModel.selectedUser}"
                                },
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFF1E4E7A),
                            )
                        }

                        if (viewModel.showDialog) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFF1F7FF))
                                    .padding(8.dp),
                            ) {
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFF1F7FF))
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalArrangement = spacedBy(6.dp),
                            ) {
                                items(viewModel.getFilteredMessages()) { message ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start,
                                    ) {
                                        Card(
                                            modifier = Modifier.widthIn(max = 320.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (message.isMine) Color(0xFF1B6FC6) else Color(0xFFDCEBFF),
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = message.author,
                                                    color = if (message.isMine) Color(0xFFEAF4FF) else Color(0xFF325A82),
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                                Spacer(Modifier.size(4.dp))
                                                Text(
                                                    text = message.msg,
                                                    color = if (message.isMine) Color.White else Color(0xFF143653),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = viewModel.messageText,
                                    onValueChange = {
                                        viewModel.messageText = it
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onPreviewKeyEvent { event ->
                                            val enterPressed = event.type == KeyEventType.KeyDown && event.key == Key.Enter
                                            if (enterPressed && !event.isShiftPressed) {
                                                viewModel.sendMessage()
                                                true
                                            } else {
                                                false
                                            }
                                        },
                                    maxLines = 5,
                                    placeholder = { Text("Введите сообщение...") },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFFF5FAFF),
                                        unfocusedContainerColor = Color(0xFFF5FAFF),
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    ),
                                )
                                IconButton(
                                    onClick = { viewModel.sendMessage() },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1B6FC6))
                                ) {
                                    Icon(
                                        Icons.Default.Send,
                                        contentDescription = null,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}