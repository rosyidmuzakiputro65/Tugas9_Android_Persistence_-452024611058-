package com.example.aplikasibusschedule

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.aplikasibusschedule.data.AppDatabase
import com.example.aplikasibusschedule.data.Schedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BusScheduleScreens(@StringRes val title: Int) {
    FullSchedule(title = R.string.full_schedule),
    RouteSchedule(title = R.string.route_schedule)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusScheduleTopAppBar(
    currentScreen: BusScheduleScreens,
    canNavigateBack: Boolean,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = { Text(stringResource(currentScreen.title)) },
        modifier = modifier,
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_button)
                    )
                }
            }
        }
    )
}

@Composable
fun BusScheduleApp(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)
    val busScheduleViewModel: BusScheduleViewModel = viewModel(
        factory = BusScheduleViewModelFactory(db.scheduleDao())
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BusScheduleScreens.FullSchedule.name
    
    val currentScreen = if (currentRoute.startsWith(BusScheduleScreens.RouteSchedule.name)) {
        BusScheduleScreens.RouteSchedule
    } else {
        BusScheduleScreens.FullSchedule
    }

    Scaffold(
        topBar = {
            BusScheduleTopAppBar(
                currentScreen = currentScreen,
                canNavigateBack = navController.previousBackStackEntry != null,
                onNavigateUp = { navController.navigateUp() }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BusScheduleScreens.FullSchedule.name,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BusScheduleScreens.FullSchedule.name) {
                val fullSchedule by busScheduleViewModel.getFullSchedule()
                    .collectAsState(initial = emptyList())
                FullScheduleScreen(
                    busSchedule = fullSchedule,
                    onScheduleClick = { stopName ->
                        navController.navigate(
                            "${BusScheduleScreens.RouteSchedule.name}/$stopName"
                        )
                    }
                )
            }
            composable("${BusScheduleScreens.RouteSchedule.name}/{stopName}") { backStack ->
                val stopName = backStack.arguments?.getString("stopName") ?: ""
                val routeSchedule by busScheduleViewModel.getScheduleFor(stopName)
                    .collectAsState(initial = emptyList())
                RouteScheduleScreen(
                    stopName = stopName,
                    busSchedule = routeSchedule
                )
            }
        }
    }
}

@Composable
fun FullScheduleScreen(
    busSchedule: List<Schedule>,
    onScheduleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BusScheduleList(
        busSchedule = busSchedule,
        onScheduleClick = onScheduleClick,
        modifier = modifier
    )
}

@Composable
fun RouteScheduleScreen(
    stopName: String,
    busSchedule: List<Schedule>,
    modifier: Modifier = Modifier
) {
    BusScheduleList(
        busSchedule = busSchedule,
        onScheduleClick = {},
        modifier = modifier
    )
}

@Composable
fun BusScheduleList(
    busSchedule: List<Schedule>,
    onScheduleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(
            items = busSchedule,
            key = { it.id }
        ) { schedule ->
            BusScheduleItem(
                schedule = schedule,
                onScheduleClick = onScheduleClick
            )
        }
    }
}

@Composable
fun BusScheduleItem(
    schedule: Schedule,
    onScheduleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onScheduleClick(schedule.stopName) }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = schedule.stopName,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = schedule.arrivalTime.toFormattedTime(),
            textAlign = TextAlign.End
        )
    }
}

fun Int.toFormattedTime(): String {
    val simpleDateFormat = SimpleDateFormat("h:mm aa", Locale.US)
    simpleDateFormat.timeZone = TimeZone.getTimeZone("UTC")
    return simpleDateFormat.format(Date(this.toLong() * 1000))
}
