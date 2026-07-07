package com.example.location

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.DesignTokens

@Composable
fun CityPickerDialog(
  onDismissRequest: () -> Unit,
  onCitySelected: (CityInfo) -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }

  val filteredCities = remember(searchQuery) {
    if (searchQuery.isBlank()) {
      CitySelector.majorCities
    } else {
      CitySelector.majorCities.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
          it.country.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  Dialog(onDismissRequest = onDismissRequest) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .height(450.dp)
        .testTag("city_picker_dialog"),
      shape = RoundedCornerShape(DesignTokens.Radius.Large),
      colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
      border = DesignTokens.CardStroke
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(DesignTokens.Spacing.Medium)
      ) {
        Text(
          text = "Select Location",
          style = DesignTokens.Typography.SectionTitle,
          modifier = Modifier.padding(bottom = DesignTokens.Spacing.Small)
        )

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search city or country...", color = DesignTokens.Colors.SecondaryText) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              tint = DesignTokens.Colors.SecondaryText
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("city_search_input")
            .padding(bottom = DesignTokens.Spacing.Medium),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DesignTokens.Colors.PrimaryGold,
            unfocusedBorderColor = DesignTokens.Colors.Divider,
            focusedTextColor = DesignTokens.Colors.PrimaryText,
            unfocusedTextColor = DesignTokens.Colors.PrimaryText
          ),
          singleLine = true
        )

        Text(
          text = "PRESETS",
          style = DesignTokens.Typography.Caption,
          color = DesignTokens.Colors.SecondaryGold,
          modifier = Modifier.padding(bottom = DesignTokens.Spacing.Tiny)
        )

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
          items(filteredCities) { city ->
            CityListItem(
              city = city,
              onClick = {
                onCitySelected(city)
                onDismissRequest()
              }
            )
          }
          if (filteredCities.isEmpty()) {
            item {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 32.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "No cities found",
                  style = DesignTokens.Typography.Body,
                  color = DesignTokens.Colors.SecondaryText
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

        TextButton(
          onClick = onDismissRequest,
          modifier = Modifier.align(Alignment.End)
        ) {
          Text("Cancel", color = DesignTokens.Colors.PrimaryGold)
        }
      }
    }
  }
}

@Composable
fun CityListItem(
  city: CityInfo,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("city_item_${city.name.lowercase()}")
      .clickable(onClick = onClick)
      .padding(vertical = DesignTokens.Spacing.Normal, horizontal = DesignTokens.Spacing.Tiny),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column {
      Text(
        text = city.name,
        style = DesignTokens.Typography.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        color = DesignTokens.Colors.PrimaryText
      )
      Text(
        text = city.country,
        style = DesignTokens.Typography.Caption,
        color = DesignTokens.Colors.SecondaryText
      )
    }
  }
}
