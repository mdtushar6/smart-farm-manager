package com.goatfarm.manager
import android.content.Context
import androidx.room.*
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import javax.inject.Inject
import kotlinx.coroutines.flow.*
enum class Species { GOAT, SHEEP, CATTLE, BUFFALO }
@Entity(tableName="animals")
data class AnimalRecord(@PrimaryKey val uuid:String, val species:String, val name:String)
@Dao interface AnimalDao {
 @Query("SELECT * FROM animals ORDER BY name") fun observe(): Flow<List<AnimalRecord>>
}
@Database(entities=[AnimalRecord::class],version=1,exportSchema=false)
abstract class FarmDatabase:RoomDatabase(){ abstract fun animals():AnimalDao }
private val Context.preferences by preferencesDataStore("farm_settings")
@Singleton class FarmRepository @Inject constructor(private val dao:AnimalDao,@ApplicationContext private val context:Context){
 fun animals()=dao.observe()
 private val key=stringPreferencesKey("theme")
 val theme=context.preferences.data.map { it[key] ?: "system" }
 suspend fun setTheme(value:String){ context.preferences.edit { it[key]=value } }
}
@Module @InstallIn(SingletonComponent::class)
object DataModule {
 @Provides @Singleton fun database(@ApplicationContext context:Context)=Room.databaseBuilder(context,FarmDatabase::class.java,"farm.db").build()
 @Provides fun dao(db:FarmDatabase)=db.animals()
}
