package com.ata.tempalarm1.Data;

import static android.content.Context.ALARM_SERVICE;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.room.Room;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.ata.tempalarm1.AlarmReceiver;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import retrofit2.Call;
import retrofit2.Response;

public class WeatherWorker extends Worker {

    static int milToMS(int milit){
        return (((milit-(milit%100))*36000)+((milit%100)*60000));
    }

    static double f2c(double f) {
        return (Math.round(((f - 32) * 5.0 / 9.0) * 10.0) / 10.0);
    }

    static {
        System.loadLibrary("api-keys");
    }

    public native String getAPIKey();
    private MainDB Database;
//    private LiveData<List<Alarm>> ListOfAlarms;

    public static MutableLiveData<WeatherInfo> outputObservable = new MutableLiveData();

    public WeatherWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);

    }

    void updateAlarm(Context context, Alarm updatedAlarm) {
        try {
            //executor, Observable, Coroutine
            Database = Room.databaseBuilder(context, MainDB.class, "userAlarms")
                    .allowMainThreadQueries()
                    .build();
        }catch (Exception FailedToBuild){
            //return false;
        }
        ListDAO listDAO = Database.listDAO();

        listDAO.Update(updatedAlarm);
    }

    private final String WEATHWORK = "WeatherWorker";

    @NonNull
    @Override
    public Result doWork() {
        Log.d(WEATHWORK, "Start doWork");

        if (getAPIKey() == null) {
            Log.e(WEATHWORK, "API key is null");
            return Result.failure();
        }

        GetDataService service = APIClient.getRetrofit().create(GetDataService.class);

        //getting the Retrofit instance and telling it to create a service that specifies what the call will be
        FusedLocationProviderClient fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(getApplicationContext());

        SharedPreferences sharedPref = getApplicationContext().getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        final Call<WeatherInfo>[] call = new Call[]{null};
        /*try {
            Thread.sleep(2);//UGPS=t, first break
        } catch (InterruptedException e) {
            e.printStackTrace();
        }*/
        Log.d(WEATHWORK, "LocationGot UseGPS: "+sharedPref.getBoolean("UseGPS", false) );
        Log.d(WEATHWORK, "LocationGot UseC: "+ sharedPref.getBoolean("UseC", false) + "->" + (sharedPref.getBoolean("UseC", false) ? "℃" : "℉") );
        boolean UseC = sharedPref.getBoolean("UseC", false);
        if (!sharedPref.getBoolean("UseGPS", false)) {
            /*try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }*/
            Log.d(WEATHWORK, "Setup API call with Zipcode");
            call[0] = service.getWeatherAtZipcode(getAPIKey(), Integer.toString(sharedPref.getInt("Zipcode", 95928)));
            /*try {
                Thread.sleep(2);
                //UseGPS==false, first break, call[0] set
            } catch (InterruptedException e) {
                e.printStackTrace();
            }*/
        } else {
            /*try {
                Thread.sleep(2);
                //UGPS=t, second break
            } catch (InterruptedException e) {
                e.printStackTrace();
            }*/
            if (ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

                /*try {
                    Thread.sleep(2);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }*/

            }else{
                fusedLocationProviderClient.getLastLocation().addOnSuccessListener(new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {//entering even onFailure()??
                        /*try {
                            Thread.sleep(2);
                            //should be UGPS=t, third break
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }*/
                        Log.d(WEATHWORK, "LocationGot Lat: "+Double.toString(location.getLatitude()) );
                        Log.d(WEATHWORK, "LocationGot Long: "+Double.toString(location.getLongitude()) );


                        Log.d(WEATHWORK, "Setup API call with GPS");
                        call[0] = service.getWeatherAtZipcode(getAPIKey(), Double.toString(location.getLatitude()) + "," + Double.toString(location.getLongitude()));
                        //call[0] = service.getWeatherAtZipcode(getAPIKey(), "37.759, -122.403");

                        //getting stuck here^
                        /*try {
                            Thread.sleep(2);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }*/
                    }
                });
            }



        }
        try{


            Log.d(WEATHWORK, "CurrTime C: HHmm: "+ LocalDateTime.now().format(DateTimeFormatter.ofPattern("HHmm")) );
            Log.d(WEATHWORK, "CurrTime Wake: HHmm: "+ sharedPref.getInt("WakeTime",1000) );
            Log.d(WEATHWORK, "CurrTime Sleep: HHmm: "+ sharedPref.getInt("SleepTime",2000) );

            int currTime= Integer.parseInt(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HHmm")));
            int wakeTime= sharedPref.getInt("WakeTime",1000);
            int sleepTime= sharedPref.getInt("SleepTime",2000);
            int waitTime=0;

            if( currTime < wakeTime || currTime > sleepTime){
                Log.d(WEATHWORK, "We are in a sleep period.");

                //Log.d(WEATHWORK, "CurrTime Wms: "+ (milToMS(wakeTime)) );
                //Log.d(WEATHWORK, "CurrTime Cms: "+ (milToMS(currTime)) );

                //Log.d(WEATHWORK, "CurrTime Wms+24h: "+ ((milToMS(wakeTime))+86400000) );
                //Log.d(WEATHWORK, "CurrTime Cms%24h: "+ ((milToMS(currTime))%86400000) );

                //Log.d(WEATHWORK, "CurrTime Dif:    "+ ((((milToMS(wakeTime))+86400000)-((milToMS(currTime))%86400000))%86400000) );
                //900 +2400 = 3300  2300%2400 =2300 3300-2300= 1000
                //900 +2400 = 3300  100%2400 =100 3300-100= 32000%2400 = 800


                waitTime= ((((milToMS(wakeTime)+86400000)-milToMS(currTime))%86400000)%86400000);
                Log.d(WEATHWORK, "CurrTime WT: "+ (waitTime) );
                //Log.d(WEATHWORK, "CurrTime WTmin: "+ ((waitTime/60000)%60) );
                //Log.d(WEATHWORK, "CurrTime WTh: "+ ((waitTime/60000-((waitTime/60000)%60))/.6) );
                //Log.d(WEATHWORK, "CurrTime M: HHmm: "+ (wakeTime) );
                Log.d(WEATHWORK, "CurrTime Alarm: HHmm: "+ ( (waitTime/60000-((waitTime/60000)%60))/.6+(waitTime/60000)%60 ) );
                Thread.sleep( waitTime );
            }

//            Log.e("CurrTime", "P" );
//
//            try {
//                Thread.sleep(2048);
//            } catch (InterruptedException e) {
//                e.printStackTrace();
//            }
            if (call[0] == null) {
                Log.e(WEATHWORK, "API call is null");
                return Result.failure();
            }
            Log.d(WEATHWORK, "API call");
            Response<WeatherInfo> response = call[0].execute();
            Log.d(WEATHWORK, "API returned");
            Log.d(WEATHWORK, response.toString());
            //UseGPS==false, second break, after:API success
            //UseGPS==true, third break, after:API success
            /*try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }*/
            if (!response.isSuccessful()) {
                Log.e(WEATHWORK, "API call Failed with code: " + response.code());
                return Result.failure();
            }
            Log.d(WEATHWORK, "API call Success");
            Log.d(WEATHWORK, "ZipIn: "+Integer.toString(sharedPref.getInt("Zipcode", 95928)));
            Log.d(WEATHWORK, "Town: "+response.body().getLocation().getName());
            Log.d(WEATHWORK, "Sample Time: "+response.body().getCurrent().getLastUpdated());

            if (response.isSuccessful() && response.body() != null && response.body().getCurrent().getTempF() != null){
                //Data output = new Data.Builder().putDouble("temperature",currTemp).build(); // dead code???
                double currTemp = response.body().getCurrent().getTempF();
                Log.d(WEATHWORK, "CurrTemp: "+currTemp);

                //save currTemp to sharedPref as "LastTemp"
                if (UseC) {
                    sharedPref.edit().putString("LastTemp", (Double.toString(f2c(currTemp))+"℃")).apply();
                    Log.d(WEATHWORK, "LastTemp: "+f2c(currTemp)+"℃");
                }
                else {
                    sharedPref.edit().putString("LastTemp", (Double.toString(currTemp)+"℉")).apply();
                    Log.d(WEATHWORK, "LastTemp: "+currTemp+"℉");
                }

                // Here 2 Start
                // This code shows how to get the application context database
                // Then print out alarm data from our list of alarms.
                try {
                    //executor, Observable, Coroutine
                    Database = Room.databaseBuilder(getApplicationContext(), MainDB.class, "userAlarms")
                            .allowMainThreadQueries()
                            .build();
                }catch (Exception FailedToBuild){
                    //return false;
                }
                ListDAO listDAO = Database.listDAO();

                // Get Alarm list COPY (not live)
                List<Alarm> currList = listDAO.getAllAlarmsList();

                // Get Alarm list Live (CRASHES)
//                LiveData<List<Alarm>> ListOfAlarms = listDAO.getAllAlarms();
//                List<Alarm> currList = ListOfAlarms.getValue();
                // Log.d(WEATHWORK, "ListOfAlarms?: "+ListOfAlarms );
                // Log.d(WEATHWORK, "currList?: "+currList );

                // Here 2 End




                // This code triggers alarm while app is open AND closed
                // from here

                //this line will not work because cannot access mainViewModel.
                //String alarmText = mainViewModel.compare(response.body().getCurrent().getTempF());//,weatherInfo.getCurrent().getLastUpdated());//runs compare of list vs current and returns notification string

                Log.d(WEATHWORK, "Comparing to Alarms");
                String alarmText = "";
                int alarmTemp;
                int alarmHighOrLow;
                boolean extremeHighFlipped = false;
                for(Alarm alarm:currList) {
                    alarmTemp = alarm.getTemperature();
                    alarmHighOrLow = alarm.getHighOrLow();
                    Log.d(WEATHWORK, "Alarm - Temp: "+alarmTemp+" | HighOrLow: "+alarmHighOrLow);
                    if(alarm.getHighOrLow() == 0) {//is hotter?
                        if(alarmTemp <= currTemp) {
                            //call alarm with: currTemp" has exceeded "alarmTemp
                            alarm.setHighOrLow(1);
                            Log.d(WEATHWORK, "Alarm - Temp: "+alarmTemp+" | FLIPPED TO : "+alarm.getHighOrLow());

                            //swap those of HOL 0 below to 1
                            if(!extremeHighFlipped) {//is highest temp already seen
                                extremeHighFlipped = true;
                                if (UseC) {
                                    alarmText = "The current Temperature of "+f2c(currTemp)+"℃ has exceeded your monitored Temp of "+alarmTemp+"℃";// "+LastTime;
                                }
                                else {
                                    alarmText = "The current Temperature of "+currTemp+"℉ has exceeded your monitored Temp of "+alarmTemp+"℉";// "+LastTime;
                                }
                            }
                        }
                    }else{
                        if(alarmTemp >= currTemp) {//is colder?
                            //call alarm with: currTemp" has fallen below "alarmTemp
                            alarm.setHighOrLow(0);
                            Log.d(WEATHWORK, "Alarm - Temp: "+alarmTemp+" | FLIPPED TO : "+alarm.getHighOrLow());
                            //swap those of HOL 1 above to 0
                            
                            if (UseC) {
                               alarmText = "The current Temperature of "+f2c(currTemp)+"℃ has fallen below your monitored Temp of "+alarmTemp+"℃";
                            }
                            else {
                                alarmText = "The current Temperature of "+currTemp+"℉ has fallen below your monitored Temp of "+alarmTemp+"℉";
                            }
                        }
                    }
                }
                Log.d(WEATHWORK, "Done comparing to Alarms (most extreme reported)");
                Log.d(WEATHWORK, "Alarm Text: \"" + alarmText + "\"");


                Log.d(WEATHWORK, "Update database with new alarms");
                for(Alarm alarm:currList) {
                    alarmTemp = alarm.getTemperature();
                    alarmHighOrLow = alarm.getHighOrLow();
                    Log.d(WEATHWORK, "Alarm - Temp: "+alarmTemp+" | HighOrLow: "+alarmHighOrLow);
                    updateAlarm(getApplicationContext(), alarm);
                }
                Log.d(WEATHWORK, "Done updating database with new alarms");


                Log.d(WEATHWORK, "Now do alarm");
                if(!alarmText.isEmpty()) {
                    AlarmManager alarmManager = (AlarmManager) getApplicationContext().getSystemService(ALARM_SERVICE);//getting default alarm service

                    Intent alarmReceiverIntent = new Intent(getApplicationContext(), AlarmReceiver.class);
                    alarmReceiverIntent.putExtra("alarmText", alarmText);

                    PendingIntent alarmIntent = PendingIntent.getBroadcast(getApplicationContext(),
                            1
                            , alarmReceiverIntent
                            , PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );//breaking here//fixed

                    alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime(), alarmIntent);
                }
                // to here


                outputObservable.postValue(response.body());

                return Result.success();//output);
            }else{
                /*try {
                    Thread.sleep(2);
                } catch (InterruptedException x) {
                    x.printStackTrace();
                }*/
                return Result.retry();
            }
        }catch(Throwable e){
            /*try {
                Thread.sleep(2);
            } catch (InterruptedException y) {
                y.printStackTrace();
            }*/
            return Result.failure();
            //return Result.retry();
            //when UseGPS == true ^??
        }
        /*call.enqueue(new Callback<WeatherInfo>() {
            @Override
            public void onResponse(Call<WeatherInfo> call, Response<WeatherInfo> response) {
                Log.e("APICall", "APICall Success");
                WeatherInfo weatherinfo= response.body();
                Log.e("APISent",Integer.toString(sharedPref.getInt("Zipcode", 95928)));
                Log.e("APICall", String.valueOf(weatherinfo.getCurrent().getTempF()));
            }

            @Override
            public void onFailure(Call<WeatherInfo> call, Throwable t) {
                Log.e("APICall", "APICall Fail");
            }
        });*/


    }
}
