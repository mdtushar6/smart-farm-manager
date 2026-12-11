package com.goatfarm.manager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
sealed interface FarmState {
 data object Loading:FarmState
 data object Error:FarmState
 data class Ready(val animals:List<AnimalRecord>):FarmState
}
@HiltViewModel class FarmViewModel @Inject constructor(private val repo:FarmRepository):ViewModel(){
 private val refresh=MutableStateFlow(0)
 @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
 val state=refresh.flatMapLatest { repo.animals().map<List<AnimalRecord>,FarmState>{FarmState.Ready(it)}.onStart{emit(FarmState.Loading)}.catch{emit(FarmState.Error)} }.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),FarmState.Loading)
 val theme=repo.theme.catch{emit("system")}.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),"system")
 fun retry(){refresh.value++}
 fun setTheme(value:String){viewModelScope.launch{repo.setTheme(value)}}
}
