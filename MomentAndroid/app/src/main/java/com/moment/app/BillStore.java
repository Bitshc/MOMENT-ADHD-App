package com.moment.app;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.time.*;

/** Real dated occurrences; paying one never pays the next. All money uses integer cents. */
final class BillStore {
 static void create(SQLiteDatabase d){
  d.execSQL("CREATE TABLE IF NOT EXISTS bill_templates(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,note TEXT NOT NULL DEFAULT '',amount_cents INTEGER NOT NULL,currency TEXT NOT NULL DEFAULT 'USD',start_day TEXT NOT NULL,repeat_rule TEXT NOT NULL DEFAULT 'none',end_day TEXT NOT NULL DEFAULT '',time TEXT NOT NULL DEFAULT '09:00',remind INTEGER NOT NULL DEFAULT 0)");
  d.execSQL("CREATE TABLE IF NOT EXISTS bill_entries(item_id INTEGER PRIMARY KEY,template_id INTEGER NOT NULL,day TEXT NOT NULL,title TEXT NOT NULL,note TEXT NOT NULL DEFAULT '',amount_cents INTEGER NOT NULL,currency TEXT NOT NULL,paid INTEGER NOT NULL DEFAULT 0,cancelled INTEGER NOT NULL DEFAULT 0,UNIQUE(template_id,day))");
  d.execSQL("CREATE TABLE IF NOT EXISTS bill_notes(month TEXT PRIMARY KEY,note TEXT NOT NULL DEFAULT '')");
 }
 static void add(Store store,String title,String note,long cents,String currency,LocalDate start,String repeat,String time,boolean remind){
  ContentValues v=new ContentValues();v.put("title",title);v.put("note",note);v.put("amount_cents",cents);v.put("currency",currency);v.put("start_day",start.toString());v.put("repeat_rule",repeat);v.put("time",time);v.put("remind",remind?1:0);store.getWritableDatabase().insertOrThrow("bill_templates",null,v);
  for(int n=0;n<=12;n++)ensureMonth(store,YearMonth.from(start).plusMonths(n));
 }
 static void ensureMonth(Store store,YearMonth month){
  SQLiteDatabase d=store.getWritableDatabase();d.beginTransaction();try{
   try(Cursor templates=d.rawQuery("SELECT id,title,note,amount_cents,currency,start_day,repeat_rule,end_day,time,remind FROM bill_templates",null)){
    while(templates.moveToNext())for(LocalDate due:BillMath.dates(LocalDate.parse(templates.getString(5)),templates.getString(6),month)){
     String day=due.toString();if(!templates.getString(7).isEmpty()&&day.compareTo(templates.getString(7))>0)continue;
     long series=templates.getLong(0);try(Cursor existing=d.rawQuery("SELECT item_id FROM bill_entries WHERE template_id=? AND day=?",new String[]{String.valueOf(series),day})){if(existing.moveToFirst())continue;}
     ContentValues item=new ContentValues();item.put("title",templates.getString(1)+" · "+BillMath.money(templates.getString(4),templates.getLong(3)));item.put("kind","bill");item.put("day",day);long id=d.insertOrThrow("items",null,item);
     ContentValues entry=new ContentValues();entry.put("item_id",id);entry.put("template_id",series);entry.put("day",day);entry.put("title",templates.getString(1));entry.put("note",templates.getString(2));entry.put("amount_cents",templates.getLong(3));entry.put("currency",templates.getString(4));d.insertOrThrow("bill_entries",null,entry);
     ContentValues details=new ContentValues();details.put("item_id",id);details.put("time",templates.getInt(9)==1?templates.getString(8):"");details.put("remind",templates.getInt(9));details.put("repeat","none");details.put("duration_minutes",15);d.insertOrThrow("task_details",null,details);
    }
   }d.setTransactionSuccessful();
  }finally{d.endTransaction();}
 }
 static Cursor month(Store store,YearMonth month){return store.getReadableDatabase().rawQuery("SELECT item_id,title,note,day,amount_cents,currency,paid,template_id FROM bill_entries WHERE cancelled=0 AND day>=? AND day<=? ORDER BY day,item_id",new String[]{month.atDay(1).toString(),month.atEndOfMonth().toString()});}
 static Cursor entry(Store store,long id){return store.getReadableDatabase().rawQuery("SELECT b.item_id,b.title,b.note,b.day,b.amount_cents,b.currency,b.paid,b.template_id,t.repeat_rule FROM bill_entries b JOIN bill_templates t ON t.id=b.template_id WHERE b.cancelled=0 AND b.item_id=?",new String[]{String.valueOf(id)});}
 static Cursor totals(Store store,YearMonth month){return store.getReadableDatabase().rawQuery("SELECT currency,SUM(amount_cents),SUM(CASE WHEN paid=1 THEN amount_cents ELSE 0 END),SUM(CASE WHEN paid=0 THEN amount_cents ELSE 0 END) FROM bill_entries WHERE cancelled=0 AND day>=? AND day<=? GROUP BY currency ORDER BY currency",new String[]{month.atDay(1).toString(),month.atEndOfMonth().toString()});}
 static void paid(Store store,long id,boolean paid){SQLiteDatabase d=store.getWritableDatabase();d.beginTransaction();try{ContentValues b=new ContentValues();b.put("paid",paid?1:0);if(d.update("bill_entries",b,"item_id=?",new String[]{String.valueOf(id)})!=1)return;ContentValues item=new ContentValues();item.put("done",paid?1:0);d.update("items",item,"id=? AND kind='bill'",new String[]{String.valueOf(id)});if(!paid)d.execSQL("UPDATE task_details SET delivered=0,snooze_until=0 WHERE item_id=?",new Object[]{id});d.setTransactionSuccessful();}finally{d.endTransaction();}}
 static String note(Store store,YearMonth month){try(Cursor c=store.getReadableDatabase().rawQuery("SELECT note FROM bill_notes WHERE month=?",new String[]{month.toString()})){return c.moveToFirst()?c.getString(0):"";}}
 static void note(Store store,YearMonth month,String text){ContentValues v=new ContentValues();v.put("month",month.toString());v.put("note",text);store.getWritableDatabase().insertWithOnConflict("bill_notes",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
 static void updateOccurrence(Store store,long id,String title,String note,long cents){SQLiteDatabase d=store.getWritableDatabase();d.beginTransaction();try{ContentValues v=new ContentValues();v.put("title",title);v.put("note",note);v.put("amount_cents",cents);d.update("bill_entries",v,"item_id=?",new String[]{String.valueOf(id)});ContentValues i=new ContentValues();String currency="USD";try(Cursor c=d.rawQuery("SELECT currency FROM bill_entries WHERE item_id=?",new String[]{String.valueOf(id)})){if(c.moveToFirst())currency=c.getString(0);}i.put("title",title+" · "+BillMath.money(currency,cents));d.update("items",i,"id=? AND kind='bill'",new String[]{String.valueOf(id)});d.setTransactionSuccessful();}finally{d.endTransaction();}}
 static void removeOccurrence(Store store,long id){SQLiteDatabase d=store.getWritableDatabase();d.beginTransaction();try{d.execSQL("UPDATE bill_entries SET cancelled=1 WHERE item_id=?",new Object[]{id});d.delete("task_details","item_id=?",new String[]{String.valueOf(id)});d.delete("items","id=?",new String[]{String.valueOf(id)});d.setTransactionSuccessful();}finally{d.endTransaction();}}
 static void stopAfter(Store store,long template,String day){SQLiteDatabase d=store.getWritableDatabase();d.beginTransaction();try{d.execSQL("UPDATE bill_templates SET end_day=? WHERE id=?",new Object[]{day,template});try(Cursor c=d.rawQuery("SELECT item_id FROM bill_entries WHERE template_id=? AND day>? AND paid=0",new String[]{String.valueOf(template),day})){while(c.moveToNext()){long id=c.getLong(0);d.delete("task_details","item_id=?",new String[]{String.valueOf(id)});d.delete("items","id=?",new String[]{String.valueOf(id)});}}d.delete("bill_entries","template_id=? AND day>? AND paid=0",new String[]{String.valueOf(template),day});d.setTransactionSuccessful();}finally{d.endTransaction();}}
}
