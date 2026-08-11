package com.example.ui.summary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.home.DaySummary
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.DesignTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
  viewModel: HomeViewModel,
  modifier: Modifier = Modifier
) {
  val last7Days by viewModel.last7DaysSummary.collectAsState()
  var selectedDay by remember { mutableStateOf<DaySummary?>(null) }

  // Set the default selected day to today (the last day in the list)
  LaunchedEffect(last7Days) {
    if (selectedDay == null && last7Days.isNotEmpty()) {
      selectedDay = last7Days.last()
    } else if (last7Days.isNotEmpty()) {
      // Keep it synced in case data refreshed
      selectedDay = last7Days.find { it.dateString == selectedDay?.dateString } ?: last7Days.last()
    }
  }

  val avgProgress = remember(last7Days) {
    if (last7Days.isNotEmpty()) {
      last7Days.map { it.progressPercentage }.average().let { kotlin.math.round(it).toInt() }
    } else {
      0
    }
  }

  val totalHasanatWindow = remember(last7Days) {
    last7Days.sumOf { day ->
      val base = day.prayerRecords.values.sumOf { it.hasanatEarned }
      // add streak / completion bonuses
      val completedCore = day.prayerRecords.values.filter { 
        it.prayerName in listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA") && 
        (it.status == "DONE_ON_TIME" || it.status == "DONE_LATE") 
      }
      var bonus = 0
      if (completedCore.size == 5) {
        bonus += 50
        if (completedCore.all { it.status == "DONE_ON_TIME" }) {
          bonus += 100
        }
      }
      base + bonus
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.summary_title),
            style = DesignTokens.Typography.CurrentPrayerHeader.copy(fontSize = 24.sp),
            color = DesignTokens.Colors.PrimaryGold
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = DesignTokens.Colors.Background,
          titleContentColor = DesignTokens.Colors.PrimaryGold
        )
      )
    },
    containerColor = DesignTokens.Colors.Background,
    modifier = modifier
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = DesignTokens.Spacing.Medium),
      verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Medium),
      contentPadding = PaddingValues(bottom = DesignTokens.Spacing.Huge)
    ) {
      
      // KPI / Card Summary Section
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
          border = DesignTokens.CardStroke,
          shape = RoundedCornerShape(DesignTokens.Radius.Large)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(DesignTokens.Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Medium)
          ) {
            // Circular Indicator or Glow Indicator for Average
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(72.dp)
                .background(DesignTokens.Colors.Background, CircleShape)
                .border(2.dp, DesignTokens.Colors.PrimaryGold, CircleShape)
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "$avgProgress%",
                  style = DesignTokens.Typography.SectionTitle.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = DesignTokens.Colors.PrimaryGold
                  )
                )
                Text(
                  text = "AVG",
                  style = DesignTokens.Typography.Caption.copy(fontSize = 8.sp),
                  color = DesignTokens.Colors.SecondaryText
                )
              }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.weekly_avg),
                style = DesignTokens.Typography.SectionTitle,
                color = DesignTokens.Colors.PrimaryText
              )
              Text(
                text = "Earned $totalHasanatWindow★ in past 7 days",
                style = DesignTokens.Typography.Body,
                color = DesignTokens.Colors.SecondaryText
              )
              
              Spacer(modifier = Modifier.height(DesignTokens.Spacing.Tiny))
              
              val motivationalMsg = when {
                avgProgress >= 90 -> "MashaAllah! Outstanding spiritual devotion!"
                avgProgress >= 70 -> "Alhamdulillah! Solid consistency. Keep striving!"
                avgProgress >= 50 -> "Keep it up! Every prayer on time is a step closer."
                else -> "Take small steps to log and perform prayers on time."
              }
              
              Text(
                text = motivationalMsg,
                style = DesignTokens.Typography.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = DesignTokens.Colors.PrimaryGold
              )
            }
          }
        }
      }

      // 7-day Bar Chart Section
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
          border = DesignTokens.CardStroke,
          shape = RoundedCornerShape(DesignTokens.Radius.Large)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(DesignTokens.Spacing.Medium)
          ) {
            Text(
              text = stringResource(R.string.summary_7_days),
              style = DesignTokens.Typography.SectionTitle,
              color = DesignTokens.Colors.PrimaryText
            )
            
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Large))

            // Bar chart row
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = DesignTokens.Spacing.Tiny),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom
            ) {
              last7Days.forEach { daySummary ->
                val isSelected = selectedDay?.dateString == daySummary.dateString
                
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .weight(1f)
                    .clickable { selectedDay = daySummary }
                ) {
                  // Value label
                  Text(
                    text = "${daySummary.progressPercentage}%",
                    style = DesignTokens.Typography.Caption.copy(
                      fontSize = 9.sp,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
                    modifier = Modifier.padding(bottom = DesignTokens.Spacing.Tiny)
                  )

                  // Bar Column
                  val barHeightFraction = (daySummary.progressPercentage / 100f).coerceIn(0.04f, 1f)
                  Box(
                    modifier = Modifier
                      .fillMaxHeight(0.7f) // leave space for labels
                      .fillMaxWidth(0.55f)
                      .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                      .background(
                        brush = Brush.verticalGradient(
                          colors = if (isSelected) {
                            listOf(DesignTokens.Colors.PrimaryGold, DesignTokens.Colors.SecondaryGold)
                          } else {
                            listOf(
                              DesignTokens.Colors.SecondaryText.copy(alpha = 0.5f),
                              DesignTokens.Colors.Divider
                            )
                          }
                        )
                      )
                      .then(
                        if (isSelected) {
                          Modifier.border(
                            1.dp,
                            DesignTokens.Colors.PrimaryText,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                          )
                        } else Modifier
                      )
                  )
                  
                  Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

                  // Weekday Label
                  Text(
                    text = daySummary.dayOfWeek,
                    style = DesignTokens.Typography.Caption.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 10.sp
                    ),
                    color = if (isSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText
                  )
                }
              }
            }
          }
        }
      }

      // Detailed Prayer Log Section for Selected Day
      selectedDay?.let { summary ->
        item {
          Crossfade(
            targetState = summary,
            animationSpec = tween(DesignTokens.Animation.TransitionDurationMillis),
            label = "SelectedDayDetailsTransition"
          ) { currentSummary ->
            Column(
              verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Medium),
              modifier = Modifier.fillMaxWidth()
            ) {
              val formattedDate = currentSummary.dateLabel // E.g. "Jul 7"
              Text(
                text = stringResource(R.string.prayer_details, formattedDate),
                style = DesignTokens.Typography.SectionTitle,
                color = DesignTokens.Colors.PrimaryGold,
                modifier = Modifier.padding(vertical = DesignTokens.Spacing.Tiny)
              )

              val corePrayers = listOf(
                Triple("FAJR", R.string.fajr, Icons.Outlined.Bedtime),
                Triple("DHUHR", R.string.dhuhr, Icons.Outlined.WbSunny),
                Triple("ASR", R.string.asr, Icons.Outlined.WbSunny),
                Triple("MAGHRIB", R.string.maghrib, Icons.Outlined.WbSunny),
                Triple("ISHA", R.string.isha, Icons.Outlined.Bedtime)
              )

              corePrayers.forEach { (prayerKey, nameResId, icon) ->
                val record = currentSummary.prayerRecords[prayerKey]
                val status = record?.status ?: "PENDING"
                
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
                  border = DesignTokens.CardStroke,
                  shape = RoundedCornerShape(DesignTokens.Radius.Medium)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(DesignTokens.Spacing.Medium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Normal)
                    ) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = DesignTokens.Colors.SecondaryText,
                        modifier = Modifier.size(20.dp)
                      )
                      Text(
                        text = stringResource(nameResId),
                        style = DesignTokens.Typography.SectionTitle.copy(fontSize = 15.sp),
                        color = DesignTokens.Colors.PrimaryText
                      )
                    }

                    // Status indicator chip
                    val (statusText, statusColor, statusIcon) = when (status) {
                      "DONE_ON_TIME" -> Triple(
                        stringResource(R.string.on_time), 
                        DesignTokens.Colors.PrimaryGold, 
                        Icons.Filled.Star
                      )
                      "DONE_LATE" -> Triple(
                        stringResource(R.string.late), 
                        DesignTokens.Colors.Warning, 
                        Icons.Outlined.Schedule
                      )
                      "MISSED" -> Triple(
                        stringResource(R.string.missed), 
                        Color(0xFFE57373), 
                        Icons.Outlined.Cancel
                      )
                      else -> Triple(
                        stringResource(R.string.pending), 
                        DesignTokens.Colors.SecondaryText, 
                        Icons.Outlined.HourglassEmpty
                      )
                    }

                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Tiny),
                      modifier = Modifier
                        .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(DesignTokens.Radius.Full))
                        .padding(horizontal = DesignTokens.Spacing.Normal, vertical = DesignTokens.Spacing.Tiny)
                    ) {
                      Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                      )
                      Text(
                        text = statusText,
                        style = DesignTokens.Typography.Caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = statusColor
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
  }
}
