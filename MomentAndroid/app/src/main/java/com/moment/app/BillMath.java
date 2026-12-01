package com.moment.app;
import java.math.*;
import java.time.*;
import java.util.*;

final class BillMath {
 static long cents(String value){String s=value.trim();if(!s.matches("(?:\\d+|\\d{1,3}(?:,\\d{3})+)(?:\\.\\d{1,2})?"))throw new IllegalArgumentException("Use an amount such as 125.50, with no currency symbol.");long cents=new BigDecimal(s.replace(",","")).movePointRight(2).longValueExact();if(cents>9999999999L)throw new IllegalArgumentException("That amount is too large.");return cents;}
 static String amount(long cents){return BigDecimal.valueOf(cents,2).toPlainString();}
 static String money(String code,long cents){return code+" "+amount(cents);}
 static List<LocalDate> dates(LocalDate start,String repeat,YearMonth month){
  List<LocalDate> out=new ArrayList<>();LocalDate first=month.atDay(1),last=month.atEndOfMonth();if(start.isAfter(last))return out;
  switch(repeat){
   case "weekly":long days=Math.max(0,java.time.temporal.ChronoUnit.DAYS.between(start,first));LocalDate d=start.plusWeeks((days+6)/7);while(!d.isAfter(last)){out.add(d);d=d.plusWeeks(1);}break;
   case "monthly":out.add(month.atDay(Math.min(start.getDayOfMonth(),month.lengthOfMonth())));break;
   case "yearly":if(month.getMonthValue()==start.getMonthValue())out.add(month.atDay(Math.min(start.getDayOfMonth(),month.lengthOfMonth())));break;
   default:if(YearMonth.from(start).equals(month))out.add(start);
  }
  return out;
 }
}
