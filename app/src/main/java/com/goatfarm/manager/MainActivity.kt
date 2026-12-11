package com.goatfarm.manager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import dagger.hilt.android.AndroidEntryPoint
@AndroidEntryPoint class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);enableEdgeToEdge();FarmReminderWorker.schedule(this);if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED && !getPreferences(0).getBoolean("asked_notifications",false)){getPreferences(0).edit().putBoolean("asked_notifications",true).apply();requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),101)};setContent{FarmLock{FarmScreen()}}}
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FarmScreen(vm:FarmViewModel=viewModel()){
 val state by vm.state.collectAsStateWithLifecycle()
 val theme by vm.theme.collectAsStateWithLifecycle()
 val dark=theme=="dark" || (theme=="system" && isSystemInDarkTheme())
 val colors=if(dark) darkColorScheme(primary=Color(0xFF8DD8C4),background=Color(0xFF101D20)) else lightColorScheme(primary=Color(0xFF17594F),background=Color(0xFFF4F7F6))
 MaterialTheme(colorScheme=colors){
 val nav=rememberNavController()
 val entry by nav.currentBackStackEntryAsState()
 val tabs=listOf("home" to R.string.home,"animals" to R.string.animals,"settings" to R.string.settings)
 Scaffold(topBar={TopAppBar(title={Text(stringResource(R.string.app_name))})},bottomBar={NavigationBar{tabs.forEach{(route,label)->NavigationBarItem(selected=entry?.destination?.route==route,onClick={nav.navigate(route){popUpTo("home"){saveState=true};launchSingleTop=true;restoreState=true}},icon={Text(when(route){"home"->"⌂";"animals"->"◉";else->"⚙"})},label={Text(stringResource(label))})}}}){padding->
 NavHost(nav,"home",Modifier.padding(padding)){
 composable("home"){FarmRecords()}
 composable("animals"){FarmRecords()}
 composable("settings"){Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())){listOf("system" to R.string.system,"light" to R.string.light,"dark" to R.string.dark).forEach{(key,label)->Row{RadioButton(theme==key,{vm.setTheme(key)});Text(stringResource(label),Modifier.padding(top=12.dp))}};HorizontalDivider();FarmLockSettings();HorizontalDivider();FarmCloudSettings();HorizontalDivider();AiSettings();HorizontalDivider();AiChat()}}
 }
 }
 }
}
@Composable private fun Records(state:FarmState,dashboard:Boolean,retry:()->Unit){
 when(state){
 FarmState.Loading->Column(Modifier.padding(24.dp)){CircularProgressIndicator();Text(stringResource(R.string.loading))}
 FarmState.Error->Column(Modifier.padding(24.dp)){Text(stringResource(R.string.error));Button(onClick=retry){Text(stringResource(R.string.retry))}}
 is FarmState.Ready->LazyColumn(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 if(dashboard){item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(24.dp)){Text(stringResource(R.string.total));Text(state.animals.size.toString(),style=MaterialTheme.typography.displayMedium)}}}
 items(listOf(Species.GOAT to R.string.goat,Species.SHEEP to R.string.sheep,Species.CATTLE to R.string.cattle,Species.BUFFALO to R.string.buffalo)){(species,label)->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(20.dp)){Text(stringResource(label),Modifier.weight(1f));Text(state.animals.count{it.species==species.name}.toString())}}}}
 if(state.animals.isEmpty())item{Text(stringResource(R.string.empty),Modifier.padding(12.dp))}
 if(!dashboard)items(state.animals,key={it.uuid}){animal->Text(animal.name)}
 }
 }
}
