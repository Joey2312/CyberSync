package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo

/** The search box on album and artist pages. Drawn on their always-dark backgrounds, so white text. */
@Composable
fun InPageSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder, style = typo().bodyMedium, color = Color.White.copy(alpha = 0.5f)) },
        leadingIcon = { Icon(SimpIcons.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(SimpIcons.Close, contentDescription = "Clear", tint = Color.White)
                }
            }
        },
        textStyle = typo().bodyMedium.copy(color = Color.White),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Whether [query] matches a track's title or any of its artists, ignoring case. */
fun matchesTrack(
    query: String,
    title: String,
    artists: List<String>,
): Boolean = query.isBlank() || title.contains(query.trim(), true) || artists.any { it.contains(query.trim(), true) }
