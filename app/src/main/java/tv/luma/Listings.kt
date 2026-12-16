package tv.luma

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Calendar

fun horizon(now:Long,days:Int)=Calendar.getInstance().apply {
    timeInMillis=now
    add(Calendar.DAY_OF_MONTH,days)
}.timeInMillis

fun dayKey(now:Long)=Calendar.getInstance().run {
    timeInMillis=now
    get(Calendar.YEAR)*1000+get(Calendar.DAY_OF_YEAR)
}

// Isolate disposable listings from the encrypted provider database.
class Listings(context:Context):SQLiteOpenHelper(context,"listings.db",null,1){
    init { setWriteAheadLoggingEnabled(true) }
    override fun onCreate(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE shows(source TEXT, channel TEXT, start INTEGER, stop INTEGER, title TEXT, detail TEXT, PRIMARY KEY(source,channel,start))")
        db.execSQL("CREATE INDEX expiry ON shows(stop)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int)=Unit
    fun prune(now:Long,days:Int){
        writableDatabase.delete("shows","stop<=? OR start>=?",arrayOf((now-HALF).toString(),horizon(now,days).toString()))
    }
    fun read(source:String,id:String,until:Long):List<Show> = buildList {
        readableDatabase.rawQuery("SELECT start,stop,title,detail FROM shows WHERE source=? AND channel=? AND start<? ORDER BY start",
            arrayOf(source,id,until.toString())).use { c->
            while(c.moveToNext())add(Show(c.getLong(0),c.getLong(1),c.getString(2),c.getString(3)))
        }
    }
    fun save(source:String,batch:List<Pair<String,Show>>){
        val db=writableDatabase
        db.beginTransactionNonExclusive()
        try {
            db.compileStatement("INSERT OR REPLACE INTO shows VALUES(?,?,?,?,?,?)").use { st->
                for((channel,show) in batch){
                    st.bindString(1,source); st.bindString(2,channel)
                    st.bindLong(3,show.start); st.bindLong(4,show.end)
                    st.bindString(5,show.title); st.bindString(6,show.description)
                    st.executeInsert()
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}
