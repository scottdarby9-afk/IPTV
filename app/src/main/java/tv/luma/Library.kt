package tv.luma
import android.app.Application
import android.security.keystore.*
import androidx.lifecycle.*
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.*
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec

@Entity
class Source(@PrimaryKey val name:String,val payload:ByteArray)
@Entity
class Star(@PrimaryKey val id:String)

@Dao interface Shelf {
    @Query("SELECT name FROM Source ORDER BY name") fun names():Flow<List<String>>
    @Query("SELECT length(payload) FROM Source WHERE name=:name") fun size(name:String):Int
    @Query("SELECT substr(payload,:start,500000) FROM Source WHERE name=:name") fun part(name:String,start:Int):ByteArray
    @Insert(onConflict=OnConflictStrategy.REPLACE) fun save(row:Source)
    @Query("DELETE FROM Source WHERE name=:name") fun forget(name:String)
    @Query("SELECT id FROM Star") fun stars():Flow<List<String>>
    @Insert(onConflict=OnConflictStrategy.IGNORE) fun add(row:Star)
    @Delete fun remove(row:Star)
}
@Database(entities=[Source::class,Star::class],version=1,exportSchema=false)
abstract class Library:RoomDatabase(){ abstract fun shelf():Shelf }

private object Vault {
    val key by lazy {
        val store=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        store.getKey("luma",null) ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("luma",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
            generateKey()
        }
    }
    fun cipher()=Cipher.getInstance("AES/GCM/NoPadding")
    fun seal(value:String)=cipher().run {
        init(Cipher.ENCRYPT_MODE,key)
        iv + doFinal(value.toByteArray())
    }
    fun open(data:ByteArray)=cipher().run {
        init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,data,0,12))
        JSONObject(String(doFinal(data,12,data.size-12),Charsets.UTF_8))
    }
}

class Guide(app:Application):AndroidViewModel(app){
    private val db=Room.databaseBuilder(app,Library::class.java,"tv.db").build().shelf()
    val names=db.names().map { list->list.filterNot { it=="Demo" } }
    val stars=db.stars().map { it.toSet() }.flowOn(Dispatchers.Default)
    val channels=MutableStateFlow<List<Stream>>(emptyList())
    val current=MutableStateFlow("")
    val message=MutableStateFlow("")
    private var busy=false
    val guide=MutableStateFlow<Schedule?>(null)
    private val prefs=app.getSharedPreferences("startup",0)
    private val listings=Listings(app)
    val theme=MutableStateFlow(LumaTheme.TEAL)
    fun selectTheme(value:LumaTheme){
        theme.value=value
        prefs.edit().putString("theme",value.name).apply()
    }
    val options=MutableStateFlow(TvOptions())
    fun configure(next:TvOptions){
        options.value=next
        prefs.edit().putBoolean("audio",next.guideAudio).putBoolean("zoom",next.zoom)
            .putBoolean("captions",next.captions).putBoolean("logos",next.logos)
            .putBoolean("marker",next.marker).putBoolean("compact",next.compact)
            .putBoolean("clock24",next.clock24).apply()
    }
    val hidden=MutableStateFlow<Set<String>>(emptySet())
    fun toggleHidden(key:String){
        val next=if(key in hidden.value)hidden.value-key else hidden.value+key
        hidden.value=next
        prefs.edit().putStringSet("hidden",next).apply()
    }
    val days=MutableStateFlow(3)
    private var update:Job?=null
    fun refreshGuide(){
        val source=guide.value ?: return
        if(update?.isActive==true)return
        update=viewModelScope.launch {
            try { source.refresh() }
            catch(e:CancellationException){throw e}
            catch(_:Exception){ source.status.value="Could not refresh guide" }
        }
    }
    fun duration(n:Int){
        days.value=n
        prefs.edit().putInt("days",n).apply()
        if(current.value.isNotBlank())connect(current.value)
    }
    init {
        viewModelScope.launch {
            var today=dayKey(System.currentTimeMillis())
            while(isActive){
                delay(30000)
                val next=dayKey(System.currentTimeMillis())
                if(next!=today){ today=next; refreshGuide() }
            }
        }
        viewModelScope.launch {
            theme.value=withContext(Dispatchers.IO){ LumaTheme.restore(prefs.getString("theme",null)) }
            options.value=withContext(Dispatchers.IO){
                TvOptions(prefs.getBoolean("audio",true),prefs.getBoolean("zoom",false),
                    prefs.getBoolean("captions",false),prefs.getBoolean("logos",true),
                    prefs.getBoolean("marker",true),prefs.getBoolean("compact",false),
                    prefs.getBoolean("clock24",true))
            }
            val saved=names.first()
            hidden.value=withContext(Dispatchers.IO){prefs.getStringSet("hidden",emptySet()).orEmpty().toSet()}
            days.value=withContext(Dispatchers.IO){prefs.getInt("days",3)}
            val last=withContext(Dispatchers.IO){ prefs.getString("profile",null) }
            if(current.value.isEmpty()){
                val target=last?.takeIf { it in saved } ?: saved.firstOrNull()
                if(target!=null)connect(target)
            }
        }
    }

    fun toggle(id:String,exists:Boolean)=viewModelScope.launch(Dispatchers.IO){
        if(exists) db.remove(Star(id)) else db.add(Star(id))
    }
    fun connect(name:String,config:JSONObject?=null,refresh:Boolean=false,xml:String?=null){
        if(busy)return
        busy=true
        message.value="Loading channels…"
        viewModelScope.launch {
            try {
                val (list,schedule,needsLogos)=withContext(Dispatchers.IO){
                    val source=config ?: Vault.open(java.io.ByteArrayOutputStream().apply {
                        for(i in 1..db.size(name) step 500000) write(db.part(name,i))
                    }.toByteArray())
                    if(xml!=null)source.put("secondary",xml)
                    val loaded=if(config!=null || refresh){
                        source.remove("cache")
                        val streams=loadSource(source)
                        require(streams.isNotEmpty())
                        val cache=JSONArray()
                        streams.forEach { cache.put(JSONArray().put(it.name).put(it.group).put(it.url).put(it.epg).put(it.logo)) }
                        source.put("cache",cache).put("hasLogoFields",true)
                        // Read back large libraries in chunks to avoid CursorWindow limits.
                        val data=Vault.seal(source.toString())
                        db.save(Source(name,data))
                        streams
                    } else {
                        val cache=source.getJSONArray("cache")
                        List(cache.length()){ cache.getJSONArray(it).run { Stream(getString(0),getString(1),getString(2),optString(3),optString(4)) } }
                    }
                    if(xml!=null)db.save(Source(name,Vault.seal(source.toString())))
                    if(config!=null && current.value.isNotBlank() && current.value!=name)db.forget(current.value)
                    if(!refresh)prefs.edit().putString("profile",name).apply()
                    Triple(loaded,Schedule(source,loaded,listings,days.value),!source.optBoolean("hasLogoFields"))
                }
                update?.cancel()
                update=null
                guide.value=schedule
                channels.value=list
                current.value=name
                message.value=""
                refreshGuide()
                if(needsLogos)viewModelScope.launch { yield(); if(current.value==name)connect(name,refresh=true) }
            } catch(e:Exception){
                message.value="Unable to load channels. Check the address, login and network."
            } finally { busy=false }
        }
    }
}
