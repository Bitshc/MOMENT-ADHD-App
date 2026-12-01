package com.moment.app;
import android.content.*;
import android.database.Cursor;
public class BillPaidReceiver extends BroadcastReceiver {
 public void onReceive(Context context,Intent intent){Context app=context.getApplicationContext();PendingResult result=goAsync();new Thread(()->{try{long id=intent.getLongExtra("id",-1);try(Store store=new Store(app);Cursor row=BillStore.entry(store,id)){if(row.moveToFirst()&&row.getString(3).equals(intent.getStringExtra("day")))BillStore.paid(store,id,true);}TaskReminders.reschedule(app);MomentWidget.refresh(app);}finally{result.finish();}},"moment-bill-paid").start();}
}
