package com.moment.app;
import java.time.*;
public class BillMathTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
 check(BillMath.cents("1,234.56")==123456);check(BillMath.cents("0.10")==10);
 for(String bad:new String[]{"-1","1.234","NaN","1,23"}){boolean rejected=false;try{BillMath.cents(bad);}catch(Exception e){rejected=true;}check(rejected);}
 check(BillMath.dates(LocalDate.of(2027,1,31),"monthly",YearMonth.of(2027,2)).get(0).equals(LocalDate.of(2027,2,28)));
 check(BillMath.dates(LocalDate.of(2027,1,31),"monthly",YearMonth.of(2027,3)).get(0).getDayOfMonth()==31);
 check(BillMath.dates(LocalDate.of(2028,2,29),"yearly",YearMonth.of(2029,2)).get(0).getDayOfMonth()==28);
 check(BillMath.dates(LocalDate.of(2027,1,31),"monthly",YearMonth.of(2026,12)).isEmpty());
 System.out.println("Bill amount and recurrence checks passed");}
}
